package tw.freelancefair.contract;

public enum ContractStatus {
    PENDING_SIGNATURE, // 待簽署
    SIGNED,            // 雙方都已簽署，合約生效
    EXPIRED            // 超過簽署期限仍未簽完；由時間推算，不寫入資料庫（openspec: add-contract-signing-deadline）
}
