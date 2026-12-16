package tw.freelancefair.wallet;

import jakarta.persistence.*;
import java.time.Instant;
import tw.freelancefair.user.User;

/** 會員的虛擬錢包（新台幣整數）（openspec: add-wallet-and-milestone-escrow） */
@Entity
@Table(name = "wallets", uniqueConstraints = @UniqueConstraint(name = "uk_wallet_user", columnNames = "user_id"))
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private long balance;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Wallet() {
    }

    public Wallet(User user) {
        this.user = user;
        this.updatedAt = Instant.now();
    }

    void add(long delta) {
        this.balance += delta;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public long getBalance() { return balance; }
}
