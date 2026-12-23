package tw.freelancefair.milestone;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import tw.freelancefair.common.TimeConfig;
import tw.freelancefair.job.JobRepository;

/** 對應 openspec/changes/add-milestones/specs/milestones/spec.md */
@SpringBootTest
@AutoConfigureMockMvc
class MilestoneControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JobRepository jobs;
    @Autowired MilestoneRepository milestones;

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
        // 交付前須先託管（add-wallet-and-milestone-escrow），先幫發案方儲值
        postJson("/api/me/wallet/topup", client, Map.of("amount", 100000)).andExpect(status().isOk());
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
        String email = "m" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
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
        m.put("title", "里程碑測試案件");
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

    private ResultActions create(Member who, long job, String title, LocalDate due) throws Exception {
        return postJson("/api/jobs/" + job + "/milestones", who, Map.of("title", title, "amount", 10000, "dueDate", due.toString()));
    }

    /** 新增並存入託管，接案者才能交付 */
    private long createOk(String title, LocalDate due) throws Exception {
        String res = create(client, jobId, title, due).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(res).get("id").asLong();
        mvc.perform(auth(post("/api/milestones/" + id + "/fund"), client)).andExpect(status().isOk());
        return id;
    }

    private ResultActions submit(Member who, long id) throws Exception {
        return postJson("/api/milestones/" + id + "/submit", who, Map.of("note", "已上傳設計稿"));
    }

    private ResultActions approve(Member who, long id) throws Exception {
        return mvc.perform(auth(post("/api/milestones/" + id + "/approve"), who));
    }

    /** 到期日早於今天的里程碑無法從 API 建立，直接寫入資料庫 */
    private long insertOverdue(String title, int daysAgo) {
        var job = jobs.findById(jobId).orElseThrow();
        return milestones.save(new Milestone(job, title, 5000, today.minusDays(daysAgo))).getId();
    }

    // ── Requirement: 新增里程碑 ──

    @Test
    void 新增成功() throws Exception {
        create(client, jobId, "設計稿確認", today.plusDays(7))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.daysLeft").value(7))
                .andExpect(jsonPath("$.dueState").doesNotExist());
    }

    @Test
    void 接案者不能新增_403() throws Exception {
        create(freelancer, jobId, "設計稿確認", today.plusDays(7)).andExpect(status().isForbidden());
    }

    @Test
    void 案件還在招募不能新增_409() throws Exception {
        long openJob = createJob(client);
        create(client, openJob, "設計稿確認", today.plusDays(7)).andExpect(status().isConflict());
    }

    @Test
    void 到期日已過_400() throws Exception {
        create(client, jobId, "設計稿確認", today.minusDays(1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("dueDate"));
    }

    // ── Requirement: 查看里程碑 ──

    @Test
    void 接案者查看() throws Exception {
        createOk("設計稿確認", today.plusDays(7));
        mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), freelancer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("FREELANCER"))
                .andExpect(jsonPath("$.freelancer.id").value(freelancer.id()))
                .andExpect(jsonPath("$.client.id").value(client.id()))
                .andExpect(jsonPath("$.totalAmount").value(10000))
                .andExpect(jsonPath("$.milestones.length()").value(1));
    }

    @Test
    void 無關會員不能查看_403() throws Exception {
        Member other = signUp("路人");
        mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), other)).andExpect(status().isForbidden());
    }

    // ── Requirement: 刪除里程碑 ──

    @Test
    void 刪除待交付里程碑() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        mvc.perform(auth(delete("/api/milestones/" + id), client)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), client))
                .andExpect(jsonPath("$.milestones.length()").value(0));
    }

    @Test
    void 已交付不能刪除_409() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        submit(freelancer, id).andExpect(status().isOk());
        mvc.perform(auth(delete("/api/milestones/" + id), client)).andExpect(status().isConflict());
    }

    // ── Requirement: 交付與驗收 ──

    @Test
    void 交付後驗收通過() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        createOk("上線", today.plusDays(20));
        submit(freelancer, id).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.submissionNote").value("已上傳設計稿"));
        approve(client, id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(get("/api/jobs/" + jobId)).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void 退回修改後重新交付() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        submit(freelancer, id).andExpect(status().isOk());
        postJson("/api/milestones/" + id + "/reject", client, Map.of("reason", "配色與品牌色不符"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVISION"))
                .andExpect(jsonPath("$.revisionReason").value("配色與品牌色不符"));
        submit(freelancer, id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void 退回需附原因_400() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        submit(freelancer, id).andExpect(status().isOk());
        postJson("/api/milestones/" + id + "/reject", client, Map.of("reason", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("reason"));
    }

    @Test
    void 發案方不能代替交付_403() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        submit(client, id).andExpect(status().isForbidden());
    }

    @Test
    void 未交付不能驗收_409() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        approve(client, id).andExpect(status().isConflict());
    }

    @Test
    void 接案者不能驗收_403() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(7));
        submit(freelancer, id).andExpect(status().isOk());
        approve(freelancer, id).andExpect(status().isForbidden());
    }

    @Test
    void 全部驗收後結案() throws Exception {
        long id = createOk("一次交付", today.plusDays(7));
        submit(freelancer, id).andExpect(status().isOk());
        approve(client, id).andExpect(status().isOk());
        mvc.perform(get("/api/jobs/" + jobId)).andExpect(jsonPath("$.status").value("CLOSED"));
        create(client, jobId, "追加", today.plusDays(7)).andExpect(status().isConflict());
    }

    // ── Requirement: 里程碑到期提醒 ──

    @Test
    void 三天內到期() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(2));
        mvc.perform(auth(get("/api/me/reminders"), freelancer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].milestoneId").value(id))
                .andExpect(jsonPath("$[0].jobTitle").value("里程碑測試案件"))
                .andExpect(jsonPath("$[0].kind").value("DUE_SOON"))
                .andExpect(jsonPath("$[0].daysLeft").value(2))
                .andExpect(jsonPath("$[0].myRole").value("FREELANCER"));
    }

    @Test
    void 已逾期() throws Exception {
        createOk("設計稿確認", today.plusDays(2));
        long overdue = insertOverdue("前期訪談", 1);
        mvc.perform(auth(get("/api/me/reminders"), client))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].milestoneId").value(overdue))
                .andExpect(jsonPath("$[0].kind").value("OVERDUE"))
                .andExpect(jsonPath("$[0].daysLeft").value(-1))
                .andExpect(jsonPath("$[0].myRole").value("CLIENT"));
        mvc.perform(auth(get("/api/jobs/" + jobId + "/milestones"), client))
                .andExpect(jsonPath("$.milestones[0].dueState").value("OVERDUE"));
    }

    @Test
    void 還早或已驗收不提醒() throws Exception {
        createOk("上線", today.plusDays(10));
        long done = createOk("設計稿確認", today.plusDays(1));
        submit(freelancer, done).andExpect(status().isOk());
        approve(client, done).andExpect(status().isOk());
        mvc.perform(auth(get("/api/me/reminders"), freelancer)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 無關會員沒有提醒() throws Exception {
        createOk("設計稿確認", today.plusDays(1));
        Member other = signUp("路人");
        mvc.perform(auth(get("/api/me/reminders"), other)).andExpect(jsonPath("$.length()").value(0));
    }

    // ── Requirement: 我的里程碑待辦（openspec: update-member-center-modes） ──

    @Test
    void 待辦_接案者看到快到期的待交付里程碑() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(2));
        mvc.perform(auth(get("/api/me/todos"), freelancer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].milestoneId").value(id))
                .andExpect(jsonPath("$[0].myRole").value("FREELANCER"))
                .andExpect(jsonPath("$[0].kind").value("DUE_SOON"))
                .andExpect(jsonPath("$[0].daysLeft").value(2));
    }

    @Test
    void 待辦_發案方看到待驗收與驗收期限() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(20));
        submit(freelancer, id).andExpect(status().isOk());
        mvc.perform(auth(get("/api/me/todos"), client))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].milestoneId").value(id))
                .andExpect(jsonPath("$[0].myRole").value("CLIENT"))
                .andExpect(jsonPath("$[0].kind").value("AWAITING_APPROVAL"))
                .andExpect(jsonPath("$[0].date").value(today.plusDays(7).toString()))
                .andExpect(jsonPath("$[0].daysLeft").value(7));
        // 已交付，接案者不再有待交付的待辦
        mvc.perform(auth(get("/api/me/todos"), freelancer)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 待辦_發案方看到還沒託管的里程碑() throws Exception {
        String res = create(client, jobId, "上線", today.plusDays(30)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(res).get("id").asLong();
        mvc.perform(auth(get("/api/me/todos"), client))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].milestoneId").value(id))
                .andExpect(jsonPath("$[0].kind").value("UNFUNDED"))
                .andExpect(jsonPath("$[0].escrowStatus").value("UNFUNDED"))
                .andExpect(jsonPath("$[0].daysLeft").value(30));
    }

    @Test
    void 待辦_發案方看到已託管快到期的里程碑_且依日期排序() throws Exception {
        long later = createOk("上線", today.plusDays(3));
        long overdue = insertOverdue("前期訪談", 1);
        mvc.perform(auth(get("/api/me/todos"), client))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].milestoneId").value(overdue))
                .andExpect(jsonPath("$[0].kind").value("UNFUNDED"))
                .andExpect(jsonPath("$[1].milestoneId").value(later))
                .andExpect(jsonPath("$[1].kind").value("DUE_SOON"));
        mvc.perform(auth(get("/api/me/todos"), freelancer))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].kind").value("OVERDUE"))
                .andExpect(jsonPath("$[0].daysLeft").value(-1));
    }

    @Test
    void 待辦_已驗收不出現() throws Exception {
        long id = createOk("設計稿確認", today.plusDays(1));
        submit(freelancer, id).andExpect(status().isOk());
        approve(client, id).andExpect(status().isOk());
        mvc.perform(auth(get("/api/me/todos"), client)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(auth(get("/api/me/todos"), freelancer)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 待辦_無關會員看不到() throws Exception {
        createOk("設計稿確認", today.plusDays(1));
        Member other = signUp("路人");
        mvc.perform(auth(get("/api/me/todos"), other)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 待辦_未登入_401() throws Exception {
        mvc.perform(get("/api/me/todos")).andExpect(status().isUnauthorized());
    }
}
