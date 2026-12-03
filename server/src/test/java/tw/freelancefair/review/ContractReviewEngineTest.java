package tw.freelancefair.review;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Requirement: 審查規則（與 web/src/engine/engine.test.js 用同一批範例） */
class ContractReviewEngineTest {

    final ContractReviewEngine engine = new ContractReviewEngine();

    static final String FAIR = """
            第一條 委託內容：乙方為甲方開發品牌形象網站一式，交付項目以雙方確認之驗收清單為準。
            第二條 期限：乙方應於簽約後 45 日內交付。
            第三條 修改：免費修改以 2 次為限，超過部分依次另計費用。
            第四條 驗收：甲方應於交付後 7 日內依驗收清單驗收，逾期未提出書面異議視為驗收通過。
            第五條 付款：款項分三期託管於平台，各期驗收通過後 3 日內撥款。
            第六條 遲延：乙方逾期交付，每日扣總價 0.5% 違約金，上限 10%。
            第七條 智慧財產權：尾款付清後，成果之著作財產權移轉予甲方，乙方保留作品集展示權利。
            第八條 保固：驗收通過後 30 日內，乙方負責免費修補瑕疵。""";

    static final String SAMPLE = """
            第一條 委託內容：乙方為甲方開發品牌形象網站一式，含首頁及五個內頁，網站版面依乙方專業判斷決定設計方式。
            第二條 修改：乙方應配合甲方需求無限次修改，直到甲方滿意為止，不另收費。
            第三條 智慧財產權：本案成果之智慧財產權全部歸屬甲方，如有侵權爭議，乙方應負擔一切賠償責任。
            第四條 付款：總價新台幣 6 萬元，甲方於簽約時支付訂金 50%，該訂金概不退還；尾款支付時間由甲方視營運情況另行約定。
            第五條 瑕疵：網站上線後如有任何問題，乙方不負任何責任。
            第六條 保密：雙方對本合約內容負保密義務，期間為合約終止後一年。""";

    @Test
    void 偵測無限修改() {
        var r = engine.review("第一條 乙方應配合甲方需求無限次修改。\n第二條 乙方應於 30 日內交付並經驗收。");
        var f = r.findings().stream().filter(x -> x.ruleId().equals("unlimited-revision")).findFirst().orElseThrow();
        assertThat(f.against()).isEqualTo(Side.FREELANCER);
        assertThat(f.severity()).isEqualTo("high");
        assertThat(f.plain()).contains("無限次修改");
        assertThat(f.fix()).isNotBlank();
        assertThat(f.clauseIndex()).isEqualTo(1);
    }

    @Test
    void 否定語不誤判() {
        var r = engine.review("第一條 甲方不得要求無限次修改，乙方應於 30 日內交付並經驗收。");
        assertThat(r.findings()).noneMatch(f -> f.ruleId().equals("unlimited-revision"));
    }

    @Test
    void 公平合約() {
        var r = engine.review(FAIR);
        assertThat(r.findings()).isEmpty();
        assertThat(ContractReviewEngine.level(r.freelancerScore())).isEqualTo("safe");
        assertThat(ContractReviewEngine.level(r.clientScore())).isEqualTo("safe");
    }

    @Test
    void 範例合約與前端引擎結果一致() {
        var r = engine.review(SAMPLE);
        assertThat(r.clauseCount()).isEqualTo(6);
        assertThat(r.findings()).extracting(ContractReviewEngine.Finding::ruleId).containsExactly(
                "unilateral-spec", "unlimited-revision", "vague-acceptance", "ip-buyout-indemnity", "payment-risk",
                "no-refund-exit", "no-warranty", "missing-deadline", "missing-acceptance", "missing-delay-liability");
        assertThat(r.freelancerScore()).isEqualTo(86);
        assertThat(r.clientScore()).isEqualTo(83);
    }

    // ── openspec: update-review-scoring ──

    @Test
    void 分數不封頂但不超過100() {
        var r = engine.review(SAMPLE);
        assertThat(r.freelancerScore()).isBetween(1, 99);
        assertThat(r.clientScore()).isBetween(1, 99);
    }

    @Test
    void 單一高風險為35分() {
        var r = engine.review("第一條 乙方應配合甲方需求無限次修改。\n第二條 乙方應於 30 日內交付並經驗收，逾期每日扣 0.5% 違約金，上限 10%。");
        assertThat(r.freelancerScore()).isEqualTo(35);
        assertThat(ContractReviewEngine.level(r.freelancerScore())).isEqualTo("medium");
    }

    @Test
    void 問題合約接上公平條款後分數下降() {
        var before = engine.review(SAMPLE);
        var after = engine.review(SAMPLE + "\n" + FAIR);
        assertThat(after.freelancerScore()).isLessThan(before.freelancerScore());
        assertThat(after.clientScore()).isLessThan(before.clientScore());
    }

    @Test
    void 矛盾的條款降一級並標出矛盾條號() {
        var r = engine.review("第一條 乙方應配合甲方需求無限次修改。\n第二條 免費修改以 2 次為限。");
        var f = r.findings().stream().filter(x -> x.ruleId().equals("unlimited-revision")).findFirst().orElseThrow();
        assertThat(f.severity()).isEqualTo("medium");
        assertThat(f.conflictWith()).isEqualTo(2);
        assertThat(f.plain()).contains("第 2 條");
    }

    @Test
    void 沒有矛盾時維持原嚴重度() {
        var r = engine.review("第一條 乙方應配合甲方需求無限次修改。");
        var f = r.findings().stream().filter(x -> x.ruleId().equals("unlimited-revision")).findFirst().orElseThrow();
        assertThat(f.severity()).isEqualTo("high");
        assertThat(f.conflictWith()).isNull();
    }
}
