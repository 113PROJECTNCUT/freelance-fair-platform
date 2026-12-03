package tw.freelancefair.review;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractReviewRepository extends JpaRepository<ContractReview, Long> {

    List<ContractReview> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);

    Optional<ContractReview> findByIdAndOwnerId(Long id, Long ownerId);
}
