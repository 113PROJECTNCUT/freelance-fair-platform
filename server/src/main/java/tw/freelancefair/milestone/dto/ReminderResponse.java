package tw.freelancefair.milestone.dto;

import java.time.LocalDate;
import tw.freelancefair.milestone.MilestoneStatus;

/** 里程碑到期提醒；kind 為 DUE_SOON 或 OVERDUE；myRole 為 CLIENT 或 FREELANCER */
public record ReminderResponse(
        Long milestoneId,
        Long jobId,
        String jobTitle,
        String title,
        LocalDate dueDate,
        long daysLeft,
        String kind,
        MilestoneStatus status,
        String myRole
) {}
