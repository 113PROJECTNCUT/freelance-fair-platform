package tw.freelancefair.job.dto;

/** 取消案件；原因選填，去除前後空白後最多 200 字（在 service 檢查）（openspec: add-job-cancellation） */
public record CancelJobRequest(String reason) {}
