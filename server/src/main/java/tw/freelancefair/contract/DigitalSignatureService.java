package tw.freelancefair.contract;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * 數位簽章（openspec: add-contract-signing）。
 * 自然人憑證是模擬的：每次簽署產生一組 RSA 金鑰代替卡片中的金鑰，私鑰簽完就丟棄；雜湊、簽章與驗章是真的計算。
 */
@Component
public class DigitalSignatureService {

    public static final String ALGORITHM = "SHA256withRSA";
    private final SecureRandom random = new SecureRandom();

    /** 簽章結果；不包含私鑰 */
    public record Signed(String publicKey, String signature) {}

    public static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 模擬憑證序號，SIM 開頭以免被誤認為真的憑證 */
    public String newCertificateSerial() {
        byte[] bytes = new byte[8];
        random.nextBytes(bytes);
        return "SIM-" + HexFormat.of().withUpperCase().formatHex(bytes);
    }

    public Signed sign(String contentHash, SignedFields fields) {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048, random);
            KeyPair keys = generator.generateKeyPair();
            Signature signer = Signature.getInstance(ALGORITHM);
            signer.initSign(keys.getPrivate());
            signer.update(fields.payload(contentHash).getBytes(StandardCharsets.UTF_8));
            Base64.Encoder base64 = Base64.getEncoder();
            return new Signed(base64.encodeToString(keys.getPublic().getEncoded()), base64.encodeToString(signer.sign()));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("無法產生數位簽章", e);
        }
    }

    /** 公鑰或簽章本身被改壞時也視為無效 */
    public boolean verify(String contentHash, SignedFields fields, String publicKey, String signature) {
        try {
            Base64.Decoder base64 = Base64.getDecoder();
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(base64.decode(publicKey)));
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(key);
            verifier.update(fields.payload(contentHash).getBytes(StandardCharsets.UTF_8));
            return verifier.verify(base64.decode(signature));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
