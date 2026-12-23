package tw.freelancefair.contract.dto;

import java.time.Instant;
import java.util.List;
import tw.freelancefair.contract.*;
import tw.freelancefair.review.Side;

/** 合約全文與雙方簽署情形 */
public record ContractResponse(Long id, Long jobId, ContractStatus status, String content, String contentHash,
                               Instant createdAt, Instant signedAt, List<SignatureInfo> signatures) {

    public record SignatureInfo(Side role, String signerName, String idLast4, SignMethod signMethod,
                                String certificateSerial, String algorithm, String signature, Instant signedAt) {}

    public static ContractResponse from(Contract c) {
        return new ContractResponse(c.getId(), c.getJob().getId(), c.getStatus(), c.getContent(), c.getContentHash(),
                c.getCreatedAt(), c.getSignedAt(),
                c.getSignatures().stream().map(s -> new SignatureInfo(s.getSignerRole(), s.getSignerName(), s.getIdLast4(),
                        s.getSignMethod(), s.getCertificateSerial(), DigitalSignatureService.ALGORITHM,
                        s.getSignature(), s.getSignedAt())).toList());
    }
}
