package tw.freelancefair.milestone.dto;

import java.util.List;
import tw.freelancefair.job.JobStatus;

/** 案件的里程碑總覽；myRole 為 CLIENT 或 FREELANCER；contractPending 為 true 時要先簽完合約才能存入託管 */
public record JobMilestonesResponse(
        Long jobId,
        String jobTitle,
        JobStatus jobStatus,
        Party client,
        Party freelancer,
        String myRole,
        int totalAmount,
        int approvedAmount,
        boolean contractPending,
        List<MilestoneResponse> milestones
) {
    public record Party(Long id, String displayName) {}
}
