package tw.freelancefair.contract;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.freelancefair.application.ApplicationStatus;
import tw.freelancefair.application.JobApplication;
import tw.freelancefair.application.JobApplicationRepository;
import tw.freelancefair.common.ApiException;
import tw.freelancefair.contract.dto.*;
import tw.freelancefair.contract.dto.VerifyResponse.SignatureResult;
import tw.freelancefair.job.Job;
import tw.freelancefair.job.JobRepository;
import tw.freelancefair.job.JobStatus;
import tw.freelancefair.review.Side;
import tw.freelancefair.user.User;

/** 合約產生、簽署與驗章（openspec: add-contract-signing、add-contract-signing-deadline） */
@Service
public class ContractService {

    /** 沒有指定時的簽署期限（天） */
    static final int DEFAULT_SIGN_DAYS = 7;

    private final ContractRepository contracts;
    private final JobRepository jobs;
    private final JobApplicationRepository applications;
    private final DigitalSignatureService signer;
    private final Clock clock;

    public ContractService(ContractRepository contracts, JobRepository jobs, JobApplicationRepository applications,
                           DigitalSignatureService signer, Clock clock) {
        this.contracts = contracts;
        this.jobs = jobs;
        this.applications = applications;
        this.signer = signer;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public JobContractResponse ofJob(Long userId, Long jobId) {
        Job job = jobs.findById(jobId).orElseThrow(ContractService::jobNotFound);
        Side role = roleOf(job, userId);
        if (role == null) throw forbidden();
        ContractResponse contract = contracts.findFirstByJobIdOrderByIdDesc(jobId)
                .map(c -> ContractResponse.from(c, Instant.now(clock))).orElse(null);
        return new JobContractResponse(jobId, job.isContractRequired(), role, contract);
    }

    /** 第一次送簽，或合約逾期後重新送簽；重新送簽會新增一份，舊合約保留 */
    @Transactional
    public ContractResponse create(Long userId, Long jobId, Integer signDays) {
        // 鎖住案件，避免連按兩次產生兩份合約
        Job job = jobs.findForUpdate(jobId).orElseThrow(ContractService::jobNotFound);
        if (!Objects.equals(job.getClient().getId(), userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只有發案方可以產生合約");
        }
        if (job.getStatus() != JobStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "選定接案者後、結案前才能產生合約");
        }
        Instant now = Instant.now(clock);
        if (contracts.findFirstByJobIdOrderByIdDesc(jobId).filter(c -> c.statusAt(now) != ContractStatus.EXPIRED).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "這個案件已經有待簽署或已生效的合約");
        }
        JobApplication accepted = applications.findFirstByJobIdAndStatus(jobId, ApplicationStatus.ACCEPTED)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "這個案件還沒有選定接案者"));
        String content = ContractTemplate.render(job, accepted, LocalDate.now(clock));
        Instant deadline = now.plus(signDays == null ? DEFAULT_SIGN_DAYS : signDays, ChronoUnit.DAYS);
        return ContractResponse.from(contracts.save(new Contract(job, job.getClient(), accepted.getApplicant(), content,
                DigitalSignatureService.sha256(content), now, deadline)), now);
    }

    @Transactional
    public ContractResponse sign(Long userId, Long contractId, SignRequest req) {
        Contract contract = contracts.findForUpdate(contractId).orElseThrow(ContractService::contractNotFound);
        Side role = contract.roleOf(userId);
        if (role == null) throw forbidden();
        if (contract.signatureOf(role).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "你已經簽署過這份合約");
        }
        Instant now = Instant.now(clock);
        if (contract.statusAt(now) == ContractStatus.EXPIRED) {
            throw new ApiException(HttpStatus.CONFLICT, "合約已超過簽署期限，需要由發案方重新送簽");
        }
        // 簽署時間截到秒，讀回時才不會因資料庫的小數位數不同而驗章失敗
        SignedFields fields = new SignedFields(contractId, role, req.signerName().strip(), req.idLast4(),
                signer.newCertificateSerial(), SignMethod.valueOf(req.signMethod()),
                now.truncatedTo(ChronoUnit.SECONDS));
        DigitalSignatureService.Signed signed = signer.sign(DigitalSignatureService.sha256(contract.getContent()), fields);
        User me = role == Side.CLIENT ? contract.getClient() : contract.getFreelancer();
        contract.addSignature(new ContractSignature(contract, me, fields, signed.publicKey(), signed.signature()));
        contracts.flush();
        return ContractResponse.from(contract, now);
    }

    /** 驗章一律由全文重新計算雜湊；candidate 有值時改用該文字（竄改示範），不寫入資料庫 */
    @Transactional(readOnly = true)
    public VerifyResponse verify(Long userId, Long contractId, String candidate) {
        Contract contract = contracts.findById(contractId).orElseThrow(ContractService::contractNotFound);
        if (contract.roleOf(userId) == null) throw forbidden();
        String hash = DigitalSignatureService.sha256(candidate == null ? contract.getContent() : candidate);
        boolean intact = hash.equals(contract.getContentHash());
        List<SignatureResult> results = contract.getSignatures().stream()
                .map(s -> new SignatureResult(s.getSignerRole(), s.getSignerName(), s.getCertificateSerial(),
                        signer.verify(hash, s.signedFields(), s.getPublicKey(), s.getSignature())))
                .toList();
        boolean allValid = intact && results.stream().allMatch(SignatureResult::valid);
        // 合約標示已生效，卻少了某一方的簽章，也是被改過
        boolean missing = contract.statusAt(Instant.now(clock)) == ContractStatus.SIGNED && results.size() < 2;
        boolean valid = allValid && !missing && !results.isEmpty();
        String message;
        if (!allValid || missing) message = "驗章失敗：合約內容或簽章資料在簽署後被改動過";
        else if (results.isEmpty()) message = "這份合約尚未有人簽署，沒有簽章可以驗證";
        else if (results.size() == 1) message = "驗章通過：現有的簽章有效，尚待另一方簽署";
        else message = "驗章通過：合約內容與雙方簽章都沒有被改動";
        return new VerifyResponse(valid, intact, hash, message, results);
    }

    @Transactional(readOnly = true)
    public List<ContractTodoResponse> todos(Long userId) {
        Instant now = Instant.now(clock);
        List<ContractTodoResponse> result = new ArrayList<>();
        for (Job j : contracts.findJobsToSend(userId, now)) {
            result.add(new ContractTodoResponse("TO_SEND", Side.CLIENT, j.getId(), j.getTitle(), null, null));
        }
        for (Contract c : contracts.findToSign(userId, now)) {
            result.add(new ContractTodoResponse("TO_SIGN", c.roleOf(userId), c.getJob().getId(), c.getJob().getTitle(), c.getId(),
                    c.getSignDeadline()));
        }
        return result;
    }

    /** 需要簽約、但雙方還沒簽完；此時不能存入託管 */
    @Transactional(readOnly = true)
    public boolean isPending(Job job) {
        return job.isContractRequired() && contracts.findFirstByJobIdOrderByIdDesc(job.getId())
                .map(c -> c.statusAt(Instant.now(clock)) != ContractStatus.SIGNED).orElse(true);
    }

    private Side roleOf(Job job, Long userId) {
        if (Objects.equals(job.getClient().getId(), userId)) return Side.CLIENT;
        return applications.findFirstByJobIdAndStatus(job.getId(), ApplicationStatus.ACCEPTED)
                .filter(a -> Objects.equals(a.getApplicant().getId(), userId))
                .map(a -> Side.FREELANCER).orElse(null);
    }

    private static ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "只有合約雙方可以查看或簽署合約");
    }

    private static ApiException jobNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "找不到這個案件");
    }

    private static ApiException contractNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "找不到這份合約");
    }
}
