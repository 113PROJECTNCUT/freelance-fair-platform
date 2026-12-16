package tw.freelancefair.wallet.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TopupRequest(
        @NotNull(message = "請輸入儲值金額")
        @Min(value = 1, message = "儲值金額至少 1 元")
        @Max(value = 100_000, message = "單次儲值最多 100,000 元")
        Integer amount
) {}
