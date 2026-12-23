package tw.freelancefair.contract.dto;

import tw.freelancefair.review.Side;

/** 案件的簽約情形；還沒有合約時 contract 為 null，required 表示簽完才能存入託管 */
public record JobContractResponse(Long jobId, boolean required, Side myRole, ContractResponse contract) {}
