package tw.freelancefair.milestone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectRequest(
        @NotBlank(message = "請說明退回原因")
        @Size(max = 200, message = "退回原因最多 200 字")
        String reason
) {}
