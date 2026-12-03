package tw.freelancefair.milestone.dto;

import jakarta.validation.constraints.Size;

public record SubmitRequest(
        @Size(max = 500, message = "交付說明最多 500 字")
        String note
) {}
