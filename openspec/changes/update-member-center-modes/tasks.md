# Tasks

## 1. 後端：我的里程碑待辦

- [x] 1.1 `MilestoneRepository` 新增「我是接案者的待交付里程碑（3 天內到期或逾期）」與「我是發案方的未驗收里程碑」兩個查詢；新增 `TodoResponse`（驗證：Server CI 編譯通過）
- [x] 1.2 `MilestoneService.todos` 依規格分類 `DUE_SOON`／`OVERDUE`／`AWAITING_APPROVAL`／`UNFUNDED`，發案方同一筆只歸一類，依日期排序；`GET /api/me/todos`（驗證：`MilestoneControllerTest` 新增測試——接案者 2 天後到期、交付後發案方看到驗收期限 7 天、未託管、已驗收不出現、無關會員看不到、未登入 401，全部通過）
- [x] 1.3 README API 表加上 `GET /api/me/todos`（驗證：README 有這一列）

## 2. 前端：檢視模式基礎

- [x] 2.1 `data/memberCenter.js`：模式常數、讀寫 localStorage、`freelancerSummary`、`clientSummary`、`countByStatus`、`todoText`（驗證：`npm test` 新增的 `memberCenter.test.js` 通過，含預設接案者、不合法值回到預設、摘要計數、篩選計數）
- [x] 2.2 `ViewModeProvider`／`useViewMode`，切換時寫回 localStorage 並更新 `<body>` 的 mode class；`main.jsx` 包上 provider；`api/client.js` 加 `milestonesApi.todos`（驗證：`npm run build` 成功）
- [x] 2.3 `index.css`：`--accent` 變數、模式分頁、頁首模式標籤、摘要卡片、篩選按鈕、760px 以下分頁 sticky 與單欄（驗證：`npm run build` 成功，瀏覽器縮到 375px 寬檢查）

## 3. 前端：導覽列與頁首

- [x] 3.1 `NAV` 加上 `modes`，已登入依模式過濾、未登入顯示全部；頁首顯示模式標籤（連到會員中心）（驗證：`npm run build` 成功，本機切換模式後導覽列項目符合規格）
- [x] 3.2 鈴鐺改用 `/api/me/todos`，依目前模式計數，切換模式立即更新（驗證：本機以有兩種待辦的帳號切換，數字改變）

## 4. 前端：會員中心

- [x] 4.1 `Account.jsx` 外框：模式分頁按鈕、共用資訊、一次載入資料；`TodoList` 元件（驗證：`npm run build` 成功）
- [x] 4.2 `account/FreelancerView.jsx`：摘要卡片、基本資料、作品集、我的應徵（含狀態篩選）、收到的邀請、接案者待辦（驗證：`npm run build` 成功，本機操作篩選與卡片捲動）
- [x] 4.3 `account/ClientView.jsx`：摘要卡片、顯示名稱表單（只改名稱）、我刊登的案件（含狀態篩選）、發案方待辦（驗證：`npm run build` 成功，本機在發案方模式改名稱後，接案者模式的自我介紹與技能不變）

## 5. 文件與驗證

- [x] 5.1 `docs/requirements.md` 加註會員中心檢視模式（F1、C1）與發案方待辦（C5、C6）（驗證：文件已更新）
- [ ] 5.2 Server CI 與前端 `npm test`、`npm run build` 綠燈；雲端以兩個帳號走一次「發案方新增未託管里程碑 → 鈴鐺出現 → 託管 → 接案者交付 → 發案方待驗收出現 → 驗收後消失」，並在手機寬度檢查（組員確認）
