package tw.freelancefair.milestone.dto;

import java.time.LocalDate;
import tw.freelancefair.milestone.EscrowStatus;
import tw.freelancefair.milestone.MilestoneStatus;

/**
 * 我的里程碑待辦（openspec: update-member-center-modes）。
 * myRole 為 FREELANCER 或 CLIENT；kind 為 DUE_SOON、OVERDUE、AWAITING_APPROVAL、UNFUNDED；
 * date 在 AWAITING_APPROVAL 時是驗收期限，其他是到期日；daysLeft 以台灣時間計算。
 */
public record TodoResponse(
        Long milestoneId,
        Long jobId,
        String jobTitle,
        String title,
        String myRole,
        String kind,
        LocalDate date,
        long daysLeft,
        MilestoneStatus status,
        EscrowStatus escrowStatus
) {}
