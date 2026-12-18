package tw.freelancefair.job;

import static tw.freelancefair.job.JobRepository.*;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.freelancefair.application.ApplicationStatus;
import tw.freelancefair.application.JobApplication;
import tw.freelancefair.application.JobApplicationRepository;
import tw.freelancefair.common.ApiException;
import tw.freelancefair.job.dto.CancelJobRequest;
import tw.freelancefair.job.dto.CreateJobRequest;
import tw.freelancefair.job.dto.JobResponse;
import tw.freelancefair.user.User;
import tw.freelancefair.user.UserRepository;

@Service
public class JobService {

    static final int MAX_RESULTS = 100;

    private final JobRepository jobs;
    private final UserRepository users;
    private final JobApplicationRepository applications;

    public JobService(JobRepository jobs, UserRepository users, JobApplicationRepository applications) {
        this.jobs = jobs;
        this.users = users;
        this.applications = applications;
    }

    private JobResponse toResponse(Job job) {
        return JobResponse.from(job, applications.countByJobId(job.getId()));
    }

    @Transactional
    public JobResponse create(Long userId, CreateJobRequest req) {
        // 任何會員都能刊登，刊登者就是這個案件的發案方
        User client = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "請先登入"));
        if (req.budgetMin() > req.budgetMax()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "預算上限不可低於下限", "budgetMax");
        }
        List<String> criteria = req.acceptanceCriteria().stream().map(String::trim).toList();
        Job job = new Job(client, req.title().trim(), req.category(), req.description().trim(),
                req.budgetMin(), req.budgetMax(), req.deadline(), req.revisionLimit(),
                req.ipOwnership(), req.portfolioAllowed(), criteria);
        return JobResponse.from(jobs.save(job), 0);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> search(JobCategory category, String keyword, Integer minBudget, Integer maxBudget) {
        var spec = hasStatus(JobStatus.OPEN)
                .and(inCategory(category))
                .and(containsKeyword(keyword))
                .and(budgetAtLeast(minBudget))
                .and(budgetAtMost(maxBudget));
        var page = PageRequest.of(0, MAX_RESULTS, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return jobs.findAll(spec, page).map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse get(Long id) {
        return jobs.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "找不到這個案件"));
    }

    @Transactional(readOnly = true)
    public List<JobResponse> mine(Long userId) {
        return jobs.findByClientIdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    // ── 取消案件（openspec: add-job-cancellation） ──

    static final int CANCEL_REASON_MAX = 200;

    @Transactional
    public JobResponse cancel(Long userId, Long jobId, CancelJobRequest req) {
        Job job = jobs.findForUpdate(jobId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "找不到這個案件"));
        if (!Objects.equals(job.getClient().getId(), userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只能取消自己刊登的案件");
        }
        if (job.getStatus() != JobStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "只有招募中的案件可以取消");
        }
        String reason = req == null || req.reason() == null ? null : req.reason().strip();
        if (reason != null && reason.isEmpty()) reason = null;
        if (reason != null && reason.length() > CANCEL_REASON_MAX) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "取消原因最多 " + CANCEL_REASON_MAX + " 字", "reason");
        }
        job.cancel(reason, Instant.now());
        applications.findByJobIdOrderByCreatedAtAscIdAsc(jobId).stream()
                .filter(a -> a.getStatus() == ApplicationStatus.PENDING)
                .forEach(JobApplication::cancel);
        return toResponse(job);
    }
}
