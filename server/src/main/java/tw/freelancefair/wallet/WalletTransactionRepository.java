package tw.freelancefair.wallet;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    List<WalletTransaction> findTop50ByUserIdOrderByCreatedAtDescIdDesc(Long userId);
}
