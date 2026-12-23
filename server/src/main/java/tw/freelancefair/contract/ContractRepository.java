package tw.freelancefair.contract;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tw.freelancefair.job.Job;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    /** 案件目前的合約（最新一份） */
    Optional<Contract> findFirstByJobIdOrderByIdDesc(Long jobId);

    /** 簽署時使用：SELECT … FOR UPDATE，避免雙方同時簽署時都以為對方還沒簽 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contract c where c.id = :id")
    Optional<Contract> findForUpdate(@Param("id") Long id);

    /** 我刊登的案件中，需要簽約，但還沒有產生合約或合約已逾期的 */
    @Query("""
            select j from Job j
            where j.client.id = :userId and j.contractRequired = true
              and j.status = tw.freelancefair.job.JobStatus.IN_PROGRESS
              and not exists (select c.id from Contract c where c.job = j
                    and (c.status = tw.freelancefair.contract.ContractStatus.SIGNED
                         or c.signDeadline is null or c.signDeadline > :now))
            order by j.id
            """)
    List<Job> findJobsToSend(@Param("userId") Long userId, @Param("now") Instant now);

    /** 我是合約雙方之一、還沒簽署、也沒有逾期的待簽合約 */
    @Query("""
            select c from Contract c join fetch c.job
            where c.status = tw.freelancefair.contract.ContractStatus.PENDING_SIGNATURE
              and (c.signDeadline is null or c.signDeadline > :now)
              and (c.client.id = :userId or c.freelancer.id = :userId)
              and not exists (select s.id from ContractSignature s where s.contract = c and s.signer.id = :userId)
            order by c.id
            """)
    List<Contract> findToSign(@Param("userId") Long userId, @Param("now") Instant now);
}
