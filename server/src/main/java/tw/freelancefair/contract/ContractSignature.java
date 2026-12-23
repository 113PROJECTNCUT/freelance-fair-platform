package tw.freelancefair.contract;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tw.freelancefair.review.Side;
import tw.freelancefair.user.User;

/** 合約一方的數位簽章；只存公鑰與簽章，私鑰不保存（openspec: add-contract-signing） */
@Entity
@Table(name = "contract_signatures",
        uniqueConstraints = @UniqueConstraint(name = "uk_signature_contract_role", columnNames = {"contract_id", "signer_role"}))
public class ContractSignature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "signer_id", nullable = false)
    private User signer;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "signer_role", nullable = false, length = 20)
    private Side signerRole;

    /** 模擬憑證上的姓名 */
    @Column(name = "signer_name", nullable = false, length = 30)
    private String signerName;

    /** 模擬憑證上的身分證末四碼；不收完整字號 */
    @Column(name = "id_last4", nullable = false, length = 4)
    private String idLast4;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "sign_method", nullable = false, length = 20)
    private SignMethod signMethod;

    @Column(name = "certificate_serial", nullable = false, length = 40)
    private String certificateSerial;

    /** 驗章用公鑰（X.509 SubjectPublicKeyInfo，Base64） */
    @Column(name = "public_key", nullable = false, length = 1000)
    private String publicKey;

    /** SHA256withRSA 簽章（Base64） */
    @Column(nullable = false, length = 1000)
    private String signature;

    @Column(name = "signed_at", nullable = false)
    private Instant signedAt;

    protected ContractSignature() {
    }

    public ContractSignature(Contract contract, User signer, SignedFields fields, String publicKey, String signature) {
        this.contract = contract;
        this.signer = signer;
        this.signerRole = fields.role();
        this.signerName = fields.signerName();
        this.idLast4 = fields.idLast4();
        this.signMethod = fields.method();
        this.certificateSerial = fields.certificateSerial();
        this.signedAt = fields.signedAt();
        this.publicKey = publicKey;
        this.signature = signature;
    }

    /** 以目前保存的欄位組出受簽章保護的內容，驗章時使用 */
    public SignedFields signedFields() {
        return new SignedFields(contract.getId(), signerRole, signerName, idLast4, certificateSerial, signMethod, signedAt);
    }

    public Long getId() { return id; }
    public User getSigner() { return signer; }
    public Side getSignerRole() { return signerRole; }
    public String getSignerName() { return signerName; }
    public String getIdLast4() { return idLast4; }
    public SignMethod getSignMethod() { return signMethod; }
    public String getCertificateSerial() { return certificateSerial; }
    public String getPublicKey() { return publicKey; }
    public String getSignature() { return signature; }
    public Instant getSignedAt() { return signedAt; }
}
