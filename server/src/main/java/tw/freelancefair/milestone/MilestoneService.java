package tw.freelancefair.milestone;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.freelancefair.application.ApplicationStatus;
import tw.freelancefair.application.JobApplication;
import tw.freelancefair.application.JobApplicationRepository;
import tw.freelancefair.common.ApiException;
import tw.freelancefair.contract.ContractService;
import tw.freelancefair.job.Job;
import tw.freelancefair.job.JobRepository;
import tw.freelancefair.job.JobStatus;
import tw.freelancefair.milestone.dto.*;
import tw.freelancefair.milestone.dto.JobMilestonesResponse.Party;
import tw.freelancefair.user.User;

/** 里程碑與到期提醒（openspec: add-milestones） */
@Service
public class MilestoneService {

    static final String CLIENT = "CLIENT";
    static final String FREELANCER = "FREELANCER";

    private final MilestoneRepository milestones;
    private final JobRepository jobs;
    private final JobApplicationRepository applications;
    private final EscrowService escrow;
    private final ContractService contracts;
    private final Clock clock;

    public MilestoneService(MilestoneRepository milestones, JobRepository jobs,
                            JobApplicationRepository applications, EscrowService escrow,
                            ContractService contracts, Clock clock) {
        this.milestones = milestones;
        this.jobs = jobs;
        this.applications = applications;
        this.escrow = escrow;
        this.contracts = contracts;
        this.clock = clock;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    // ── 查看／新增／刪除 ──

    @Transactional(readOnly = true)
    public JobMilestonesResponse list(Long userId, Long jobId) {
        Job job = loadJob(jobId);
        User freelancer = freelancerOf(job);
        String role = roleOf(job, freelancer, userId);
        if (role == null) throw new ApiException(HttpStatus.FORBIDDEN, "只有發案方與被選定的接案者可以查看里程碑");
        return overview(job, freelancer, role);
    }

    @Transactional
    public MilestoneResponse create(Long userId, Long jobId, CreateMilestoneRequest req) {
        Job job = loadJob(jobId);
        requireClient(job, userId, "只有發案方可以新增里程碑");
        if (job.getStatus() != JobStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "選定接案者後、結案前才能新增里程碑");
        }
        if (req.dueDate().isBefore(today())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "到期日不能早於今天", "dueDate");
        }
        Milestone m = milestones.save(new Milestone(job, req.title().strip(), req.amount(), req.dueDate(),
                req.acceptanceDays() == null ? Milestone.DEFAULT_ACCEPTANCE_DAYS : req.acceptanceDays()));
        return MilestoneResponse.from(m, today());
    }

    @Transactional
    public void delete(Long userId, Long milestoneId) {
        Milestone m = loadMilestone(milestoneId);
        requireClient(m.getJob(), userId, "只有發案方可以刪除里程碑");
        if (m.getStatus() != MilestoneStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "已交付或已驗收的里程碑不能刪除");
        }
        if (m.getEscrowStatus() == EscrowStatus.HELD) escrow.refund(m); // 已託管的款項退回發案方
        milestones.delete(m);
    }

    // ── 託管（openspec: add-wallet-and-milestone-escrow） ──

    @Transactional
    public MilestoneResponse fund(Long userId, Long milestoneId) {
        Milestone m = loadMilestone(milestoneId);
        requireClient(m.getJob(), userId, "只有發案方可以存入託管");
        if (m.getStatus() == MilestoneStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "已驗收的里程碑不需要託管");
        }
        if (m.getEscrowStatus() != EscrowStatus.UNFUNDED) {
            throw new ApiException(HttpStatus.CONFLICT, "這個里程碑已經存入託管");
        }
        if (contracts.isPending(m.getJob())) {
            throw new ApiException(HttpStatus.CONFLICT, "雙方簽署合約後才能存入託管");
        }
        escrow.fund(m);
        return MilestoneResponse.from(m, today());
    }

    // ── 交付／驗收／退回 ──

    @Transactional
    public MilestoneResponse submit(Long userId, Long milestoneId, SubmitRequest req) {
        Milestone m = loadMilestone(milestoneId);
        User freelancer = freelancerOf(m.getJob());
        if (freelancer == null || !Objects.equals(freelancer.getId(), userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只有被選定的接案者可以交付");
        }
        if (m.getStatus() != MilestoneStatus.PENDING && m.getStatus() != MilestoneStatus.REVISION) {
            throw new ApiException(HttpStatus.CONFLICT, "這個里程碑目前不能交付");
        }
        if (m.getEscrowStatus() != EscrowStatus.HELD) {
            throw new ApiException(HttpStatus.CONFLICT, "發案方尚未把這一期的款項存入託管，暫時不能交付");
        }
        String note = req == null || req.note() == null || req.note().isBlank() ? null : req.note().strip();
        m.submit(note, Instant.now(clock));
        return MilestoneResponse.from(m, today());
    }

    @Transactional
    public MilestoneResponse approve(Long userId, Long milestoneId) {
        Milestone m = loadMilestone(milestoneId);
        Job job = m.getJob();
        requireClient(job, userId, "只有發案方可以驗收");
        requireSubmitted(m);
        escrow.approveAndRelease(m, false); // 撥款給接案者；全部驗收後結案
        return MilestoneResponse.from(m, today());
    }

    @Transactional
    public MilestoneResponse reject(Long userId, Long milestoneId, RejectRequest req) {
        Milestone m = loadMilestone(milestoneId);
        requireClient(m.getJob(), userId, "只有發案方可以退回");
        requireSubmitted(m);
        m.requestRevision(req.reason().strip());
        return MilestoneResponse.from(m, today());
    }

    // ── 到期提醒 ──

    @Transactional(readOnly = true)
    public List<ReminderResponse> reminders(Long userId) {
        LocalDate today = today();
        return milestones.findReminders(userId, today.plusDays(MilestoneResponse.DUE_SOON_DAYS)).stream()
                .map(m -> {
                    long days = ChronoUnit.DAYS.between(today, m.getDueDate());
                    Job job = m.getJob();
                    String role = Objects.equals(job.getClient().getId(), userId) ? CLIENT : FREELANCER;
                    return new ReminderResponse(m.getId(), job.getId(), job.getTitle(), m.getTitle(), m.getDueDate(),
                            days, days < 0 ? "OVERDUE" : "DUE_SOON", m.getStatus(), role);
                })
                .toList();
    }

    // ── 我的待辦（openspec: update-member-center-modes） ──

    @Transactional(readOnly = true)
    public List<TodoResponse> todos(Long userId) {
        LocalDate today = today();
        LocalDate limit = today.plusDays(MilestoneResponse.DUE_SOON_DAYS);
        List<TodoResponse> result = new ArrayList<>();
        for (Milestone m : milestones.findFreelancerTodos(userId, limit)) {
            result.add(todo(m, FREELANCER, dueKind(m, today), m.getDueDate(), today));
        }
        for (Milestone m : milestones.findClientOpen(userId)) {
            if (m.getStatus() == MilestoneStatus.SUBMITTED) {
                LocalDate deadline = LocalDate.ofInstant(m.autoApproveAt(), clock.getZone());
                result.add(todo(m, CLIENT, "AWAITING_APPROVAL", deadline, today));
            } else if (m.getStatus() == MilestoneStatus.PENDING && m.getEscrowStatus() == EscrowStatus.UNFUNDED) {
                result.add(todo(m, CLIENT, "UNFUNDED", m.getDueDate(), today));
            } else if (!m.getDueDate().isAfter(limit)) {
                result.add(todo(m, CLIENT, dueKind(m, today), m.getDueDate(), today));
            }
        }
        result.sort(Comparator.comparing(TodoResponse::date).thenComparing(TodoResponse::milestoneId));
        return result;
    }

    private static String dueKind(Milestone m, LocalDate today) {
        return m.getDueDate().isBefore(today) ? "OVERDUE" : "DUE_SOON";
    }

    private static TodoResponse todo(Milestone m, String role, String kind, LocalDate date, LocalDate today) {
        Job job = m.getJob();
        return new TodoResponse(m.getId(), job.getId(), job.getTitle(), m.getTitle(), role, kind, date,
                ChronoUnit.DAYS.between(today, date), m.getStatus(), m.getEscrowStatus());
    }

    // ── 工具 ──

    private JobMilestonesResponse overview(Job job, User freelancer, String role) {
        LocalDate today = today();
        List<MilestoneResponse> list = milestones.findByJobIdOrderByDueDateAscIdAsc(job.getId()).stream()
                .map(m -> MilestoneResponse.from(m, today)).toList();
        int total = list.stream().mapToInt(MilestoneResponse::amount).sum();
        int approved = list.stream().filter(m -> m.status() == MilestoneStatus.APPROVED)
                .mapToInt(MilestoneResponse::amount).sum();
        return new JobMilestonesResponse(job.getId(), job.getTitle(), job.getStatus(),
                new Party(job.getClient().getId(), job.getClient().getDisplayName()),
                freelancer == null ? null : new Party(freelancer.getId(), freelancer.getDisplayName()),
                role, total, approved, contracts.isPending(job), list);
    }

    private User freelancerOf(Job job) {
        return applications.findFirstByJobIdAndStatus(job.getId(), ApplicationStatus.ACCEPTED)
                .map(JobApplication::getApplicant).orElse(null);
    }

    private static String roleOf(Job job, User freelancer, Long userId) {
        if (Objects.equals(job.getClient().getId(), userId)) return CLIENT;
        if (freelancer != null && Objects.equals(freelancer.getId(), userId)) return FREELANCER;
        return null;
    }

    private Job loadJob(Long jobId) {
        return jobs.findById(jobId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "找不到這個案件"));
    }

    private Milestone loadMilestone(Long id) {
        return milestones.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "找不到這個里程碑"));
    }

    private static void requireClient(Job job, Long userId, String message) {
        if (!Objects.equals(job.getClient().getId(), userId)) throw new ApiException(HttpStatus.FORBIDDEN, message);
    }

    private static void requireSubmitted(Milestone m) {
        if (m.getStatus() != MilestoneStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.CONFLICT, "接案者交付後才能驗收或退回");
        }
    }
}
