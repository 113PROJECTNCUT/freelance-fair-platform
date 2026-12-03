package tw.freelancefair.review;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.freelancefair.application.JobApplicationRepository;
import tw.freelancefair.common.ApiException;
import tw.freelancefair.job.Job;
import tw.freelancefair.job.JobRepository;
import tw.freelancefair.review.ContractReviewEngine.Finding;
import tw.freelancefair.review.dto.*;
import tw.freelancefair.review.dto.ReviewResponse.FindingDto;
import tw.freelancefair.review.dto.ReviewResponse.JobRef;
import tw.freelancefair.review.dto.ReviewResponse.Risk;
import tw.freelancefair.user.User;
import tw.freelancefair.user.UserRepository;

/** 合約審查（openspec: add-contract-review-api） */
@Service
public class ReviewService {

    private final ContractReviewEngine engine;
    private final ContractReviewRepository reviews;
    private final JobRepository jobs;
    private final JobApplicationRepository applications;
    private final UserRepository users;

    public ReviewService(ContractReviewEngine engine, ContractReviewRepository reviews, JobRepository jobs,
                         JobApplicationRepository applications, UserRepository users) {
        this.engine = engine;
        this.reviews = reviews;
        this.jobs = jobs;
        this.applications = applications;
        this.users = users;
    }

    @Transactional
    public ReviewResponse create(Long userId, CreateReviewRequest req) {
        User owner = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "請先登入"));
        if (req.perspective() == Side.BOTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "請選擇接案者或發案方", "perspective");
        }
        Job job = null;
        if (req.jobId() != null) {
            job = jobs.findById(req.jobId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "找不到這個案件"));
            boolean isClient = Objects.equals(job.getClient().getId(), userId);
            if (!isClient && !applications.existsByJobIdAndApplicantId(job.getId(), userId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "只能綁定自己刊登或應徵過的案件");
            }
        }
        String text = req.contractText().strip();
        var result = engine.review(text);
        var saved = reviews.save(new ContractReview(owner, job, req.perspective(), text,
                result.freelancerScore(), result.clientScore(), ContractReviewEngine.ENGINE));
        return toResponse(saved, result);
    }

    @Transactional(readOnly = true)
    public ReviewResponse get(Long userId, Long id) {
        // 別人的審查回 404，不透露是否存在
        ContractReview r = reviews.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "找不到這筆審查"));
        return toResponse(r, engine.review(r.getContractText()));
    }

    @Transactional(readOnly = true)
    public List<ReviewListItem> mine(Long userId) {
        return reviews.findByOwnerIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(r -> new ReviewListItem(r.getId(), r.getPerspective(), r.myScore(),
                        ContractReviewEngine.level(r.myScore()), jobRef(r.getJob()), r.getCreatedAt()))
                .toList();
    }

    // ── 組成結果 ──

    private static final Comparator<FindingDto> ORDER = Comparator
            .comparing((FindingDto f) -> !f.againstMe())                       // 對我不利優先
            .thenComparing(f -> !"high".equals(f.severity()))                  // 高風險優先
            .thenComparing(f -> f.clauseIndex() == null ? Integer.MAX_VALUE : f.clauseIndex()); // 條款順序，缺漏放後面

    private ReviewResponse toResponse(ContractReview r, ContractReviewEngine.Result result) {
        Side me = r.getPerspective();
        Side other = me == Side.FREELANCER ? Side.CLIENT : Side.FREELANCER;
        List<Finding> all = result.findings();

        List<FindingDto> findings = all.stream()
                .map(f -> new FindingDto(f.ruleId(), f.label(), f.against(), f.severity(), f.plain(), f.fix(),
                        f.clauseIndex(), f.clauseText(), f.conflictWith(), ContractReviewEngine.isAgainst(f, me)))
                .sorted(ORDER)
                .toList();

        int myScore = me == Side.FREELANCER ? result.freelancerScore() : result.clientScore();
        int otherScore = me == Side.FREELANCER ? result.clientScore() : result.freelancerScore();
        Risk myRisk = new Risk(myScore, ContractReviewEngine.level(myScore), countAgainst(all, me));
        Risk otherRisk = new Risk(otherScore, ContractReviewEngine.level(otherScore), countAgainst(all, other));

        return new ReviewResponse(r.getId(), me, jobRef(r.getJob()), myRisk, otherRisk, result.clauseCount(),
                findings, summary(me, findings), r.getEngine(), ContractReviewEngine.DISCLAIMER, r.getCreatedAt());
    }

    private static int countAgainst(List<Finding> all, Side side) {
        return (int) all.stream().filter(f -> ContractReviewEngine.isAgainst(f, side)).count();
    }

    /** 白話摘要（模板）；之後可換成 LLM 產生 */
    static String summary(Side me, List<FindingDto> sorted) {
        String who = me == Side.FREELANCER ? "接案者" : "發案方";
        List<FindingDto> mine = sorted.stream().filter(FindingDto::againstMe).toList();
        if (mine.isEmpty()) {
            return "以" + who + "立場，這份合約沒有發現明顯對你不利的條款；仍建議逐條確認雙方的權利義務。";
        }
        long high = mine.stream().filter(f -> "high".equals(f.severity())).count();
        Set<String> top = new LinkedHashSet<>();
        for (FindingDto f : mine) {
            if (top.size() == 3) break;
            top.add(f.label());
        }
        return "以" + who + "立場，這份合約有 " + mine.size() + " 項對你不利（其中 " + high + " 項高風險），最需要注意："
                + String.join("、", top) + "。";
    }

    private static JobRef jobRef(Job job) {
        return job == null ? null : new JobRef(job.getId(), job.getTitle());
    }
}
