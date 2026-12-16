package tw.freelancefair.wallet;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.freelancefair.common.ApiException;
import tw.freelancefair.milestone.MilestoneRepository;
import tw.freelancefair.user.User;
import tw.freelancefair.user.UserRepository;
import tw.freelancefair.wallet.dto.WalletResponse;

/** 虛擬錢包（openspec: add-wallet-and-milestone-escrow）。餘額異動一律先鎖錢包。 */
@Service
public class WalletService {

    private final WalletRepository wallets;
    private final WalletTransactionRepository transactions;
    private final UserRepository users;
    private final MilestoneRepository milestones;

    public WalletService(WalletRepository wallets, WalletTransactionRepository transactions, UserRepository users,
                         MilestoneRepository milestones) {
        this.wallets = wallets;
        this.transactions = transactions;
        this.users = users;
        this.milestones = milestones;
    }

    @Transactional(readOnly = true)
    public WalletResponse summary(Long userId) {
        long balance = wallets.findByUserId(userId).map(Wallet::getBalance).orElse(0L);
        long held = milestones.sumHeldByClient(userId);
        var txs = transactions.findTop50ByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(WalletResponse.Tx::from).toList();
        return new WalletResponse(balance, held, txs);
    }

    @Transactional
    public WalletResponse topup(Long userId, int amount) {
        User user = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "請先登入"));
        credit(user, amount, TransactionType.TOPUP, "模擬儲值", null);
        return summary(userId);
    }

    /** 入帳（amount > 0） */
    @Transactional
    public long credit(User user, long amount, TransactionType type, String description, Long milestoneId) {
        Wallet w = lock(user);
        w.add(amount);
        transactions.save(new WalletTransaction(user, type, amount, w.getBalance(), description, milestoneId));
        return w.getBalance();
    }

    /** 扣款（amount > 0）；餘額不足回 409 且不扣款 */
    @Transactional
    public long debit(User user, long amount, TransactionType type, String description, Long milestoneId) {
        Wallet w = lock(user);
        if (w.getBalance() < amount) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "錢包餘額不足（目前 " + w.getBalance() + " 元，需要 " + amount + " 元），請先儲值");
        }
        w.add(-amount);
        transactions.save(new WalletTransaction(user, type, -amount, w.getBalance(), description, milestoneId));
        return w.getBalance();
    }

    /** 鎖住錢包；第一次使用時建立 */
    private Wallet lock(User user) {
        return wallets.findForUpdate(user.getId()).orElseGet(() -> {
            try {
                wallets.saveAndFlush(new Wallet(user));
            } catch (DataIntegrityViolationException e) {
                // 另一個請求同時建立了，直接鎖它
            }
            return wallets.findForUpdate(user.getId()).orElseThrow();
        });
    }
}
