package tw.freelancefair.contract.dto;

import java.util.List;
import tw.freelancefair.review.Side;

/** 驗章結果；valid 為整體結果，contentIntact 表示合約文字與送簽時相同 */
public record VerifyResponse(boolean valid, boolean contentIntact, String contentHash, String message,
                             List<SignatureResult> signatures) {
    public record SignatureResult(Side role, String signerName, String certificateSerial, boolean valid) {}
}
