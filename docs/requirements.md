# 需求對照表

來源：專題報告簡報「需求描述」四頁（訪客、接案者、發案方、平台）。
狀態：✅ 正式版完成（雲端後端＋資料庫＋測試，可在網站直接使用）｜🟡 只有展示版（前端假資料）｜⬜ 未做

## 訪客

| # | 需求 | 狀態 | 對應 |
|---|---|---|---|
| V1 | 可瀏覽平台上公開刊登的案件 | ✅ | `GET /api/jobs`、`/jobs` 頁 |
| V2 | 可依類別、預算、關鍵字查詢案件 | ✅ | `GET /api/jobs?category=&keyword=&minBudget=&maxBudget=` |
| V3 | 可查看接案者的公開檔案與作品集 | ✅ | `GET /api/members/{id}`、`/members/:id` 頁 |
| V4 | 可查詢接案者 | ✅ | `GET /api/members?keyword=&skill=`、`/freelancers` 頁 |
| V5 | 可查看平台與 AI 合約風險審查的功能介紹 | 🟡 | 首頁 |
| V6 | 可註冊成為會員（接案者或發案方） | ✅ | `POST /api/auth/register`（改為不選身分，見 `unify-member-role`） |
| V7 | 可利用註冊的帳號密碼登入平台 | ✅ | `POST /api/auth/login` |

## 接案者

| # | 需求 | 狀態 | 對應 |
|---|---|---|---|
| F1 | 可於會員中心修改基本資料與作品集 | ✅ | `PUT /api/me/profile`、`/api/me/portfolio`、`/account` 頁；會員中心分「接案者／發案方」檢視模式，導覽列跟著切換（見 `update-member-center-modes`） |
| F2 | 可瀏覽並應徵發案方刊登的案件 | ✅ | `POST /api/jobs/{id}/applications`、`/jobs/:id` 頁（見 `add-job-application`） |
| F3 | 可於簽約前上傳合約草案，申請 AI 合約風險審查 | ✅（規則式，LLM 未接） | `POST /api/reviews`、`/review` 頁可上傳 .txt／.docx（見 `add-contract-review-api`） |
| F4 | 可查看 AI 風險分級（高／中／安全）與白話文摘要 | ✅（規則式，LLM 未接） | 依立場顯示「你的風險／對方風險」與白話摘要 |
| F5 | 可取得對等修改範本，並回覆修改內容給發案方 | 範本 🟡／回覆 ⬜ | |
| F6 | 可針對各里程碑提交成果並申請驗收 | ✅ | 案件頁里程碑區塊、`POST /api/milestones/{id}/submit`（見 `add-milestones`）；到期提醒 `GET /api/me/reminders` |
| F7 | 驗收通過後收到託管款項撥款，並查看收款紀錄 | ✅ | `GET /api/me/wallet` 收支紀錄、`/wallet` 頁（見 `add-wallet-and-milestone-escrow`） |

## 發案方

| # | 需求 | 狀態 | 對應 |
|---|---|---|---|
| C1 | 可於會員中心修改基本資料 | ✅ | 同 F1（同一個帳號）；發案方模式只顯示發案相關內容與待處理數字 |
| C2 | 可刊登案件：需求、預算、驗收標準、修改次數上限、權利歸屬 | ✅ | `POST /api/jobs`、`/post` 頁；招募中可取消案件 `POST /api/jobs/{id}/cancel`（會員中心、案件頁；見 `add-job-cancellation`） |
| C3 | 可瀏覽接案者資料並邀請或選擇接案者 | ✅ | `/freelancers`、`POST /api/jobs/{id}/invitations`、`…/applications/{id}/accept` |
| C4 | 可上傳合約草案申請 AI 審查，標出對發案方不公平的條款 | ✅（規則式，LLM 未接） | 以發案方立場審查，標出「對你不利」 |
| C5 | 可依里程碑將款項先存入平台託管 | ✅ | `POST /api/milestones/{id}/fund`，案件頁里程碑「存入託管」（虛擬錢包模擬）；未託管的里程碑列入發案方待辦 `GET /api/me/todos` |
| C5-1 | 雙方簽署合約後才能託管（新增需求） | ✅（憑證為模擬） | `POST /api/jobs/{id}/contract`、`POST /api/contracts/{id}/sign`、`…/verify`，案件頁「合約簽署」（見 `add-contract-signing`） |
| C6 | 可於驗收期內驗收，通過放款、未通過要求修改 | ✅ | `…/approve`、`…/reject`；驗收通過撥款；交付後超過驗收期（預設 7 天，可設 3–14 天）未驗收自動驗收撥款；待驗收與驗收期限列入發案方待辦 |
| C7 | 可對接案者評價，並於逾期交付時依約處理 | ⬜ | |

## 平台／管理員

| # | 需求 | 狀態 | 對應 |
|---|---|---|---|
| P1 | 管理員登入後台，管理會員帳號與案件 | ⬜ | （ADMIN 角色已預留） |
| P2 | 建立並維護合約審查規則與修改範本庫 | ⬜ | |
| P3 | 保管託管款項，驗收通過後撥款 | ✅ | 託管狀態記在里程碑，驗收通過才撥款（虛擬錢包模擬） |
| P4 | 撥款時收取手續費（6%） | ✅ | 撥款時手續費＝round(金額 × 6%)，記錄在里程碑 |
| P5 | 受理爭議申訴，留存託管與驗收紀錄 | ⬜ | |
| P6 | 發布、修改、刪除公告 | ⬜ | |

## 建議順序

1. ~~會員註冊／登入~~（V6、V7）
2. ~~刊登與查詢案件~~（C2、V1、V2）
3. ~~會員中心：修改資料、作品集、接案者公開檔案~~（F1、C1、V3、V4）
4. ~~應徵與選擇接案者~~（F2、C3）
5. 合約上傳與審查接上後端（規則式已完成，見 `add-contract-review-api`）；串接 LLM、回覆修改內容、規則庫維護待做（F5、P2）
6. 里程碑交付、驗收與到期提醒（`add-milestones`），款項託管、撥款與手續費（`add-wallet-and-milestone-escrow`，虛擬錢包模擬）已完成
7. 管理員後台、公告、爭議（P1、P5、P6）、評價（C7）
