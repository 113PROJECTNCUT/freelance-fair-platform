package tw.freelancefair.contract.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 送簽設定；signDays 為簽署期限天數，不填為 7 天（openspec: add-contract-signing-deadline） */
public record CreateContractRequest(
        @Min(value = 1, message = "簽署期限需 1–14 天")
        @Max(value = 14, message = "簽署期限需 1–14 天")
        Integer signDays
) {}
