package tw.freelancefair.review;

/** 立場／對誰不利 */
public enum Side {
    FREELANCER, // 接案者（乙方）
    CLIENT,     // 發案方（甲方）
    BOTH        // 雙方皆不利（只用在發現的 against）
}
