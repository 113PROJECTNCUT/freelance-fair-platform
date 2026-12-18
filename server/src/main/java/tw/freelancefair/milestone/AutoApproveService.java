package tw.freelancefair.milestone;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 逾期自動驗收：交付超過驗收期仍待驗收的里程碑，自動驗收並撥款。
 * 不用排程（Render 免費方案會休眠），而是在雙方查看里程碑、提醒、錢包前先執行。
 * openspec: add-wallet-and-milestone-escrow
 */
@Service
public class AutoApproveService {

    private final MilestoneRepository milestones;
    private final EscrowService escrow;
    private final Clock clock;

    public AutoApproveService(MilestoneRepository milestones, EscrowService escrow, Clock clock) {
        this.milestones = milestones;
        this.escrow = escrow;
        this.clock = clock;
    }

    /** 回傳本次自動驗收的筆數；獨立 transaction，不受呼叫端唯讀 transaction 影響 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int sweep() {
        Instant now = Instant.now(clock);
        // 各里程碑驗收期不同：先以最短驗收期粗篩，再逐筆判斷（openspec: update-escrow-acceptance-period）
        Instant cutoff = now.minus(Duration.ofDays(Milestone.MIN_ACCEPTANCE_DAYS));
        var due = milestones.findAutoApprovable(cutoff).stream()
                .filter(m -> m.autoApproveAt() != null && m.autoApproveAt().isBefore(now))
                .toList();
        for (Milestone m : due) escrow.approveAndRelease(m, true);
        return due.size();
    }
}
