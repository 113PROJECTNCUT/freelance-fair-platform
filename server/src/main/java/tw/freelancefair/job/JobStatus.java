package tw.freelancefair.job;

public enum JobStatus {
    OPEN,        // 招募中
    IN_PROGRESS, // 進行中（已選定接案者）
    CLOSED,      // 已結案（里程碑全部驗收）
    CANCELLED    // 已取消（發案方在招募中取消；openspec: add-job-cancellation）
}
