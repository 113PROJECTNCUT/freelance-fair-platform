package tw.freelancefair.milestone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tw.freelancefair.common.TimeConfig;

/** 對應 openspec/changes/add-wallet-and-milestone-escrow/specs/escrow/spec.md */
@SpringBootTest
@AutoConfigureMockMvc
class EscrowControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    record Member(String token, long id) {}

    Member client;
    Member freelancer;
    long jobId;
    final LocalDate today = LocalDate.now(TimeConfig.TAIPEI);

    @BeforeEach
    void setUp() throws Exception {
        client = signUp("發案方");
        freelancer = signUp("接案者");
        jobId = createJob(client);
        long appId = apply(freelancer, jobId);
        mvc.perform(auth(post("/api/jobs/" + jobId + "/applications/" + appId + "/accept"), client))
                .andExpect(status().isOk());
        signContract();
    }

    // ── 工具 ──

    /** 雙方簽完合約才能存入託管（openspec: add-contract-signing） */
    private void signContract() throws Exception {
        String res = mvc.perform(auth(post("/api/jobs/" + jobId + "/contract"), client)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String url = "/api/contracts/" + json.readTree(res).get("id").asLong() + "/sign";
        for (Member who : List.of(client, freelancer)) {
            postJson(url, who, Map.of("signerName", "王小明", "idLast4", "1234", "signMethod", "CARD")).andExpect(status().isOk());
        }
    }

    private Member signUp(String name) throws Exception {
        String email = "e" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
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

    private ResultActions postJson(String url, Member who, Object body) throws Exception {
        return mvc.perform(auth(post(url), who).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private long createJob(Member owner) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("title", "託管測試案件");
        m.put("category", "WEB");
        m.put("description", "製作公司形象網站，包含首頁、關於我們、服務介紹三個頁面，需要聯絡表單。");
        m.put("budgetMin", 20000);
        m.put("budgetMax", 40000);
        m.put("deadline", today.plusDays(30).toString());
        m.put("revisionLimit", 2);
        m.put("ipOwnership", "CLIENT_OWNS");
        m.put("portfolioAllowed", true);
        m.put("acceptanceCriteria", List.of("支援手機與桌機瀏覽"));
        String res = postJson("/api/jobs", owner, m).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private long apply(Member who, long job) throws Exception {
        Map<String, Object> body = Map.of("message", "我做過五個形象網站，熟悉 React 與 RWD。", "quotedPrice", 30000, "estimatedDays", 14);
        String res = postJson("/api/jobs/" + job + "/applications", who, body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private void topup(Member who, int amount) throws Exception {
        postJson("/api/me/wallet/topup", who, Map.of("amount", amount)).andExpect(status().isOk());
    }

    private long milestone(int amount) throws Exception {
        String res = postJson("/api/jobs/" + jobId + "/milestones", client,
                Map.of("title", "設計稿確認", "amount", amount, "dueDate", today.plusDays(7).toString()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private ResultActions createWithDays(Integer days) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "整站上線");
        body.put("amount", 10000);
        body.put("dueDate", today.plusDays(7).toString());
        if (days != null) body.put("acceptanceDays", days);
        return postJson("/api/jobs/" + jobId + "/milestones", client, body);
    }

    private long milestoneWithDays(int days) throws Exception {
        String res = createWithDays(days).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private ResultActions fund(Member who, long id) throws Exception {
        return mvc.perform(auth(post("/api/milestones/" + id + "/fund"), who));
    }

    private ResultActions submit(Member who, long id) throws Exception {
        return postJson("/api/milestones/" + id + "/submit", who, Map.of("note", "已上傳設計稿"));
    }

    private JsonNode wallet(Member who) throws Exception {
        String res = mvc.perform(auth(get("/api/me/wallet"), who)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    private JsonNode milestoneOf(long id) throws Exception {
        String res = mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), client))
                .andReturn().getResponse().getContentAsString();
        for (JsonNode m : json.readTree(res).get("milestones")) if (m.get("id").asLong() == id) return m;
        throw new AssertionError("找不到里程碑 " + id);
    }

    /** 把交付時間改到 daysAgo 天前（模擬時間經過） */
    private void submittedDaysAgo(long id, int daysAgo) {
        jdbc.update("update milestones set submitted_at = ? where id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(daysAgo))), id);
    }

    // ── Requirement: 虛擬錢包 ──

    @Test
    void 新會員錢包() throws Exception {
        JsonNode w = wallet(signUp("新會員"));
        assertThat(w.get("balance").asLong()).isZero();
        assertThat(w.get("heldAmount").asLong()).isZero();
        assertThat(w.get("transactions")).isEmpty();
    }

    @Test
    void 模擬儲值() throws Exception {
        topup(client, 50000);
        JsonNode w = wallet(client);
        assertThat(w.get("balance").asLong()).isEqualTo(50000);
        assertThat(w.at("/transactions/0/type").asText()).isEqualTo("TOPUP");
        assertThat(w.at("/transactions/0/amount").asLong()).isEqualTo(50000);
        assertThat(w.at("/transactions/0/balanceAfter").asLong()).isEqualTo(50000);
    }

    @Test
    void 儲值金額不合法_400() throws Exception {
        postJson("/api/me/wallet/topup", client, Map.of("amount", 0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("amount"));
    }

    @Test
    void 未登入不能看錢包_401() throws Exception {
        mvc.perform(get("/api/me/wallet")).andExpect(status().isUnauthorized());
    }

    // ── Requirement: 存入託管 ──

    @Test
    void 存入託管成功() throws Exception {
        topup(client, 50000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isOk()).andExpect(jsonPath("$.escrowStatus").value("HELD"));
        JsonNode w = wallet(client);
        assertThat(w.get("balance").asLong()).isEqualTo(40000);
        assertThat(w.get("heldAmount").asLong()).isEqualTo(10000);
        assertThat(w.at("/transactions/0/type").asText()).isEqualTo("ESCROW_HOLD");
        assertThat(w.at("/transactions/0/amount").asLong()).isEqualTo(-10000);
    }

    @Test
    void 餘額不足_409() throws Exception {
        topup(client, 5000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isConflict());
        assertThat(wallet(client).get("balance").asLong()).isEqualTo(5000);
        assertThat(milestoneOf(id).get("escrowStatus").asText()).isEqualTo("UNFUNDED");
    }

    @Test
    void 接案者不能存入託管_403() throws Exception {
        topup(freelancer, 50000);
        long id = milestone(10000);
        fund(freelancer, id).andExpect(status().isForbidden());
    }

    @Test
    void 不能重複託管_409() throws Exception {
        topup(client, 50000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isOk());
        fund(client, id).andExpect(status().isConflict());
        assertThat(wallet(client).get("balance").asLong()).isEqualTo(40000);
    }

    // ── Requirement: 交付前須完成託管 ──

    @Test
    void 未託管不能交付_409() throws Exception {
        long id = milestone(10000);
        submit(freelancer, id).andExpect(status().isConflict());
    }

    // ── Requirement: 驗收撥款與手續費 ──

    @Test
    void 驗收後撥款() throws Exception {
        topup(client, 50000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isOk());
        submit(freelancer, id).andExpect(status().isOk());
        mvc.perform(auth(post("/api/milestones/" + id + "/approve"), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.escrowStatus").value("RELEASED"))
                .andExpect(jsonPath("$.platformFee").value(600))
                .andExpect(jsonPath("$.payoutAmount").value(9400))
                .andExpect(jsonPath("$.autoApproved").value(false));
        JsonNode fw = wallet(freelancer);
        assertThat(fw.get("balance").asLong()).isEqualTo(9400);
        assertThat(fw.at("/transactions/0/type").asText()).isEqualTo("PAYOUT");
        assertThat(wallet(client).get("heldAmount").asLong()).isZero();
    }

    @Test
    void 手續費四捨五入() {
        assertThat(EscrowService.feeOf(10000)).isEqualTo(600);
        assertThat(EscrowService.feeOf(1234)).isEqualTo(74);  // 74.04
        assertThat(EscrowService.feeOf(25)).isEqualTo(2);     // 1.5 → 2
    }

    // ── Requirement: 逾期自動驗收 ──

    @Test
    void 超過7天自動驗收() throws Exception {
        topup(client, 50000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isOk());
        submit(freelancer, id).andExpect(status().isOk());
        submittedDaysAgo(id, 8);

        assertThat(wallet(freelancer).get("balance").asLong()).isEqualTo(9400);
        JsonNode m = milestoneOf(id);
        assertThat(m.get("status").asText()).isEqualTo("APPROVED");
        assertThat(m.get("autoApproved").asBoolean()).isTrue();
        mvc.perform(get("/api/jobs/" + jobId)).andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void 驗收期內不自動驗收() throws Exception {
        topup(client, 50000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isOk());
        submit(freelancer, id).andExpect(status().isOk());
        submittedDaysAgo(id, 2);

        assertThat(wallet(freelancer).get("balance").asLong()).isZero();
        JsonNode m = milestoneOf(id);
        assertThat(m.get("status").asText()).isEqualTo("SUBMITTED");
        Instant autoAt = Instant.parse(m.get("autoApproveAt").asText());
        assertThat(autoAt).isBetween(Instant.now().plus(Duration.ofDays(5)).minusSeconds(60),
                Instant.now().plus(Duration.ofDays(5)).plusSeconds(60));
    }

    // ── Requirement: 刪除已託管里程碑退款 ──

    @Test
    void 刪除後退款() throws Exception {
        topup(client, 50000);
        long id = milestone(10000);
        fund(client, id).andExpect(status().isOk());
        mvc.perform(auth(delete("/api/milestones/" + id), client)).andExpect(status().isNoContent());
        JsonNode w = wallet(client);
        assertThat(w.get("balance").asLong()).isEqualTo(50000);
        assertThat(w.at("/transactions/0/type").asText()).isEqualTo("ESCROW_REFUND");
        assertThat(w.get("heldAmount").asLong()).isZero();
    }

    // ── openspec: update-escrow-acceptance-period ──
    // Requirement: 驗收期由發案方設定

    @Test
    void 不填驗收期() throws Exception {
        createWithDays(null).andExpect(status().isCreated()).andExpect(jsonPath("$.acceptanceDays").value(7));
    }

    @Test
    void 自訂驗收期() throws Exception {
        createWithDays(5).andExpect(status().isCreated()).andExpect(jsonPath("$.acceptanceDays").value(5));
    }

    @Test
    void 驗收期超出範圍_400() throws Exception {
        createWithDays(2).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("acceptanceDays"));
        createWithDays(15).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("acceptanceDays"));
    }

    // Requirement: 依驗收期自動驗收

    @Test
    void 超過自訂驗收期自動驗收() throws Exception {
        topup(client, 50000);
        long id = milestoneWithDays(5);
        fund(client, id).andExpect(status().isOk());
        submit(freelancer, id).andExpect(status().isOk());
        submittedDaysAgo(id, 6);

        assertThat(wallet(freelancer).get("balance").asLong()).isEqualTo(9400);
        JsonNode m = milestoneOf(id);
        assertThat(m.get("status").asText()).isEqualTo("APPROVED");
        assertThat(m.get("autoApproved").asBoolean()).isTrue();
    }

    @Test
    void 自訂驗收期內不自動驗收() throws Exception {
        topup(client, 50000);
        long id = milestoneWithDays(10);
        fund(client, id).andExpect(status().isOk());
        submit(freelancer, id).andExpect(status().isOk());
        submittedDaysAgo(id, 8); // 超過預設的 7 天，但還在自訂的 10 天內

        assertThat(wallet(freelancer).get("balance").asLong()).isZero();
        JsonNode m = milestoneOf(id);
        assertThat(m.get("status").asText()).isEqualTo("SUBMITTED");
        assertThat(m.get("acceptanceDays").asInt()).isEqualTo(10);
        Instant autoAt = Instant.parse(m.get("autoApproveAt").asText());
        assertThat(autoAt).isBetween(Instant.now().plus(Duration.ofDays(2)).minusSeconds(60),
                Instant.now().plus(Duration.ofDays(2)).plusSeconds(60));
    }
}
