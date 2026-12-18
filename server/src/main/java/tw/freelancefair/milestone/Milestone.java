package tw.freelancefair.milestone;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tw.freelancefair.job.Job;

/** 案件里程碑（openspec: add-milestones） */
@Entity
@Table(name = "milestones", indexes = {
        @Index(name = "idx_milestone_job", columnList = "job_id"),
        @Index(name = "idx_milestone_due", columnList = "due_date")})
public class Milestone {

    /** 驗收期：交付後這麼多天內未驗收也未退回則自動驗收（openspec: update-escrow-acceptance-period） */
    public static final int DEFAULT_ACCEPTANCE_DAYS = 7;
    public static final int MIN_ACCEPTANCE_DAYS = 3;
    public static final int MAX_ACCEPTANCE_DAYS = 14;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(nullable = false, length = 50)
    private String title;

    @Column(nullable = false)
    private int amount;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private MilestoneStatus status = MilestoneStatus.PENDING;

    /** 接案者交付時的說明 */
    @Column(name = "submission_note", length = 500)
    private String submissionNote;

    /** 發案方退回的原因 */
    @Column(name = "revision_reason", length = 200)
    private String revisionReason;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // ── 託管（既有資料為 NULL，一律視為 UNFUNDED） ──

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "escrow_status", length = 20)
    private EscrowStatus escrowStatus;

    @Column(name = "platform_fee")
    private Integer platformFee;

    @Column(name = "payout_amount")
    private Integer payoutAmount;

    @Column(name = "funded_at")
    private Instant fundedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "auto_approved")
    private Boolean autoApproved;

    /** 這一期的驗收期（天）；既有資料為 NULL，一律視為 7 天 */
    @Column(name = "acceptance_days")
    private Integer acceptanceDays;

    protected Milestone() {
    }

    public Milestone(Job job, String title, int amount, LocalDate dueDate) {
        this(job, title, amount, dueDate, DEFAULT_ACCEPTANCE_DAYS);
    }

    public Milestone(Job job, String title, int amount, LocalDate dueDate, int acceptanceDays) {
        this.job = job;
        this.title = title;
        this.amount = amount;
        this.dueDate = dueDate;
        this.acceptanceDays = acceptanceDays;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public void submit(String note, Instant now) {
        this.status = MilestoneStatus.SUBMITTED;
        this.submissionNote = note;
        this.submittedAt = now;
    }

    public void approve(Instant now, boolean auto) {
        this.status = MilestoneStatus.APPROVED;
        this.approvedAt = now;
        this.autoApproved = auto;
    }

    public void markFunded(Instant now) {
        this.escrowStatus = EscrowStatus.HELD;
        this.fundedAt = now;
    }

    public void markReleased(int fee, int payout, Instant now) {
        this.escrowStatus = EscrowStatus.RELEASED;
        this.platformFee = fee;
        this.payoutAmount = payout;
        this.releasedAt = now;
    }

    public void markRefunded() {
        this.escrowStatus = EscrowStatus.REFUNDED;
    }

    /** 自動驗收時間；只有待驗收時才有 */
    public Instant autoApproveAt() {
        return status == MilestoneStatus.SUBMITTED && submittedAt != null ? submittedAt.plus(Duration.ofDays(getAcceptanceDays())) : null;
    }

    public void requestRevision(String reason) {
        this.status = MilestoneStatus.REVISION;
        this.revisionReason = reason;
    }

    public Long getId() { return id; }
    public Job getJob() { return job; }
    public String getTitle() { return title; }
    public int getAmount() { return amount; }
    public LocalDate getDueDate() { return dueDate; }
    public MilestoneStatus getStatus() { return status; }
    public String getSubmissionNote() { return submissionNote; }
    public String getRevisionReason() { return revisionReason; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getApprovedAt() { return approvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public EscrowStatus getEscrowStatus() { return escrowStatus == null ? EscrowStatus.UNFUNDED : escrowStatus; }
    public Integer getPlatformFee() { return platformFee; }
    public Integer getPayoutAmount() { return payoutAmount; }
    public Instant getReleasedAt() { return releasedAt; }
    public boolean isAutoApproved() { return Boolean.TRUE.equals(autoApproved); }
    public int getAcceptanceDays() { return acceptanceDays == null ? DEFAULT_ACCEPTANCE_DAYS : acceptanceDays; }
}
