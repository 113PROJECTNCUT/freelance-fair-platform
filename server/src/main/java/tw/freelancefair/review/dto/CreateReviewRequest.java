package tw.freelancefair.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tw.freelancefair.review.Side;

public record CreateReviewRequest(
        @NotBlank(message = "請貼上或上傳合約內容")
        @Size(min = 20, max = 10000, message = "合約內容需 20–10000 字")
        String contractText,

        @NotNull(message = "請選擇你的立場（接案者或發案方）")
        Side perspective,

        /** 選填：綁定的案件 */
        Long jobId
) {}
