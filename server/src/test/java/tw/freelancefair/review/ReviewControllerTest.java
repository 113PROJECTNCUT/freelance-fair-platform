package tw.freelancefair.review;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.lessThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 對應 openspec/changes/add-contract-review-api/specs/contract-review/spec.md */
@SpringBootTest
@AutoConfigureMockMvc
class ReviewControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    record Member(String token, long id) {}

    static final String RISKY = "第一條 乙方應配合甲方需求無限次修改。\n"
            + "第二條 智慧財產權全部歸屬甲方，乙方應負擔一切賠償責任。\n"
            + "第三條 尾款支付時間由甲方另行約定。";

    Member me;

    @BeforeEach
    void setUp() throws Exception {
        me = signUp("審查者");
    }

    // ── 工具 ──

    private Member signUp(String name) throws Exception {
        String email = "r" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        String reg = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "secret123", "displayName", name))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "secret123"))))
                .andReturn().getResponse().getContentAsString();
        return new Member(json.readTree(res).get("token").asText(), json.readTree(reg).get("id").asLong());
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, Member m) {
        return m == null ? req : req.header("Authorization", "Bearer " + m.token());
    }

    private long createJob(Member owner) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("title", "合約審查綁定測試");
        m.put("category", "WEB");
        m.put("description", "製作公司形象網站，包含首頁、關於我們、服務介紹三個頁面，需要聯絡表單。");
        m.put("budgetMin", 20000);
        m.put("budgetMax", 40000);
        m.put("deadline", LocalDate.now().plusDays(30).toString());
        m.put("revisionLimit", 2);
        m.put("ipOwnership", "CLIENT_OWNS");
        m.put("portfolioAllowed", true);
        m.put("acceptanceCriteria", List.of("支援手機與桌機瀏覽"));
        String res = mvc.perform(auth(post("/api/jobs"), owner).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(m)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private ResultActions review(Member who, String text, String perspective, Long jobId) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("contractText", text);
        body.put("perspective", perspective);
        if (jobId != null) body.put("jobId", jobId);
        return mvc.perform(auth(post("/api/reviews"), who).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private JsonNode reviewOk(Member who, String text, String perspective) throws Exception {
        String res = review(who, text, perspective, null).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    // ── Requirement: 申請合約審查 ──

    @Test
    void 審查成功() throws Exception {
        review(me, RISKY, "FREELANCER", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.perspective").value("FREELANCER"))
                .andExpect(jsonPath("$.myRisk.score").isNumber())
                .andExpect(jsonPath("$.otherRisk.level").isString())
                .andExpect(jsonPath("$.findings").isArray())
                .andExpect(jsonPath("$.summary").isString())
                .andExpect(jsonPath("$.disclaimer").value(containsString("不構成法律意見")));
    }

    @Test
    void 未登入不能審查_401() throws Exception {
        review(null, RISKY, "FREELANCER", null).andExpect(status().isUnauthorized());
    }

    @Test
    void 合約太短_400() throws Exception {
        review(me, "乙方應無限次修改。", "FREELANCER", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("contractText"));
    }

    @Test
    void 沒有選立場_400() throws Exception {
        review(me, RISKY, null, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("perspective"));
    }

    // ── Requirement: 依立場呈現不同風險 ──

    @Test
    void 同一份合約接案者與發案方的風險不同() throws Exception {
        JsonNode asFreelancer = reviewOk(me, RISKY, "FREELANCER");
        JsonNode asClient = reviewOk(me, RISKY, "CLIENT");

        org.assertj.core.api.Assertions.assertThat(asFreelancer.at("/myRisk/level").asText()).isEqualTo("high");
        org.assertj.core.api.Assertions.assertThat(asClient.at("/myRisk/score").asInt())
                .isLessThan(asFreelancer.at("/myRisk/score").asInt());
        org.assertj.core.api.Assertions.assertThat(asFreelancer.at("/otherRisk/score").asInt())
                .isEqualTo(asClient.at("/myRisk/score").asInt());
        org.assertj.core.api.Assertions.assertThat(asClient.at("/otherRisk/score").asInt())
                .isEqualTo(asFreelancer.at("/myRisk/score").asInt());
    }

    @Test
    void 對我不利的條款排在前面() throws Exception {
        String text = "第一條 網站上線後如有任何問題，乙方不負任何責任。\n第二條 乙方應配合甲方需求無限次修改。";
        review(me, text, "CLIENT", null)
                .andExpect(jsonPath("$.findings[0].ruleId").value("no-warranty"))
                .andExpect(jsonPath("$.findings[0].againstMe").value(true))
                .andExpect(jsonPath("$.findings[?(@.ruleId == 'unlimited-revision')].againstMe").value(false));
    }

    // ── Requirement: 白話摘要 ──

    @Test
    void 有不利條款的摘要() throws Exception {
        review(me, RISKY, "FREELANCER", null)
                .andExpect(jsonPath("$.summary").value(containsString("接案者")))
                .andExpect(jsonPath("$.summary").value(containsString("無限修改")));
    }

    // ── Requirement: 綁定案件 ──

    @Test
    void 發案方綁定自己的案件() throws Exception {
        long jobId = createJob(me);
        review(me, RISKY, "CLIENT", jobId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.job.id").value(jobId))
                .andExpect(jsonPath("$.job.title").value("合約審查綁定測試"));
    }

    @Test
    void 不能綁定無關的案件_403() throws Exception {
        Member other = signUp("別人");
        long jobId = createJob(other);
        review(me, RISKY, "FREELANCER", jobId).andExpect(status().isForbidden());
    }

    @Test
    void 綁定不存在的案件_404() throws Exception {
        review(me, RISKY, "FREELANCER", 999_999L).andExpect(status().isNotFound());
    }

    // ── Requirement: 審查紀錄 ──

    @Test
    void 查看我的審查紀錄() throws Exception {
        long first = reviewOk(me, RISKY, "FREELANCER").get("id").asLong();
        long second = reviewOk(me, RISKY, "CLIENT").get("id").asLong();
        mvc.perform(auth(get("/api/me/reviews"), me))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[0].perspective").value("CLIENT"))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[1].myLevel").value("high"));
        mvc.perform(auth(get("/api/reviews/" + first), me))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRisk.score").value(lessThan(101)))
                .andExpect(jsonPath("$.findings[0].againstMe").value(true));
    }

    @Test
    void 不能看別人的審查_404() throws Exception {
        long id = reviewOk(me, RISKY, "FREELANCER").get("id").asLong();
        Member other = signUp("別人");
        mvc.perform(auth(get("/api/reviews/" + id), other)).andExpect(status().isNotFound());
    }
}
