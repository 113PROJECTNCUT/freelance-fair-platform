package tw.freelancefair.review;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tw.freelancefair.job.Job;
import tw.freelancefair.user.User;

/** 一次合約審查紀錄；發現清單查看時由引擎重算（openspec: add-contract-review-api） */
@Entity
@Table(name = "contract_reviews", indexes = @Index(name = "idx_review_owner", columnList = "owner_id"))
public class ContractReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    /** 綁定的案件（選填） */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private Job job;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Side perspective;

    @Lob
    @Column(name = "contract_text", nullable = false, length = 10000)
    private String contractText;

    @Column(name = "freelancer_score", nullable = false)
    private int freelancerScore;

    @Column(name = "client_score", nullable = false)
    private int clientScore;

    @Column(nullable = false, length = 40)
    private String engine;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ContractReview() {
    }

    public ContractReview(User owner, Job job, Side perspective, String contractText,
                          int freelancerScore, int clientScore, String engine) {
        this.owner = owner;
        this.job = job;
        this.perspective = perspective;
        this.contractText = contractText;
        this.freelancerScore = freelancerScore;
        this.clientScore = clientScore;
        this.engine = engine;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    /** 以本次立場而言的分數 */
    public int myScore() { return perspective == Side.CLIENT ? clientScore : freelancerScore; }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public Job getJob() { return job; }
    public Side getPerspective() { return perspective; }
    public String getContractText() { return contractText; }
    public int getFreelancerScore() { return freelancerScore; }
    public int getClientScore() { return clientScore; }
    public String getEngine() { return engine; }
    public Instant getCreatedAt() { return createdAt; }
}
