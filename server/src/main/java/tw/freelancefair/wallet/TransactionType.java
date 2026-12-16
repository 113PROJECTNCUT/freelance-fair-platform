package tw.freelancefair.wallet;

public enum TransactionType {
    TOPUP,         // 模擬儲值（+）
    ESCROW_HOLD,   // 存入里程碑託管（−）
    ESCROW_REFUND, // 刪除已託管里程碑退款（+）
    PAYOUT         // 驗收通過撥款給接案者，已扣手續費（+）
}
