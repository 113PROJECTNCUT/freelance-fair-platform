# Design

## Context

- 帳號只有 `MEMBER`／`ADMIN`（見 `unify-member-role`）；案件上的身分由「與案件的關係」決定。檢視模式因此只能是前端狀態，不能回頭變成帳號身分。
- `Account.jsx` 目前一次載入 profile、`/api/me/jobs`、`/api/me/applications`、`/api/me/invitations`、`/api/me/reminders`，全部顯示在同一頁。
- `/api/me/reminders` 已回傳 `myRole`，但只含 3 天內到期與逾期的里程碑，缺少發案方最需要的「待驗收」與「未託管」。
- `Milestone` 已有 `submittedAt` 與 `ACCEPTANCE_PERIOD`（7 天），可直接算出驗收期限；`escrowStatus` 可判斷是否已託管。
- `JobResponse.applicationCount` 已存在；案件招募中（`OPEN`）時應徵都尚未處理，因此「收到的應徵」用招募中案件的 `applicationCount` 合計即可，不需改後端。
- CSS 已有 `--green`、`--blue` 等變數，以及 760px、900px 的斷點。

## Goals / Non-Goals

**Goals:**
- 檢視模式在整個前端共用（導覽列、頁首、鈴鐺、會員中心），切換即時生效。
- 後端只新增一支唯讀 API，不改資料表、不改既有 API。

**Non-Goals:**
- 不把模式存到後端（換瀏覽器會回到預設接案者，可接受）。
- 不依模式擋路由或 API。

## Decisions

### 1. 檢視模式用 React context ＋ localStorage
新增 `ViewModeProvider`（放在 `AuthProvider` 內層），提供 `mode`（`FREELANCER`／`CLIENT`）與 `setMode`；初始值讀 `localStorage` 的 `ff.viewMode`，不合法或不存在時用 `FREELANCER`。`setMode` 同時寫回 localStorage，並把 `mode-freelancer`／`mode-client` class 加在 `<body>`。
- 替代方案：存在後端 profile。需要改資料表與 API，換來的只是跨裝置記憶，不值得。
- 替代方案：用網址參數（`/account?mode=client`）。導覽列也要依模式變，網址參數會在換頁時遺失。

### 2. 強調色用 CSS 變數
`body.mode-freelancer { --accent: var(--green); }`、`body.mode-client { --accent: var(--blue); }`，預設 `--accent: var(--blue)`（未登入維持原樣）。只有會員中心標題、分頁底線、主要按鈕、頁首模式標籤使用 `--accent`，其他頁面的配色不變，避免大範圍視覺回歸。

### 3. 導覽列設定加上 `modes` 欄位
`NAV` 每一項加上 `modes: ['FREELANCER','CLIENT']` 之類的標記；`App.jsx` 在已登入時依 `mode` 過濾，未登入顯示全部。路由表不變，所以隱藏的頁面仍可用網址開啟。

### 4. 新增 `GET /api/me/todos`，不修改 `/api/me/reminders`
回應為清單，每筆：`milestoneId, jobId, jobTitle, title, myRole, kind, date, daysLeft, status, escrowStatus`。
- 實作：新增兩個 repository 查詢——「我是被選定接案者的案件中，狀態 PENDING/REVISION 且到期日 ≤ 今天+3」、「我是發案方的案件中，狀態不是 APPROVED 的里程碑」；在 service 依規格分類成 `DUE_SOON`／`OVERDUE`／`AWAITING_APPROVAL`／`UNFUNDED`，`AWAITING_APPROVAL` 的日期為 `submittedAt + 7 天` 轉台灣日期。最後依 `date` 排序。
- 同一個里程碑對發案方只歸入一個種類，優先順序：`AWAITING_APPROVAL` > `UNFUNDED` > `DUE_SOON`／`OVERDUE`。
- 替代方案：擴充 `/api/me/reminders`。會改變既有「3 天內到期」的語意，`add-milestones` 的規格與測試也要跟著改；新開一支比較乾淨。原本的 `/api/me/reminders` 前端不再使用，但保留。

### 5. 會員中心拆成兩個元件
`Account.jsx` 保留外框（標題、Email、分頁按鈕、資料載入），內容拆成 `account/FreelancerView.jsx` 與 `account/ClientView.jsx`；共用 `SummaryCards`、`StatusFilter`、`TodoList`（取代 `ReminderList` 在會員中心的用法，依 `kind` 顯示文字與動作提示）。資料仍一次載入，切換分頁不重新呼叫 API。
- 發案方模式的顯示名稱表單送出時，帶入目前 profile 的其他欄位，讓 `PUT /api/me/profile` 只改到名稱。

### 6. 摘要卡片與篩選的計數放在純函式
新增 `data/memberCenter.js`：`freelancerSummary(apps, invites, todos)`、`clientSummary(jobs, todos)`、`countByStatus(list, key)`、`todoText(todo)`，以 Vitest 測試；元件只負責呈現。卡片點擊用 `scrollIntoView` 捲到對應區塊的 `id`。

### 7. 鈴鐺
`ReminderBell` 改呼叫 `/api/me/todos`，以 `myRole === mode` 過濾計數；依賴 `pathname`、`userId`、`mode`，切換模式即重新計算（已載入的資料直接重新過濾，不必再打 API）。

### 8. 手機版
在既有 760px 斷點加入：模式分頁 `position: sticky; top: 60px`（頁首本身固定在最上方、高 60px，分頁接在頁首下面），`.grid.two` 已在 900px 改單欄，摘要卡片改為兩欄換行。

## Risks / Trade-offs

- [導覽列隱藏項目讓人找不到功能，例如接案者模式想刊登案件] → 頁首顯示目前模式標籤並連到會員中心；會員中心分頁一鍵切換；隱藏的頁面仍可用網址開。
- [清除瀏覽器資料後模式回到預設] → 可接受，預設接案者與 Non-Goals 一致。
- [發案方待辦數量可能很多（每個未託管里程碑都算）] → 依日期排序，最急的在前；之後再視需要加上限。
- [`/api/me/reminders` 變成沒有前端使用] → 保留不刪，避免動到 `add-milestones` 的規格；之後封存時再評估。

## Migration Plan

- 無資料庫變更；前後端可分開部署。先部署後端（新 API），再部署前端。
- 回滾：前端退回前一版即可；新 API 留著也不影響。
