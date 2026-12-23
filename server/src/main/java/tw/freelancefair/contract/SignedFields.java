package tw.freelancefair.contract;

import java.time.Instant;
import tw.freelancefair.review.Side;

/** 除了合約內容以外，受數位簽章保護的欄位；任何一項被改動都會驗章失敗 */
public record SignedFields(
        Long contractId,
        Side role,
        String signerName,
        String idLast4,
        String certificateSerial,
        SignMethod method,
        Instant signedAt
) {
    /** 固定格式的簽章內容；一行一欄，姓名不允許換行，因此不會混淆 */
    String payload(String contentHash) {
        return String.join("\n", "FAIRGIG-CONTRACT-V1",
                "contract=" + contractId,
                "sha256=" + contentHash,
                "role=" + role,
                "name=" + signerName,
                "idLast4=" + idLast4,
                "certificate=" + certificateSerial,
                "method=" + method,
                "signedAt=" + signedAt.getEpochSecond());
    }
}
