package tw.freelancefair.job;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** 對應 openspec/changes/add-job-cancellation/specs/job-cancellation/spec.md */
@SpringBootTest
@AutoConfigureMockMvc
class JobCancellationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    record Member(String token, long id) {}

    Member client;
    Member freelancer;
    String tag;
    long jobId;

    @BeforeEach
    void setUp() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6);
        client = signUp("發案方");
        freelancer = signUp("接案者");
        jobId = createJob(client);
    }

    // ── 工具 ──

    private Member signUp(String name) throws Exception {
        String email = "c" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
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

    private ResultActions send(MockHttpServletRequestBuilder req, Member who, Object body) throws Exception {
        return mvc.perform(auth(req, who).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private long createJob(Member owner) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("title", "取消測試案件 " + tag);
        m.put("category", "WEB");
        m.put("description", "製作公司形象網站，包含首頁、關於我們、服務介紹三個頁面，需要聯絡表單。");
        m.put("budgetMin", 20000);
        m.put("budgetMax", 40000);
        m.put("deadline", LocalDate.now().plusDays(30).toString());
        m.put("revisionLimit", 2);
        m.put("ipOwnership", "CLIENT_OWNS");
        m.put("portfolioAllowed", true);
        m.put("acceptanceCriteria", List.of("支援手機與桌機瀏覽"));
        String res = send(post("/api/jobs"), owner, m).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private ResultActions apply(Member who) throws Exception {
        return send(post("/api/jobs/" + jobId + "/applications"), who,
                Map.of("message", "我做過五個形象網站，熟悉 React 與 RWD。", "quotedPrice", 30000, "estimatedDays", 14));
    }

    private long applyOk(Member who) throws Exception {
        String res = apply(who).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private ResultActions cancel(Member who, Object body) throws Exception {
        var req = auth(post("/api/jobs/" + jobId + "/cancel"), who);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req);
    }

    private void openForWork(Member who) throws Exception {
        send(put("/api/me/profile"), who,
                Map.of("displayName", "接案者", "bio", "", "skills", List.of(), "openForWork", true)).andExpect(status().isOk());
    }

    // ── Requirement: 取消招募中的案件 ──

    @Test
    void 取消成功並附原因() throws Exception {
        cancel(client, Map.of("reason", "  需求改變  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("需求改變"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty());
    }

    @Test
    void 不填原因也可以取消() throws Exception {
        cancel(client, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").doesNotExist());
    }

    @Test
    void 不是發案方_403() throws Exception {
        cancel(freelancer, Map.of()).andExpect(status().isForbidden());
        mvc.perform(get("/api/jobs/" + jobId)).andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void 進行中不能取消_409() throws Exception {
        long appId = applyOk(freelancer);
        mvc.perform(auth(post("/api/jobs/" + jobId + "/applications/" + appId + "/accept"), client)).andExpect(status().isOk());
        cancel(client, Map.of()).andExpect(status().isConflict());
    }

    @Test
    void 不能重複取消_409() throws Exception {
        cancel(client, Map.of()).andExpect(status().isOk());
        cancel(client, Map.of()).andExpect(status().isConflict());
    }

    @Test
    void 原因太長_400() throws Exception {
        cancel(client, Map.of("reason", "字".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("reason"));
        mvc.perform(get("/api/jobs/" + jobId)).andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void 不存在的案件_404() throws Exception {
        mvc.perform(auth(post("/api/jobs/999999/cancel"), client)).andExpect(status().isNotFound());
    }

    @Test
    void 未登入_401() throws Exception {
        cancel(null, Map.of()).andExpect(status().isUnauthorized());
    }

    // ── Requirement: 已取消的案件不公開招募 ──

    @Test
    void 搜尋不到_但可用編號查到_發案方仍看得到() throws Exception {
        cancel(client, Map.of("reason", "需求改變")).andExpect(status().isOk());
        mvc.perform(get("/api/jobs").param("keyword", tag))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) jobId))));
        mvc.perform(get("/api/jobs/" + jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("需求改變"));
        mvc.perform(auth(get("/api/me/jobs"), client))
                .andExpect(jsonPath("$[0].id").value(jobId))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"));
    }

    // ── Requirement: 取消後不能應徵或邀請 ──

    @Test
    void 取消後不能應徵_409() throws Exception {
        cancel(client, Map.of()).andExpect(status().isOk());
        apply(freelancer).andExpect(status().isConflict());
    }

    @Test
    void 取消後不能邀請_409() throws Exception {
        openForWork(freelancer);
        cancel(client, Map.of()).andExpect(status().isOk());
        send(post("/api/jobs/" + jobId + "/invitations"), client, Map.of("freelancerId", freelancer.id()))
                .andExpect(status().isConflict());
    }

    @Test
    void 取消後不能選定_409() throws Exception {
        long appId = applyOk(freelancer);
        cancel(client, Map.of()).andExpect(status().isOk());
        mvc.perform(auth(post("/api/jobs/" + jobId + "/applications/" + appId + "/accept"), client))
                .andExpect(status().isConflict());
    }

    // ── Requirement: 應徵與邀請反映取消 ──

    @Test
    void 待審應徵改為案件已取消() throws Exception {
        applyOk(freelancer);
        cancel(client, Map.of()).andExpect(status().isOk());
        mvc.perform(auth(get("/api/me/applications"), freelancer))
                .andExpect(jsonPath("$[0].jobId").value(jobId))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].jobStatus").value("CANCELLED"));
    }

    @Test
    void 受邀者看到已取消() throws Exception {
        openForWork(freelancer);
        send(post("/api/jobs/" + jobId + "/invitations"), client, Map.of("freelancerId", freelancer.id()))
                .andExpect(status().isCreated());
        cancel(client, Map.of()).andExpect(status().isOk());
        mvc.perform(auth(get("/api/me/invitations"), freelancer))
                .andExpect(jsonPath("$[0].jobId").value(jobId))
                .andExpect(jsonPath("$[0].jobStatus").value("CANCELLED"));
    }

    @Test
    void 合約審查紀錄保留() throws Exception {
        String res = send(post("/api/reviews"), client, Map.of(
                "contractText", "甲方得隨時終止本合約，乙方不得請求任何賠償。本合約之智慧財產權歸甲方所有。",
                "perspective", "CLIENT", "jobId", jobId))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long reviewId = json.readTree(res).get("id").asLong();
        cancel(client, Map.of()).andExpect(status().isOk());
        mvc.perform(auth(get("/api/reviews/" + reviewId), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.id").value(jobId));
    }
}
