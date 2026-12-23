package tw.freelancefair.contract.dto;

import java.time.Instant;
import tw.freelancefair.review.Side;

/** 合約待辦；kind 為 TO_SEND（待送簽，contractId 為 null）或 TO_SIGN（待我簽署） */
public record ContractTodoResponse(String kind, Side myRole, Long jobId, String jobTitle, Long contractId,
                                   Instant signDeadline) {}
