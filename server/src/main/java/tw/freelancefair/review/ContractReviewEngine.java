package tw.freelancefair.review;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * 雙向合約審查引擎（規則式）。逐條移植自 web/src/engine/contractReview.js，兩邊規則需同步修改。
 * openspec: add-contract-review-api
 */
@Component
public class ContractReviewEngine {

    public static final String ENGINE = "rule-based-v2";
    public static final String DISCLAIMER = "本結果由系統自動產生，僅供參考，不構成法律意見；重要合約請諮詢專業律師。";

    /** 一個發現；clauseIndex 為 null 表示整份合約的缺漏；conflictWith 為與本條矛盾的條號 */
    public record Finding(String ruleId, String label, Side against, String severity, String plain, String fix,
                          Integer clauseIndex, String clauseText, Integer conflictWith) {}

    public record Result(int clauseCount, List<Finding> findings, int freelancerScore, int clientScore) {}

    record Clause(int index, String text) {}

    private record Hit(String severity, String plain, String fix) {}

    private record Rule(String id, String label, Side against, Function<String, Hit> check) {}

    private record Missing(String id, String label, Side against, String severity, Pattern present, String plain, String fix) {}

    // ── 條款切分 ──

    private static final Pattern CLAUSE_MARKER = Pattern.compile(
            "^\\s*(第\\s*[一二三四五六七八九十百零〇\\d]+\\s*條|[一二三四五六七八九十]+\\s*、|\\d+\\s*[.、．]|[（(][一二三四五六七八九十\\d]+[)）])");

    static List<Clause> splitClauses(String text) {
        List<String> lines = new ArrayList<>();
        for (String l : String.valueOf(text).replaceAll("\\r\\n?", "\n").split("\n")) {
            String s = l.strip();
            if (!s.isEmpty()) lines.add(s);
        }
        boolean hasMarkers = lines.stream().anyMatch(l -> CLAUSE_MARKER.matcher(l).find());
        List<String> chunks = new ArrayList<>();
        if (hasMarkers) {
            for (String line : lines) {
                if (CLAUSE_MARKER.matcher(line).find() || chunks.isEmpty()) chunks.add(line);
                else chunks.set(chunks.size() - 1, chunks.get(chunks.size() - 1) + line);
            }
        } else {
            chunks.addAll(lines);
        }
        List<Clause> out = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) out.add(new Clause(i + 1, chunks.get(i)));
        return out;
    }

    // ── 比對工具 ──

    private static final Pattern NEGATION_BEFORE = Pattern.compile("(不得|不可|不應|禁止|無須|毋須|免於)\\s*(要求|請求|約定|主張)?\\s*$");

    /** 找第一個前方沒有否定語的符合處 */
    static String hit(String text, Pattern p) {
        Matcher m = p.matcher(text);
        while (m.find()) {
            String before = text.substring(Math.max(0, m.start() - 6), m.start());
            if (!NEGATION_BEFORE.matcher(before).find()) return m.group();
        }
        return null;
    }

    private static boolean has(String text, String regex) {
        return Pattern.compile(regex).matcher(text).find();
    }

    private static Pattern p(String regex) {
        return Pattern.compile(regex);
    }

    // ── 條款層級規則 ──

    private static final Pattern UNLIMITED = p("(無限次?|不限次數|無次數限制|次數不限)\\s*(之|的)?\\s*(免費)?\\s*修改|修改\\s*(次數)?\\s*(無上限|不設限|不限)");
    private static final Pattern VAGUE = p("(直到|至)?\\s*(甲方|業主|委託人)?\\s*滿意為止|以(甲方|業主)(主觀)?(滿意|認定)為(準|驗收標準)|驗收(標準|方式|期限)?\\s*由(甲方|業主)(另行|自行)?(決定|認定|通知)");
    private static final Pattern INDEMNITY = p("(負擔?|承擔|賠償).{0,8}(一切|全部|所有).{0,6}(責任|損害|損失|賠償)|賠償.{0,4}無上限");
    private static final Pattern PCT = p("(\\d+(?:\\.\\d+)?)\\s*[%％]");
    private static final Pattern PAYMENT = p("(付款|支付|撥款|尾款|報酬|款項).{0,15}(另行約定|另議|視.{0,8}情況|由(甲方|業主)(另行)?決定|不定期)");
    private static final Pattern IP_RETAINED = p("(智慧財產權|著作權|智財權?).{0,20}(歸(屬)?(於)?乙方|由乙方(保留|所有|享有))|乙方保留.{0,10}(著作權|智慧財產權)");
    private static final Pattern UNILATERAL = p("(依|由)乙方(之)?(專業)?(判斷|決定|自行(決定|調整)?).{0,10}(規格|內容|方式|設計|功能)|乙方得(自行|任意)(調整|變更).{0,8}(規格|內容|功能)");
    private static final Pattern NO_WARRANTY = p("乙方(不負|不承擔|免除|免負).{0,8}(任何|一切)?.{0,4}(責任|保固|瑕疵|擔保)");
    private static final Pattern SUBCONTRACT = p("乙方得(將本案|將本合約)?.{0,6}(轉包|轉委託|委託第三人|外包)");
    private static final Pattern NO_REFUND = p("乙方得(隨時|任意).{0,4}(終止|解除)|(訂金|預付款|首期款).{0,12}(不予退還|概不退還|不退)");

    private static final List<Rule> RULES = List.of(
            // ===== 對接案者不利 =====
            new Rule("unlimited-revision", "無限修改", Side.FREELANCER, t -> {
                String m = hit(t, UNLIMITED);
                return m == null ? null : new Hit("high", "要求「" + m + "」，沒有修改上限，可能一直做白工。",
                        "明訂免費修改次數（例如 2 次），超過依次數或工時另計費用。");
            }),
            new Rule("vague-acceptance", "驗收標準模糊", Side.FREELANCER, t -> {
                String m = hit(t, VAGUE);
                return m == null ? null : new Hit("medium", "驗收條件為「" + m.strip() + "」，沒有客觀標準，發案方可以一直不驗收。",
                        "附上驗收清單，並約定「交付後 7 日內未提出書面異議視為驗收通過」。");
            }),
            new Rule("ip-buyout-indemnity", "智財買斷＋無上限賠償", Side.FREELANCER, t -> {
                if (!has(t, "(智慧財產權|著作權|智財權?).{0,20}(歸(屬)?(於)?(甲方|業主)|移轉(予|給)?(甲方|業主)|讓與|買斷)")) return null;
                String m = hit(t, INDEMNITY);
                return m == null ? null : new Hit("high", "成果權利全歸發案方，接案者還要負擔一切賠償，責任無上限。",
                        "款項付清後才移轉權利；賠償以本案總金額為上限，且限可歸責於接案者的事由。");
            }),
            new Rule("excessive-penalty", "逾期違約金過高", Side.FREELANCER, t -> {
                if (!has(t, "(違約金|罰|扣)")) return null;
                boolean daily = has(t, "(每|按)\\s*(逾期)?\\s*(一)?\\s*(日|天)");
                boolean capped = has(t, "(上限|最高|至多|為限|不超過)");
                Matcher pct = PCT.matcher(t);
                if (daily && !capped) return new Hit("high", "逾期按日計罰且沒有上限，延誤幾天就可能把報酬扣光。",
                        "違約金總額以總價 10% 為上限，並排除因發案方延遲提供資料造成的逾期。");
                if (pct.find() && Double.parseDouble(pct.group(1)) >= 20) return new Hit("high",
                        "違約金高達 " + pct.group(1) + "%，明顯偏高。", "將違約金調整為總價 10% 以內，並以實際損失為限。");
                return null;
            }),
            new Rule("payment-risk", "付款條件不明", Side.FREELANCER, t -> {
                String m = hit(t, PAYMENT);
                if (m != null) return new Hit("high", "付款時間「" + m + "」，沒有期限，尾款可能被無限期拖欠。",
                        "明訂付款期限（例如驗收後 7 日內），並改用平台里程碑託管。");
                if (has(t, "(全部|全額|所有)\\s*(款項|報酬|費用|價金).{0,20}驗收")) return new Hit("medium",
                        "全部款項在最後驗收才一次付清，前期沒有任何訂金或階段款。", "改為訂金 30%、期中 40%、驗收 30% 的里程碑分期。");
                return null;
            }),
            // ===== 對發案方不利 =====
            new Rule("ip-retained", "成果權利歸接案者", Side.CLIENT, t -> {
                String m = hit(t, IP_RETAINED);
                return m == null ? null : new Hit("medium", "成果的權利留在接案者手上，發案方之後可能不能自由修改或商用。",
                        "約定尾款付清後移轉權利，或明確寫出授權範圍（用途、期間、地區）。");
            }),
            new Rule("unilateral-spec", "交付內容由接案者決定", Side.CLIENT, t -> {
                String m = hit(t, UNILATERAL);
                return m == null ? null : new Hit("medium", "交付內容可由接案者自行決定，發案方事後很難主張「做的跟講的不一樣」。",
                        "以驗收清單列明交付項目，規格變更需經雙方書面同意。");
            }),
            new Rule("no-warranty", "接案者不負瑕疵責任", Side.CLIENT, t -> {
                String m = hit(t, NO_WARRANTY);
                return m == null ? null : new Hit("high", "接案者對成果瑕疵完全不負責，交付後出問題只能自己處理。",
                        "約定保固期（例如驗收後 30 日）內免費修補瑕疵。");
            }),
            new Rule("subcontract", "可任意轉包", Side.CLIENT, t -> {
                if (has(t, "甲方(書面)?同意")) return null;
                String m = hit(t, SUBCONTRACT);
                return m == null ? null : new Hit("medium", "接案者可以把案子轉給別人做，品質和保密都難掌握。",
                        "轉包須經發案方書面同意，且接案者仍對成果負全部責任。");
            }),
            new Rule("no-refund-exit", "可隨時解約不退款", Side.CLIENT, t -> {
                String m = hit(t, NO_REFUND);
                return m == null ? null : new Hit("high", "接案者可以單方面解約，或已付款項一律不退，發案方可能錢付了卻拿不到成果。",
                        "約定解約時依已完成的里程碑比例結算，未完成部分退款。");
            })
    );

    // ── 整份合約缺漏 ──

    private static final List<Missing> MISSING = List.of(
            new Missing("missing-deadline", "未約定交付期限", Side.BOTH, "medium",
                    p("(\\d+\\s*(日|天|週|周|個月)內|交付期限|完成日|截止日|於.{0,8}(前|以前)交付)"),
                    "整份合約沒有交付期限，雙方對「何時要完成」沒有共同依據。", "加入各里程碑的交付日期。"),
            new Missing("missing-acceptance", "未約定驗收方式", Side.BOTH, "medium", p("驗收"),
                    "整份合約沒有提到驗收，交付後是否合格容易各說各話。", "附上雙方確認的驗收清單，並約定驗收期限。"),
            new Missing("missing-delay-liability", "未約定遲延責任", Side.CLIENT, "medium",
                    p("(逾期|遲延|延遲|延誤).{0,15}(違約金|扣|賠償|責任|解約|終止)"),
                    "接案者延遲交付時沒有任何責任，發案方只能一直等。", "約定合理的逾期違約金（例如每日 0.5%，上限 10%）或逾期可解約。")
    );

    // ── 條款互相矛盾（openspec: update-review-scoring） ──
    // 壞條款在另一條款有衝突的好約定時：嚴重度降一級，並標出矛盾的條號

    private record Conflict(String bad, Pattern good, String what, String fix) {}

    private static final List<Conflict> CONFLICTS = List.of(
            new Conflict("unlimited-revision", p("修改.{0,6}以\\s*\\d+\\s*次為限|免費修改\\s*\\d+\\s*次|修改次數.{0,6}\\d+\\s*次"),
                    "限制修改次數", "刪除無限修改的條款，只保留有次數上限的約定。"),
            new Conflict("vague-acceptance", p("驗收清單|\\d+\\s*日內.{0,12}驗收|驗收.{0,12}\\d+\\s*日內"),
                    "客觀的驗收清單或期限", "刪除「滿意為止」的條款，以驗收清單與驗收期限為準。"),
            new Conflict("payment-risk", p("(驗收|交付).{0,12}\\d+\\s*日內.{0,4}(撥款|付款|支付)"),
                    "明確的付款期限", "刪除付款時間不明的條款，只保留明確的付款期限。"),
            new Conflict("no-warranty", p("保固|乙方.{0,6}(負責|應).{0,6}(免費)?修補"),
                    "保固或修補瑕疵", "刪除不負責任的條款，以保固期與修補範圍為準。"),
            new Conflict("ip-retained", p("(智慧財產權|著作財產權|著作權).{0,20}(歸(屬)?(於)?甲方|移轉(予|給)?甲方)"),
                    "權利歸發案方", "只保留一種權利歸屬，並寫清楚移轉時點與授權範圍。")
    );

    static String downgrade(String severity) {
        return "high".equals(severity) ? "medium" : "low";
    }

    /** 回傳標註矛盾後的發現；沒有矛盾則原樣回傳 */
    static Finding markConflict(Finding f, List<Clause> clauses) {
        for (Conflict c : CONFLICTS) {
            if (!c.bad().equals(f.ruleId())) continue;
            for (Clause other : clauses) {
                if (other.index() == f.clauseIndex() || hit(other.text(), c.good()) == null) continue;
                return new Finding(f.ruleId(), f.label(), f.against(), downgrade(f.severity()),
                        f.plain() + "但第 " + other.index() + " 條另有" + c.what() + "的約定，兩條互相矛盾，發生爭議時各說各話。",
                        c.fix(), f.clauseIndex(), f.clauseText(), other.index());
            }
        }
        return f;
    }

    // ── 計分 ──
    // 每項風險視為「出問題的機率」疊加：100 ×（1 − Π(1 − w)）；不會超過 100，每少一項都會下降

    static double weight(String severity) {
        return switch (severity) {
            case "high" -> 0.35;
            case "medium" -> 0.2;
            default -> 0.1;
        };
    }

    public static String level(int score) {
        if (score >= 60) return "high";
        if (score >= 30) return "medium";
        return "safe";
    }

    public static boolean isAgainst(Finding f, Side side) {
        return f.against() == side || f.against() == Side.BOTH;
    }

    static int sideScore(List<Finding> all, Side side) {
        double safe = 1;
        for (Finding f : all) {
            if (isAgainst(f, side)) safe *= 1 - weight(f.severity());
        }
        return (int) Math.round(100 * (1 - safe));
    }

    public Result review(String text) {
        List<Clause> clauses = splitClauses(text);
        List<Finding> all = new ArrayList<>();
        for (Clause c : clauses) {
            for (Rule r : RULES) {
                Hit h = r.check().apply(c.text());
                if (h != null) {
                    all.add(markConflict(new Finding(r.id(), r.label(), r.against(), h.severity(), h.plain(), h.fix(),
                            c.index(), c.text(), null), clauses));
                }
            }
        }
        for (Missing m : MISSING) {
            if (!m.present().matcher(text).find()) {
                all.add(new Finding(m.id(), m.label(), m.against(), m.severity(), m.plain(), m.fix(), null, null, null));
            }
        }
        return new Result(clauses.size(), List.copyOf(all), sideScore(all, Side.FREELANCER), sideScore(all, Side.CLIENT));
    }
}
