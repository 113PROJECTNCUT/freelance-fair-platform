package tw.freelancefair.milestone;

import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.freelancefair.application.ApplicationStatus;
import tw.freelancefair.application.JobApplication;
import tw.freelancefair.application.JobApplicationRepository;
import tw.freelancefair.common.ApiException;
import tw.freelancefair.job.Job;
import tw.freelancefair.user.User;
import tw.freelancefair.wallet.TransactionType;
import tw.freelancefair.wallet.WalletService;

/** 里程碑託管：存入、撥款（扣手續費）、退款（openspec: add-wallet-and-milestone-escrow） */
@Service
public class EscrowService {

    /** 平台手續費 6% */
    public static final int FEE_PERCENT = 6;

    private final WalletService wallets;
    private final MilestoneRepository milestones;
    private final JobApplicationRepository applications;
    private final Clock clock;

    public EscrowService(WalletService wallets, MilestoneRepository milestones,
                         JobApplicationRepository applications, Clock clock) {
        this.wallets = wallets;
        this.milestones = milestones;
        this.applications = applications;
        this.clock = clock;
    }

    /** 手續費＝round(金額 × 6%)，四捨五入到元 */
    public static int feeOf(int amount) {
        return (int) Math.round(amount * FEE_PERCENT / 100.0);
    }

    static String label(Milestone m) {
        return m.getJob().getTitle() + "／" + m.getTitle();
    }

    @Transactional
    public void fund(Milestone m) {
        User client = m.getJob().getClient();
        wallets.debit(client, m.getAmount(), TransactionType.ESCROW_HOLD, "存入託管：" + label(m), m.getId());
        m.markFunded(Instant.now(clock));
    }

    @Transactional
    public void refund(Milestone m) {
        User client = m.getJob().getClient();
        wallets.credit(client, m.getAmount(), TransactionType.ESCROW_REFUND, "託管退款：" + label(m), m.getId());
        m.markRefunded();
    }

    /** 驗收通過：改狀態、從託管撥款給接案者、全部驗收後結案 */
    @Transactional
    public void approveAndRelease(Milestone m, boolean auto) {
        Instant now = Instant.now(clock);
        m.approve(now, auto);
        if (m.getEscrowStatus() == EscrowStatus.HELD) {
            User freelancer = applications.findFirstByJobIdAndStatus(m.getJob().getId(), ApplicationStatus.ACCEPTED)
                    .map(JobApplication::getApplicant)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "找不到被選定的接案者，無法撥款"));
            int fee = feeOf(m.getAmount());
            int payout = m.getAmount() - fee;
            wallets.credit(freelancer, payout, TransactionType.PAYOUT,
                    (auto ? "逾期自動驗收撥款：" : "驗收撥款：") + label(m) + "（金額 " + m.getAmount() + "，手續費 " + fee + "）",
                    m.getId());
            m.markReleased(fee, payout, now);
        }
        // 舊資料：未託管的里程碑只改狀態，沒有款項可撥
        Job job = m.getJob();
        boolean allApproved = milestones.findByJobIdOrderByDueDateAscIdAsc(job.getId()).stream()
                .allMatch(x -> x.getStatus() == MilestoneStatus.APPROVED);
        if (allApproved) job.close();
    }
}
