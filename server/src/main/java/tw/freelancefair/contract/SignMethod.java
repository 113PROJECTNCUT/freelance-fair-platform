package tw.freelancefair.contract;

/** 模擬自然人憑證的簽署方式；只影響畫面與紀錄，簽章效力相同 */
public enum SignMethod {
    CARD,  // 實體卡＋PIN 碼
    MOBILE // 手機掃碼（模擬行動自然人憑證）
}
