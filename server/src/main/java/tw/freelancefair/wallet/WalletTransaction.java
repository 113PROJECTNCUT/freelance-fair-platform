package tw.freelancefair.wallet;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tw.freelancefair.user.User;

/** 錢包收支紀錄；milestoneId 只存編號，不設外鍵，里程碑刪除後紀錄仍保留 */
@Entity
@Table(name = "wallet_transactions", indexes = @Index(name = "idx_wallet_tx_user", columnList = "user_id"))
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    /** 正數為入帳、負數為扣款 */
    @Column(nullable = false)
    private long amount;

    @Column(name = "balance_after", nullable = false)
    private long balanceAfter;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(name = "milestone_id")
    private Long milestoneId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WalletTransaction() {
    }

    public WalletTransaction(User user, TransactionType type, long amount, long balanceAfter, String description,
                             Long milestoneId) {
        this.user = user;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.description = description.length() > 200 ? description.substring(0, 200) : description;
        this.milestoneId = milestoneId;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public TransactionType getType() { return type; }
    public long getAmount() { return amount; }
    public long getBalanceAfter() { return balanceAfter; }
    public String getDescription() { return description; }
    public Long getMilestoneId() { return milestoneId; }
    public Instant getCreatedAt() { return createdAt; }
}
