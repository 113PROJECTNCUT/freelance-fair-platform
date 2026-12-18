package tw.freelancefair.application;

public enum ApplicationStatus {
    PENDING,  // 待審
    ACCEPTED, // 已錄取（被選定為接案者）
    REJECTED, // 未錄取（發案方選了別人）
    CANCELLED // 案件已取消（openspec: add-job-cancellation）
}
