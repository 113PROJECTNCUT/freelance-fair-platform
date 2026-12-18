package tw.freelancefair.milestone.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateMilestoneRequest(
        @NotBlank(message = "請輸入里程碑名稱")
        @Size(max = 50, message = "里程碑名稱最多 50 字")
        String title,

        @NotNull(message = "請輸入金額")
        @Min(value = 1, message = "金額至少 1 元")
        @Max(value = 10_000_000, message = "金額過高")
        Integer amount,

        /** 不早於今天的檢查在 service 以台灣時間判斷 */
        @NotNull(message = "請選擇到期日")
        LocalDate dueDate,

        /** 驗收期（天），選填，不填為 7（openspec: update-escrow-acceptance-period） */
        @Min(value = 3, message = "驗收期需 3–14 天")
        @Max(value = 14, message = "驗收期需 3–14 天")
        Integer acceptanceDays
) {}
