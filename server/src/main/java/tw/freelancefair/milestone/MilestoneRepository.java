package tw.freelancefair.milestone;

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
}
