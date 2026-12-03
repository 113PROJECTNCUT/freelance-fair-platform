package tw.freelancefair.milestone;

import jakarta.persistence.*;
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

    protected Milestone() {
    }

    public Milestone(Job job, String title, int amount, LocalDate dueDate) {
        this.job = job;
        this.title = title;
        this.amount = amount;
        this.dueDate = dueDate;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public void submit(String note) {
        this.status = MilestoneStatus.SUBMITTED;
        this.submissionNote = note;
        this.submittedAt = Instant.now();
    }

    public void approve() {
        this.status = MilestoneStatus.APPROVED;
        this.approvedAt = Instant.now();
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
}
