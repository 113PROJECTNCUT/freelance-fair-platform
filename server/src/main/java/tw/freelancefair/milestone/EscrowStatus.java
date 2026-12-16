package tw.freelancefair.milestone;

public enum EscrowStatus {
    UNFUNDED, // 未託管
    HELD,     // 已託管（款項凍結在平台）
    RELEASED, // 已撥款給接案者
    REFUNDED  // 已退回發案方
}
