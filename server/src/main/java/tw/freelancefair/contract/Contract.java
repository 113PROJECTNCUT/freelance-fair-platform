package tw.freelancefair.contract;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tw.freelancefair.job.Job;
import tw.freelancefair.review.Side;
import tw.freelancefair.user.User;

/** 案件合約；全文是產生當下的快照，之後不再修改（openspec: add-contract-signing） */
@Entity
@Table(name = "contracts", indexes = @Index(name = "idx_contract_job", columnList = "job_id"))
public class Contract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "freelancer_id", nullable = false)
    private User freelancer;

    @Lob
    @Column(nullable = false, length = 1_000_000)
    private String content;

    /** 合約全文的 SHA-256（十六進位） */
    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ContractStatus status = ContractStatus.PENDING_SIGNATURE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** 簽署期限；NULL 為期限功能上線前送簽的合約，視為沒有期限（openspec: add-contract-signing-deadline） */
    @Column(name = "sign_deadline", updatable = false)
    private Instant signDeadline;

    /** 雙方都簽完、合約生效的時間 */
    @Column(name = "signed_at")
    private Instant signedAt;

    @OneToMany(mappedBy = "contract", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<ContractSignature> signatures = new ArrayList<>();

    protected Contract() {
    }

    public Contract(Job job, User client, User freelancer, String content, String contentHash, Instant createdAt,
                    Instant signDeadline) {
        this.job = job;
        this.client = client;
        this.freelancer = freelancer;
        this.content = content;
        this.contentHash = contentHash;
        this.createdAt = createdAt;
        this.signDeadline = signDeadline;
    }

    /** 加入一方的簽章；雙方都簽完就生效 */
    public void addSignature(ContractSignature signature) {
        signatures.add(signature);
        if (signatureOf(Side.CLIENT).isPresent() && signatureOf(Side.FREELANCER).isPresent()) {
            this.status = ContractStatus.SIGNED;
            this.signedAt = signature.getSignedAt();
        }
    }

    /** 現在的狀態；待簽署且已過期限就是逾期，已簽完的合約不受期限影響 */
    public ContractStatus statusAt(Instant now) {
        boolean expired = status == ContractStatus.PENDING_SIGNATURE && signDeadline != null && !now.isBefore(signDeadline);
        return expired ? ContractStatus.EXPIRED : status;
    }

    public Optional<ContractSignature> signatureOf(Side role) {
        return signatures.stream().filter(s -> s.getSignerRole() == role).findFirst();
    }

    /** 會員在這份合約的角色；不是合約雙方時為 null */
    public Side roleOf(Long userId) {
        if (Objects.equals(client.getId(), userId)) return Side.CLIENT;
        if (Objects.equals(freelancer.getId(), userId)) return Side.FREELANCER;
        return null;
    }

    public Long getId() { return id; }
    public Job getJob() { return job; }
    public User getClient() { return client; }
    public User getFreelancer() { return freelancer; }
    public String getContent() { return content; }
    public String getContentHash() { return contentHash; }
    public Instant getSignDeadline() { return signDeadline; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSignedAt() { return signedAt; }
    public List<ContractSignature> getSignatures() { return signatures; }
}
