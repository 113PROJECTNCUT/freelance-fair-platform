package tw.freelancefair.milestone.dto;

import java.time.LocalDate;
import tw.freelancefair.milestone.Milestone;
import tw.freelancefair.milestone.MilestoneStatus;

/**
 * 一個里程碑。daysLeft：距到期天數（逾期為負數）；dueState：OVERDUE／DUE_SOON，已驗收或還早則為 null。
 */
public record MilestoneResponse(
        Long id,
        Long jobId,
        String title,
        int amount,
        LocalDate dueDate,
        MilestoneStatus status,
        String submissionNote,
        String revisionReason,
        long daysLeft,
        String dueState
) {
    public static final int DUE_SOON_DAYS = 3;

    public static String dueState(MilestoneStatus status, long daysLeft) {
        if (status == MilestoneStatus.APPROVED) return null;
        if (daysLeft < 0) return "OVERDUE";
        if (daysLeft <= DUE_SOON_DAYS) return "DUE_SOON";
        return null;
    }

    public static MilestoneResponse from(Milestone m, LocalDate today) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(today, m.getDueDate());
        return new MilestoneResponse(m.getId(), m.getJob().getId(), m.getTitle(), m.getAmount(), m.getDueDate(),
                m.getStatus(), m.getSubmissionNote(), m.getRevisionReason(), days, dueState(m.getStatus(), days));
    }
}
