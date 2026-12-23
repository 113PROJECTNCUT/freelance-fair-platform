package tw.freelancefair.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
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

/** 對應 openspec/changes/ 的 add-contract-signing（contract-signing、escrow）與 add-contract-signing-deadline */
@SpringBootTest
@AutoConfigureMockMvc
class ContractControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    record Member(String token, long id) {}

    Member client;
    Member freelancer;
    long jobId;
    long applicationId;
    final LocalDate today = LocalDate.now(TimeConfig.TAIPEI);

    @BeforeEach
    void setUp() throws Exception {
        client = signUp("晨光咖啡");
        freelancer = signUp("小林設計");
        jobId = createJob(client);
        applicationId = apply(freelancer, jobId);
    }

    // ── 工具 ──

    private Member signUp(String name) throws Exception {
        String email = "c" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        JsonNode reg = body(postJson("/api/auth/register", null, Map.of("email", email, "password", "secret123", "displayName", name)));
        JsonNode login = body(postJson("/api/auth/login", null, Map.of("email", email, "password", "secret123")));
        return new Member(login.get("token").asText(), reg.get("id").asLong());
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, Member m) {
        return m == null ? req : req.header("Authorization", "Bearer " + m.token());
    }

    private ResultActions postJson(String url, Member who, Object body) throws Exception {
        return mvc.perform(auth(post(url), who).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private JsonNode body(ResultActions r) throws Exception {
        return json.readTree(r.andExpect(status().is2xxSuccessful()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8));
    }

    private long createJob(Member owner) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("title", "簽約測試案件");
        m.put("category", "WEB");
        m.put("description", "製作公司形象網站，包含首頁、關於我們、服務介紹三個頁面，需要聯絡表單。");
        m.put("budgetMin", 30000);
        m.put("budgetMax", 50000);
        m.put("deadline", today.plusDays(30).toString());
        m.put("revisionLimit", 2);
        m.put("ipOwnership", "CLIENT_OWNS");
        m.put("portfolioAllowed", true);
        m.put("acceptanceCriteria", List.of("支援手機與桌機瀏覽", "交付原始碼"));
        return body(postJson("/api/jobs", owner, m)).get("id").asLong();
    }

    private long apply(Member who, long job) throws Exception {
        return body(postJson("/api/jobs/" + job + "/applications", who,
                Map.of("message", "我做過五個形象網站，熟悉 React 與 RWD。", "quotedPrice", 40000, "estimatedDays", 14))).get("id").asLong();
    }

    private void accept() throws Exception {
        mvc.perform(auth(post("/api/jobs/" + jobId + "/applications/" + applicationId + "/accept"), client)).andExpect(status().isOk());
    }

    private ResultActions create(Member who) throws Exception {
        return mvc.perform(auth(post("/api/jobs/" + jobId + "/contract"), who));
    }

    private long created() throws Exception {
        accept();
        return body(create(client)).get("id").asLong();
    }

    private ResultActions view(Member who) throws Exception {
        return mvc.perform(auth(get("/api/jobs/" + jobId + "/contract"), who));
    }

    private ResultActions sign(Member who, long id, String method) throws Exception {
        return postJson("/api/contracts/" + id + "/sign", who, Map.of("signerName", "王小明", "idLast4", "1234", "signMethod", method));
    }

    private long signedByBoth() throws Exception {
        long id = created();
        sign(client, id, "CARD").andExpect(status().isOk());
        sign(freelancer, id, "MOBILE").andExpect(status().isOk());
        return id;
    }

    private JsonNode verify(long id) throws Exception {
        return body(mvc.perform(auth(post("/api/contracts/" + id + "/verify"), client)));
    }

    private JsonNode todos(Member who) throws Exception {
        return body(mvc.perform(auth(get("/api/me/contract-todos"), who)));
    }

    private long milestone() throws Exception {
        return body(postJson("/api/jobs/" + jobId + "/milestones", client,
                Map.of("title", "設計稿確認", "amount", 10000, "dueDate", today.plusDays(7).toString()))).get("id").asLong();
    }

    private ResultActions fund(long milestoneId) throws Exception {
        return mvc.perform(auth(post("/api/milestones/" + milestoneId + "/fund"), client));
    }

    private long balance() throws Exception {
        return body(mvc.perform(auth(get("/api/me/wallet"), client))).get("balance").asLong();
    }

    // ── Requirement: 發案方產生合約並送簽、合約內容來自案件資料 ──

    @Test
    void 產生合約_帶入案件條件() throws Exception {
        accept();
        view(client).andExpect(status().isOk()).andExpect(jsonPath("$.required").value(true))
                .andExpect(jsonPath("$.contract").isEmpty());
        JsonNode c = body(create(client).andExpect(status().isCreated()));
        assertThat(c.get("status").asText()).isEqualTo("PENDING_SIGNATURE");
        assertThat(c.get("signatures")).isEmpty();
        assertThat(c.get("content").asText()).contains("晨光咖啡", "小林設計", "40,000 元", "免費修改 2 次", "支援手機與桌機瀏覽", "交付原始碼");
    }

    @Test
    void 接案者不能產生合約_403() throws Exception {
        accept();
        create(freelancer).andExpect(status().isForbidden());
    }

    @Test
    void 尚未選定接案者_409() throws Exception {
        create(client).andExpect(status().isConflict());
    }

    @Test
    void 重複產生_409() throws Exception {
        long id = created();
        create(client).andExpect(status().isConflict());
        view(client).andExpect(jsonPath("$.contract.id").value(id));
    }

    // ── Requirement: 只有合約雙方能查看 ──

    @Test
    void 雙方可以查看() throws Exception {
        long id = created();
        view(client).andExpect(jsonPath("$.myRole").value("CLIENT")).andExpect(jsonPath("$.contract.id").value(id));
        view(freelancer).andExpect(jsonPath("$.myRole").value("FREELANCER")).andExpect(jsonPath("$.contract.id").value(id));
    }

    @Test
    void 無關會員與未登入不能查看簽署驗章() throws Exception {
        long id = created();
        Member other = signUp("路人");
        view(other).andExpect(status().isForbidden());
        sign(other, id, "CARD").andExpect(status().isForbidden());
        mvc.perform(auth(post("/api/contracts/" + id + "/verify"), other)).andExpect(status().isForbidden());
        view(null).andExpect(status().isUnauthorized());
        sign(null, id, "CARD").andExpect(status().isUnauthorized());
        mvc.perform(post("/api/contracts/" + id + "/verify")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/contract-todos")).andExpect(status().isUnauthorized());
    }

    // ── Requirement: 以模擬自然人憑證簽署、選擇簽署方式 ──

    @Test
    void 雙方以不同方式簽完生效() throws Exception {
        long id = created();
        sign(freelancer, id, "MOBILE").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_SIGNATURE"))
                .andExpect(jsonPath("$.signatures.length()").value(1))
                .andExpect(jsonPath("$.signatures[0].role").value("FREELANCER"));
        JsonNode c = body(sign(client, id, "CARD"));
        assertThat(c.get("status").asText()).isEqualTo("SIGNED");
        assertThat(c.get("signedAt").isNull()).isFalse();
        assertThat(c.at("/signatures/0/signMethod").asText()).isEqualTo("MOBILE");
        assertThat(c.at("/signatures/1/signMethod").asText()).isEqualTo("CARD");
        assertThat(c.at("/signatures/1/certificateSerial").asText()).startsWith("SIM-");
        assertThat(c.toString()).doesNotContainIgnoringCase("privateKey");
        assertThat(verify(id).get("valid").asBoolean()).isTrue();
    }

    @Test
    void 雙方同時簽署也會生效() throws Exception {
        long id = created();
        List<CompletableFuture<Integer>> calls = List.of(client, freelancer).stream()
                .map(who -> CompletableFuture.supplyAsync(() -> {
                    try {
                        return sign(who, id, "CARD").andReturn().getResponse().getStatus();
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                })).toList();
        for (CompletableFuture<Integer> call : calls) assertThat(call.get()).isEqualTo(200);
        view(client).andExpect(jsonPath("$.contract.status").value("SIGNED"));
    }

    @Test
    void 重複簽署_409() throws Exception {
        long id = created();
        String serial = body(sign(client, id, "CARD")).at("/signatures/0/certificateSerial").asText();
        sign(client, id, "MOBILE").andExpect(status().isConflict());
        view(client).andExpect(jsonPath("$.contract.signatures.length()").value(1))
                .andExpect(jsonPath("$.contract.signatures[0].certificateSerial").value(serial));
    }

    @Test
    void 簽署欄位錯誤_400() throws Exception {
        long id = created();
        String url = "/api/contracts/" + id + "/sign";
        postJson(url, client, Map.of("signerName", "王小明", "idLast4", "12A4", "signMethod", "CARD"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("idLast4"));
        postJson(url, client, Map.of("signerName", "王小明", "idLast4", "1234"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("signMethod"));
        postJson(url, client, Map.of("signerName", "王小明", "idLast4", "1234", "signMethod", "FAX"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("signMethod"));
        for (String name : List.of(" ", "王".repeat(31), "王\n小明")) {
            postJson(url, client, Map.of("signerName", name, "idLast4", "1234", "signMethod", "CARD"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("signerName"));
        }
    }

    // ── Requirement: 數位簽章與驗章、竄改示範 ──

    @Test
    void 未被竄改_驗章有效() throws Exception {
        JsonNode v = verify(signedByBoth());
        assertThat(v.get("valid").asBoolean()).isTrue();
        assertThat(v.get("contentIntact").asBoolean()).isTrue();
        assertThat(v.get("signatures")).hasSize(2).allMatch(s -> s.get("valid").asBoolean());
    }

    @Test
    void 資料庫內容被竄改_即使連雜湊一起改也無效() throws Exception {
        long id = signedByBoth();
        String forged = "報酬 400,000 元";
        jdbc.update("update contracts set content = ?, content_hash = ? where id = ?", forged, DigitalSignatureService.sha256(forged), id);
        JsonNode v = verify(id);
        assertThat(v.get("valid").asBoolean()).isFalse();
        assertThat(v.get("signatures")).noneMatch(s -> s.get("valid").asBoolean());
    }

    @Test
    void 簽署人姓名被竄改_只有該簽章無效() throws Exception {
        long id = signedByBoth();
        jdbc.update("update contract_signatures set signer_name = '冒名者' where contract_id = ? and signer_role = 'CLIENT'", id);
        JsonNode v = verify(id);
        assertThat(v.get("valid").asBoolean()).isFalse();
        for (JsonNode s : v.get("signatures")) {
            assertThat(s.get("valid").asBoolean()).isEqualTo(s.get("role").asText().equals("FREELANCER"));
        }
    }

    @Test
    void 已生效合約少了簽章_無效() throws Exception {
        long id = signedByBoth();
        jdbc.update("delete from contract_signatures where contract_id = ? and signer_role = 'CLIENT'", id);
        assertThat(verify(id).get("valid").asBoolean()).isFalse();
    }

    @Test
    void 尚無簽章_不是有效() throws Exception {
        JsonNode v = verify(created());
        assertThat(v.get("valid").asBoolean()).isFalse();
        assertThat(v.get("message").asText()).contains("尚未有人簽署");
    }

    @Test
    void 竄改示範_不影響正式合約() throws Exception {
        long id = signedByBoth();
        String original = body(view(client)).at("/contract/content").asText();
        JsonNode demo = body(postJson("/api/contracts/" + id + "/verify", client, Map.of("content", original.replace("40,000", "400,000"))));
        assertThat(demo.get("valid").asBoolean()).isFalse();
        assertThat(demo.get("signatures")).hasSize(2).noneMatch(s -> s.get("valid").asBoolean());
        view(client).andExpect(jsonPath("$.contract.content").value(original));
        assertThat(verify(id).get("valid").asBoolean()).isTrue();
    }

    // ── Requirement: 合約待辦提醒 ──

    @Test
    void 合約待辦依進度變化() throws Exception {
        assertThat(todos(client)).isEmpty();
        accept();
        assertThat(todos(client)).hasSize(1);
        assertThat(todos(client).at("/0/kind").asText()).isEqualTo("TO_SEND");
        assertThat(todos(freelancer)).isEmpty();

        long id = body(create(client)).get("id").asLong();
        for (Member who : List.of(client, freelancer)) {
            assertThat(todos(who)).hasSize(1);
            assertThat(todos(who).at("/0/kind").asText()).isEqualTo("TO_SIGN");
        }
        assertThat(todos(freelancer).at("/0/myRole").asText()).isEqualTo("FREELANCER");

        sign(freelancer, id, "CARD").andExpect(status().isOk());
        assertThat(todos(freelancer)).isEmpty();
        assertThat(todos(client)).hasSize(1);
        sign(client, id, "CARD").andExpect(status().isOk());
        assertThat(todos(client)).isEmpty();
    }

    // ── escrow Requirement: 簽約後才能存入託管 ──

    @Test
    void 簽完合約才能託管_簽約前可先規劃里程碑() throws Exception {
        long id = created();
        postJson("/api/me/wallet/topup", client, Map.of("amount", 50000)).andExpect(status().isOk());
        long m = milestone();
        sign(client, id, "CARD").andExpect(status().isOk());
        fund(m).andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("雙方簽署合約後才能存入託管"));
        assertThat(balance()).isEqualTo(50000);
        mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), client))
                .andExpect(jsonPath("$.contractPending").value(true))
                .andExpect(jsonPath("$.milestones[0].escrowStatus").value("UNFUNDED"));

        sign(freelancer, id, "MOBILE").andExpect(status().isOk());
        fund(m).andExpect(status().isOk());
        assertThat(balance()).isEqualTo(40000);
        mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), client)).andExpect(jsonPath("$.contractPending").value(false));
    }

    @Test
    void 舊案件不受限制() throws Exception {
        accept();
        jdbc.update("update jobs set contract_required = null where id = ?", jobId); // 簽約功能上線前選定的案件
        postJson("/api/me/wallet/topup", client, Map.of("amount", 50000)).andExpect(status().isOk());
        assertThat(todos(client)).isEmpty();
        fund(milestone()).andExpect(status().isOk());
    }

    // ── add-contract-signing-deadline ──

    private ResultActions createWithDays(int days) throws Exception {
        return postJson("/api/jobs/" + jobId + "/contract", client, Map.of("signDays", days));
    }

    private static Duration period(JsonNode contract) {
        return Duration.between(Instant.parse(contract.get("createdAt").asText()), Instant.parse(contract.get("signDeadline").asText()));
    }

    /** 把簽署期限改到 1 分鐘前（模擬時間經過） */
    private void expire(long id) {
        jdbc.update("update contracts set sign_deadline = ? where id = ?", Timestamp.from(Instant.now().minusSeconds(60)), id);
    }

    @Test
    void 不填期限為7天() throws Exception {
        accept();
        assertThat(period(body(create(client)))).isEqualTo(Duration.ofDays(7));
    }

    @Test
    void 自訂期限_上下限都可以() throws Exception {
        accept();
        for (int days : List.of(3, 1, 14)) {
            JsonNode c = body(createWithDays(days));
            assertThat(period(c)).isEqualTo(Duration.ofDays(days));
            expire(c.get("id").asLong()); // 逾期後才能再送簽下一份
        }
    }

    @Test
    void 期限超出範圍_400且沒有產生合約() throws Exception {
        accept();
        for (int days : List.of(0, 15)) {
            createWithDays(days).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("signDays"));
        }
        view(client).andExpect(jsonPath("$.contract").isEmpty());
    }

    @Test
    void 一方簽署後逾期_不能再簽也不能託管() throws Exception {
        long id = created();
        postJson("/api/me/wallet/topup", client, Map.of("amount", 50000)).andExpect(status().isOk());
        long m = milestone();
        sign(freelancer, id, "CARD").andExpect(status().isOk());
        expire(id);
        sign(client, id, "CARD").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("合約已超過簽署期限，需要由發案方重新送簽"));
        view(client).andExpect(jsonPath("$.contract.status").value("EXPIRED"))
                .andExpect(jsonPath("$.contract.signatures.length()").value(1));
        fund(m).andExpect(status().isConflict());
    }

    @Test
    void 期限內簽完_之後過期仍有效() throws Exception {
        long id = signedByBoth();
        expire(id);
        view(client).andExpect(jsonPath("$.contract.status").value("SIGNED"));
        assertThat(verify(id).get("valid").asBoolean()).isTrue();
        assertThat(todos(client)).isEmpty();
        create(client).andExpect(status().isConflict());
        postJson("/api/me/wallet/topup", client, Map.of("amount", 50000)).andExpect(status().isOk());
        fund(milestone()).andExpect(status().isOk());
    }

    @Test
    void 既有合約沒有期限_仍可簽署() throws Exception {
        long id = created();
        jdbc.update("update contracts set sign_deadline = null where id = ?", id);
        view(client).andExpect(jsonPath("$.contract.status").value("PENDING_SIGNATURE"));
        assertThat(todos(client).at("/0/kind").asText()).isEqualTo("TO_SIGN");
        sign(client, id, "CARD").andExpect(status().isOk());
        sign(freelancer, id, "CARD").andExpect(jsonPath("$.status").value("SIGNED"));
    }

    @Test
    void 逾期後重新送簽_雙方要重簽且舊合約保留() throws Exception {
        long old = created();
        sign(freelancer, old, "CARD").andExpect(status().isOk());
        assertThat(todos(client).at("/0/signDeadline").asText()).isNotEmpty();
        create(client).andExpect(status().isConflict()); // 尚未逾期
        expire(old);
        assertThat(todos(client)).hasSize(1);
        assertThat(todos(client).at("/0/kind").asText()).isEqualTo("TO_SEND");
        assertThat(todos(freelancer)).isEmpty();

        JsonNode next = body(createWithDays(3).andExpect(status().isCreated()));
        long id = next.get("id").asLong();
        assertThat(id).isNotEqualTo(old);
        assertThat(next.get("status").asText()).isEqualTo("PENDING_SIGNATURE");
        assertThat(next.get("signatures")).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from contract_signatures where contract_id = ?", Long.class, old)).isEqualTo(1);
        assertThat(todos(freelancer).at("/0/kind").asText()).isEqualTo("TO_SIGN");

        sign(client, id, "CARD").andExpect(status().isOk());
        sign(freelancer, id, "MOBILE").andExpect(status().isOk());
        view(client).andExpect(jsonPath("$.contract.id").value(id)).andExpect(jsonPath("$.contract.status").value("SIGNED"));
        assertThat(todos(client)).isEmpty();
    }

    @Test
    void 接案者逾期待簽時沒有待辦() throws Exception {
        long id = created();
        assertThat(todos(freelancer)).hasSize(1);
        expire(id);
        assertThat(todos(freelancer)).isEmpty();
        assertThat(todos(client)).hasSize(1);
    }
}
