package tw.freelancefair.contract.dto;

import jakarta.validation.constraints.Size;

/** content 有值時以該文字驗章（竄改示範），不會改變已保存的合約 */
public record VerifyRequest(@Size(max = 100_000, message = "合約文字過長") String content) {}
