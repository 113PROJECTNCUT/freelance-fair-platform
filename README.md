# 公平接案平台（Demo）

**具 AI 智慧合約風險審查之自由接案媒合平台**。
指導老師：廖文忠 老師｜組員：方瑞鈞、王宏哲、洪翊盛

> 前端在 GitHub Pages，後端（Spring Boot）在 Render，資料庫為雲端 MySQL。合約審查目前為**規則式引擎**（後端執行），尚未串接大語言模型 API；款項託管與撥款以**虛擬錢包**模擬，沒有串接真實金流。

## 功能

| 頁面 | 角色 | 說明 |
|---|---|---|
| 刊登案件 | 發案方 | 需求描述 → AI 驗收清單，可增修後確認 |
| 挑選接案者 | 發案方 | 信用評分（準時 40％＋一次驗收 30％＋互評 20％＋爭議 10％）與明細 |
| 雙向合約健檢 | 雙方 | 先選立場，再看「你的風險／對方風險」；逐條標示對誰不利、白話說明、修改建議、缺漏與矛盾條款；可上傳 .txt／.docx，登入後保存紀錄 |
| 案件里程碑 | 雙方 | 發案方設定各期金額與到期日，接案者交付，發案方驗收或退回；到期前 3 天與逾期時提醒雙方 |
| 合約簽署 | 雙方 | 選定接案者後依案件條件自動產生合約，雙方以**模擬**自然人憑證（實體卡或手機掃碼）簽署；可驗章與示範竄改，簽完才能存入託管；超過簽署期限（預設 7 天，可設 1–14 天）未簽完即失效，可重新送簽 |
| 錢包與託管 | 雙方 | 虛擬錢包模擬儲值；發案方把每期款項存入託管後接案者才能交付；驗收通過扣 6% 手續費撥款；交付後超過驗收期（預設 7 天，發案方可設 3–14 天）未驗收自動撥款 |

## 11/19 報告後的更新

### 老師要求的三項

| 老師要求 | 報告時 | 現在 |
|---|---|---|
| 網頁放雲端＋做後端 | 前端在 GitHub Pages，後端只能在本機跑 | 後端部署到 Render、資料庫改用雲端 MySQL，網站上的功能都是真的 |
| 接案者與發案方看到不同風險 | 前端示範頁把雙方風險並排，沒有後端、不會保存 | 先選立場，顯示「你的風險／對方風險」，對你不利的條款排前面並標紅；由後端判斷並保存紀錄 |
| 通知里程碑到期日 | 沒有；里程碑頁是假資料，沒有到期日 | 3 天內到期與已逾期的里程碑提醒雙方：頁首 🔔、帳號頁提醒清單、案件頁紅／橘色標示 |

### 各功能前後對比

| 功能 | 報告時 | 現在 |
|---|---|---|
| 註冊／登入 | 註冊要選接案者或發案方；只能在本機跑 | 不選身分，同一帳號可發案也可接案；在雲端 |
| 刊登／找案件 | 有後端，只能在本機跑 | 在雲端 |
| 會員中心、作品集 | 沒有 | 修改個人資料與作品集、公開檔案頁 |
| 找接案者 | 假資料 | 真實資料，可用關鍵字與技能搜尋 |
| 應徵、選定接案者 | 沒有 | 應徵（附報價）、發案方選定、邀請接案者應徵 |
| 合約健檢 | 瀏覽器裡跑規則，只能貼文字 | 選立場審查、上傳 .txt／.docx、保存紀錄、偵測互相矛盾的條款、分數看得出增減 |
| 里程碑 | 假資料示範頁 | 設定各期金額與到期日、交付、驗收或退回、全部驗收後自動結案 |
| 款項託管／錢包 | 假資料示範頁 | 虛擬錢包、存入託管、驗收撥款扣 6% 手續費、交付後超過驗收期（預設 7 天，發案方可設 3–14 天）未驗收自動撥款、收支紀錄 |
| 首頁 | 四張功能卡片 | 可切換立場的示範合約＋交易流程五步驟 |
| 網址 | `s845taiwan.github.io` | `113projectncut.github.io`（repo 搬到組織） |

### 需求完成度（共 27 項，詳見 `docs/requirements.md`）

| | 報告時 | 現在 |
|---|---|---|
| ✅ 正式版（後端＋資料庫） | 5 項（V1、V2、V6、V7、C2），只能在本機跑 | 20 項（V1–V4、V6、V7、F1–F4、F6、F7、C1–C6、P3、P4），都在雲端 |
| 🟡 只有展示版 | 大部分 | V5、F5 範本 |
| ⬜ 尚未開始 | — | C7、P1、P2、P5、P6、F5 回覆 |

### 尚未完成、報告時要說明的

- 合約審查是**規則式判斷**（關鍵字比對＋否定語、矛盾判斷），還沒串接大語言模型 API。
- 款項託管、撥款、6% 手續費用**虛擬錢包**模擬（儲值是模擬的），沒有串接真實金流，也不能提領到銀行。
- 合約簽署的自然人憑證是**模擬**的，沒有連接內政部憑證管理中心，也沒有法律效力；SHA-256 雜湊與 RSA 數位簽章是真的計算。
- 到期通知只有站內提醒，沒有 Email（Render 免費方案會休眠，無法定時寄信）。

## 本機執行

```bash
cd web
npm install
npm run dev      # http://localhost:5173
npm test         # 引擎單元測試
npm run build    # 輸出到 web/dist
```

## 部署到 GitHub Pages

1. 在 GitHub 建立一個 **public** repo（例如 `freelance-fair-platform`）
2. 把這個資料夾 push 上去：
   ```bash
   git remote add origin https://github.com/<你的帳號>/freelance-fair-platform.git
   git push -u origin main
   ```
3. repo 的 **Settings → Pages → Build and deployment → Source** 選 **GitHub Actions**
4. 到 **Actions** 分頁等「Deploy demo to GitHub Pages」跑完（約 1 分鐘）
5. 網址：`https://<你的帳號>.github.io/freelance-fair-platform/`

之後每次 push 到 main 都會自動「測試 → 建置 → 部署」，測試沒過就不會上線。

## 專案結構

```
web/
  src/engine/        規則式引擎（之後改由 Spring Boot + LLM 提供，輸出格式不變）
    contractReview.js  雙向合約審查
    checklist.js       需求轉驗收清單
    creditScore.js     信用評分
    engine.test.js     單元測試（對應 OpenSpec 的 Scenario）
  src/pages/         頁面（含 Login / Register / Account）
  src/api/client.js  呼叫後端的共用函式
  src/auth/          登入狀態（AuthContext）
server/              Spring Boot 後端
  src/main/java/tw/freelancefair/
    auth/            註冊、登入 API
    user/            User 實體與資料表
    security/        JWT、Spring Security 設定
    common/          統一錯誤格式
  src/test/          MockMvc 測試（對應 OpenSpec 的 Scenario）
openspec/changes/add-web-demo/     Demo 的 OpenSpec 規格
openspec/changes/add-member-auth/  會員註冊／登入規格
.github/workflows/deploy.yml       GitHub Pages 自動部署
.github/workflows/server-ci.yml    後端測試
```

## 雲端版

- 網站：<https://113projectncut.github.io/freelance-fair-platform/>
- 後端：<https://freelance-fair-platform.onrender.com>（Render 免費方案，Docker 部署）
- 資料庫：Aiven for MySQL（原本的免費方案已於 2026-12-21 停止，改為付費方案；不用時要刪除服務才會停止計費）

免費主機閒置 15 分鐘會休眠，第一次開啟要等約 1 分鐘，展示前先打開一次網站。
Render 的環境變數：`SPRING_PROFILES_ACTIVE=mysql`、`DB_URL`、`DB_USER`、`DB_PASSWORD`、`JWT_SECRET`（規格與說明見 `openspec/changes/add-cloud-deployment/`）。
GitHub Actions 的 **Cloud smoke test** 每天會實際呼叫雲端後端檢查一次，也可以在 Actions 頁面手動執行。

### 一鍵建立展示資料

1. 第一次使用：GitHub → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**，名稱 `DEMO_PASSWORD`，值為自訂密碼（至少 8 碼，含英文與數字）。
2. **Actions** → **建立展示資料** → **Run workflow**。

會建立發案方 `demo-client@example.com`、接案者 `demo-freelancer@example.com`（密碼都是 `DEMO_PASSWORD`）與三個案件：一個進行中（合約已簽署，四個里程碑分別為已撥款、待驗收、已託管、未託管）、一個有人應徵、一個還沒有人應徵。
重複執行只會補齊缺少的資料；勾選 `fresh` 會另外建立一組全新的案件。腳本是 `scripts/seed_demo.py`，Server CI 每次都會實際跑一遍。

## 會員系統（Spring Boot 後端）

`server/` 是正式版後端，目前完成 **會員註冊／登入**、**刊登與查詢案件**、**會員中心**、**應徵與選擇接案者**、**依立場的合約審查**、**里程碑與到期提醒**（規格：`openspec/changes/` 下各 change）。

| API | 說明 |
|---|---|
| `POST /api/auth/register` | 註冊：`{email, password, displayName}`，不選身分，同一帳號可發案也可接案 |
| `POST /api/auth/login` | 登入：回傳 `{token, user}` |
| `GET /api/auth/me` | 帶 `Authorization: Bearer <token>`，回傳自己的資料 |
| `GET /api/health` | 後端是否啟動 |
| `POST /api/jobs` | 刊登案件（需登入，刊登者即該案發案方） |
| `GET /api/jobs` | 公開案件列表，可帶 `category`、`keyword`、`minBudget`、`maxBudget` |
| `GET /api/jobs/{id}` | 案件詳情 |
| `GET /api/me/jobs` | 我刊登的案件 |
| `POST /api/jobs/{id}/cancel` | 發案方取消招募中的案件：`{reason?}`（最多 200 字）；待審應徵改為「案件已取消」，案件不再出現在搜尋 |
| `GET` / `PUT /api/me/profile` | 我的資料：顯示名稱、自我介紹、技能、開放接案 |
| `POST /api/me/portfolio`、`DELETE /api/me/portfolio/{id}` | 新增／刪除作品 |
| `GET /api/members` | 找接案者（只列開放接案），可帶 `keyword`、`skill` |
| `GET /api/members/{id}` | 會員公開檔案（不含 Email） |
| `POST /api/jobs/{id}/applications` | 應徵：`{message, quotedPrice, estimatedDays}`，不能應徵自己的案件 |
| `GET /api/jobs/{id}/applications` | 發案方查看這個案件的應徵 |
| `POST /api/jobs/{id}/applications/{applicationId}/accept` | 發案方選定接案者，案件改為進行中 |
| `GET /api/me/applications` | 我送出的應徵與結果 |
| `POST /api/jobs/{id}/invitations` | 發案方邀請開放接案的會員應徵：`{freelancerId, message}` |
| `GET /api/me/invitations` | 我收到的邀請 |
| `POST /api/reviews` | 合約審查：`{contractText, perspective: FREELANCER/CLIENT, jobId?}`，結果以自己的立場呈現 |
| `GET /api/reviews/{id}` | 查看自己的一筆審查結果 |
| `GET /api/me/reviews` | 我的審查紀錄 |
| `GET /api/jobs/{id}/milestones` | 案件里程碑（發案方與被選定的接案者） |
| `POST /api/jobs/{id}/milestones` | 發案方新增里程碑：`{title, amount, dueDate, acceptanceDays?}`（驗收期 3–14 天，不填為 7） |
| `DELETE /api/milestones/{id}` | 發案方刪除待交付的里程碑 |
| `POST /api/milestones/{id}/submit` | 接案者交付：`{note}` |
| `POST /api/milestones/{id}/approve` | 發案方驗收通過；全部驗收後案件結案 |
| `POST /api/milestones/{id}/reject` | 發案方退回修改：`{reason}` |
| `GET /api/me/reminders` | 3 天內到期與已逾期的里程碑提醒（台灣時間） |
| `GET /api/me/todos` | 我的里程碑待辦，依角色分類：接案者的快到期／逾期；發案方的待驗收（附驗收期限）、未託管、快到期／逾期 |
| `GET /api/me/wallet` | 我的錢包：餘額、託管中金額、收支紀錄 |
| `POST /api/me/wallet/topup` | 模擬儲值：`{amount}`（1–100,000） |
| `POST /api/milestones/{id}/fund` | 發案方把里程碑金額存入託管；需要簽約的案件要先簽完合約；託管後接案者才能交付 |
| `GET /api/jobs/{id}/contract` | 案件合約、雙方簽署情形、是否需要簽約（發案方與被選定的接案者） |
| `POST /api/jobs/{id}/contract` | 發案方依案件資料產生合約並送簽：`{signDays?}`（簽署期限 1–14 天，不填為 7）；逾期未簽完狀態為 `EXPIRED`，可重新送簽 |
| `POST /api/contracts/{id}/sign` | 以模擬自然人憑證簽署：`{signerName, idLast4, signMethod: CARD/MOBILE}`（不收 PIN 碼與完整身分證字號） |
| `POST /api/contracts/{id}/verify` | 驗章；可帶 `{content}` 示範竄改，不會改到正式合約 |
| `GET /api/me/contract-todos` | 我的合約待辦：待送簽（含逾期需重新送簽）、待簽署（附簽署期限） |

完整需求進度見 [`docs/requirements.md`](docs/requirements.md)（對照專題簡報的需求描述）。

### 第一次安裝（電腦什麼都沒有的話）

1. **Node.js LTS**：<https://nodejs.org> 下載安裝（前端用）
2. **IntelliJ IDEA Community**（免費）：<https://www.jetbrains.com/idea/download/>
   內建 Maven，也能直接幫你下載 JDK，不用另外裝 Java。
3. **Git**：<https://git-scm.com>，然後 `git clone https://github.com/113PROJECTNCUT/freelance-fair-platform.git`

### 在本機啟動後端

1. IntelliJ → Open → 選 `server` 資料夾（裡面有 `pom.xml`）
2. 右上角若提示缺 JDK：File → Project Structure → SDK → Download JDK → 選 **21**（Temurin）
3. 打開 `src/main/java/tw/freelancefair/FairGigApplication.java`，按 `main` 旁的綠色 ▶
4. 看到 `Started FairGigApplication` 就好了，打開 <http://localhost:8080/api/health> 應顯示 `{"status":"ok"}`

預設用 **H2 記憶體資料庫**，不用裝 MySQL；缺點是重開後帳號會清空。
資料庫內容可在 <http://localhost:8080/h2-console> 查看（JDBC URL：`jdbc:h2:mem:fairgig`，帳號 `sa`，密碼留空）。

### 前後端一起跑

後端開著，另開終端機：

```bash
cd web
npm install
npm run dev
```

打開 <http://localhost:5173>，右上角「登入／註冊」。Vite 會把 `/api` 轉給 `localhost:8080`。

> GitHub Pages 上的展示版沒有後端，登入頁會顯示「後端尚未連線」，這是正常的。

### 改用 MySQL（之後部署／報告展示用）

有 Docker 的話：`cd server && docker compose up -d`，然後用 `mysql` profile 啟動
（IntelliJ：Run → Edit Configurations → Active profiles 填 `mysql`）。
沒有 Docker 就裝 MySQL 8，建立資料庫 `fairgig` 與使用者 `fairgig`／`fairgig123`。

### 測試

IntelliJ 對 `src/test` 按右鍵 → Run Tests。每次 push 到 GitHub，**Server CI** 也會自動跑測試，並實際啟動一次後端。

## 下一步

- ~~會員註冊／登入~~（完成）
- ~~刊登與查詢案件~~（完成）
- ~~會員中心：修改資料、作品集、接案者公開檔案~~（完成）
- ~~應徵與選擇接案者~~（完成）
- ~~依立場的合約審查 API~~（完成，規則式）
- ~~里程碑交付、驗收與到期提醒~~（完成）
- 合約審查串接 LLM API（規則引擎保留為第一層與備援）；條號改用合約自己的「第X條」
- ~~款項託管與撥款~~（完成，虛擬錢包模擬，撥款扣 6% 手續費）
- 管理員後台、評價、爭議申訴、公告（P1、P2、P5、P6、C7）
