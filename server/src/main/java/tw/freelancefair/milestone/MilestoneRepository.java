package tw.freelancefair.milestone;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MilestoneRepository extends JpaRepository<Milestone, Long> {

    List<Milestone> findByJobIdOrderByDueDateAscIdAsc(Long jobId);

    /** 我參與的案件中，尚未驗收且到期日在 limit 以前的里程碑（含已逾期） */
    @Query("""
            select m from Milestone m join fetch m.job j
            where m.status <> tw.freelancefair.milestone.MilestoneStatus.APPROVED
              and m.dueDate <= :limit
              and (j.client.id = :userId or exists (
                    select a.id from JobApplication a
                    where a.job = j and a.applicant.id = :userId
                      and a.status = tw.freelancefair.application.ApplicationStatus.ACCEPTED))
            order by m.dueDate asc, m.id asc
            """)
    List<Milestone> findReminders(@Param("userId") Long userId, @Param("limit") LocalDate limit);

    /** 我是被選定接案者的案件中，待交付或退回修改、到期日在 limit 以前的里程碑（openspec: update-member-center-modes） */
    @Query("""
            select m from Milestone m join fetch m.job j
            where m.status in (tw.freelancefair.milestone.MilestoneStatus.PENDING,
                               tw.freelancefair.milestone.MilestoneStatus.REVISION)
              and m.dueDate <= :limit
              and exists (select a.id from JobApplication a
                          where a.job = j and a.applicant.id = :userId
                            and a.status = tw.freelancefair.application.ApplicationStatus.ACCEPTED)
            """)
    List<Milestone> findFreelancerTodos(@Param("userId") Long userId, @Param("limit") LocalDate limit);

    /** 我是發案方的案件中，尚未驗收的里程碑（openspec: update-member-center-modes） */
    @Query("""
            select m from Milestone m join fetch m.job j
            where j.client.id = :userId
              and m.status <> tw.freelancefair.milestone.MilestoneStatus.APPROVED
            """)
    List<Milestone> findClientOpen(@Param("userId") Long userId);

    /** 我身為發案方，目前託管中的總金額（openspec: add-wallet-and-milestone-escrow） */
    @Query("""
            select coalesce(sum(m.amount), 0L) from Milestone m
            where m.job.client.id = :userId and m.escrowStatus = tw.freelancefair.milestone.EscrowStatus.HELD
            """)
    long sumHeldByClient(@Param("userId") Long userId);

    /** 交付時間早於 cutoff、仍待驗收的里程碑（逾期自動驗收） */
    @Query("""
            select m from Milestone m join fetch m.job
            where m.status = tw.freelancefair.milestone.MilestoneStatus.SUBMITTED and m.submittedAt < :cutoff
            """)
    List<Milestone> findAutoApprovable(@Param("cutoff") Instant cutoff);
}
