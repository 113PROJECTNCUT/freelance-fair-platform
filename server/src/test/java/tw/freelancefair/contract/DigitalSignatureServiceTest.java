package tw.freelancefair.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import tw.freelancefair.review.Side;

class DigitalSignatureServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T03:00:00Z");
    private final DigitalSignatureService service = new DigitalSignatureService();
    private final String hash = DigitalSignatureService.sha256("報酬 40,000 元");
    private final SignedFields fields = fields(1L, Side.CLIENT, "王小明", "1234", "SIM-1", SignMethod.CARD, NOW);
    private final DigitalSignatureService.Signed signed = service.sign(hash, fields);

    private static SignedFields fields(Long id, Side role, String name, String last4, String serial, SignMethod method, Instant at) {
        return new SignedFields(id, role, name, last4, serial, method, at);
    }

    private boolean verify(String h, SignedFields f) {
        return service.verify(h, f, signed.publicKey(), signed.signature());
    }

    @Test
    void 雜湊值與標準答案相同() {
        assertThat(DigitalSignatureService.sha256("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void 未竄改有效() {
        assertThat(verify(hash, fields)).isTrue();
    }

    @Test
    void 任何受保護的欄位被改動都無效() {
        assertThat(verify(DigitalSignatureService.sha256("報酬 400,000 元"), fields)).isFalse();
        assertThat(verify(hash, fields(2L, Side.CLIENT, "王小明", "1234", "SIM-1", SignMethod.CARD, NOW))).isFalse();
        assertThat(verify(hash, fields(1L, Side.FREELANCER, "王小明", "1234", "SIM-1", SignMethod.CARD, NOW))).isFalse();
        assertThat(verify(hash, fields(1L, Side.CLIENT, "王大明", "1234", "SIM-1", SignMethod.CARD, NOW))).isFalse();
        assertThat(verify(hash, fields(1L, Side.CLIENT, "王小明", "9999", "SIM-1", SignMethod.CARD, NOW))).isFalse();
        assertThat(verify(hash, fields(1L, Side.CLIENT, "王小明", "1234", "SIM-2", SignMethod.CARD, NOW))).isFalse();
        assertThat(verify(hash, fields(1L, Side.CLIENT, "王小明", "1234", "SIM-1", SignMethod.MOBILE, NOW))).isFalse();
        assertThat(verify(hash, fields(1L, Side.CLIENT, "王小明", "1234", "SIM-1", SignMethod.CARD, NOW.plusSeconds(1)))).isFalse();
    }

    @Test
    void 簽章或公鑰損壞視為無效() {
        assertThat(service.verify(hash, fields, signed.publicKey(), "不是 Base64")).isFalse();
        assertThat(service.verify(hash, fields, "AAAA", signed.signature())).isFalse();
    }
}
