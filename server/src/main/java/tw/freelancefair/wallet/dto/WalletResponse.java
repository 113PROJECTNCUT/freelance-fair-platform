package tw.freelancefair.wallet.dto;

import java.time.Instant;
import java.util.List;
import tw.freelancefair.wallet.TransactionType;
import tw.freelancefair.wallet.WalletTransaction;

/** balance：可用餘額；heldAmount：我身為發案方目前託管中的金額 */
public record WalletResponse(long balance, long heldAmount, List<Tx> transactions) {

    public record Tx(Long id, TransactionType type, long amount, long balanceAfter, String description,
                     Long milestoneId, Instant createdAt) {
        public static Tx from(WalletTransaction t) {
            return new Tx(t.getId(), t.getType(), t.getAmount(), t.getBalanceAfter(), t.getDescription(),
                    t.getMilestoneId(), t.getCreatedAt());
        }
    }
}
