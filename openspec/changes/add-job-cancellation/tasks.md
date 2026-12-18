# Tasks

## 1. 後端：取消案件

- [ ] 1.1 `JobStatus.CANCELLED`、`ApplicationStatus.CANCELLED`；`Job` 加 `cancelledAt`、`cancelReason` 與 `cancel()`；`JobResponse` 加兩個欄位（驗證：Server CI 編譯通過，既有測試全過）
- [ ] 1.2 `StatusColumnMigration`：MySQL 上 `jobs.status`、`job_applications.status` 為 ENUM 時改 VARCHAR(20)（驗證：H2 測試下不執行、啟動正常；程式碼比照 `RoleColumnMigration` 審閱）
- [ ] 1.3 `POST /api/jobs/{id}/cancel`：鎖定案件、權限與狀態檢查、原因驗證、待審應徵改為 CANCELLED（驗證：`JobControllerTest` 新增——取消成功附原因、不填原因、非發案方 403、進行中 409、重複取消 409、原因 201 字 400、未登入 401、搜尋不到但可用編號查到、我刊登的案件仍列出）
- [ ] 1.4 取消後應徵／邀請／選定都回 409，應徵者與受邀者看到 CANCELLED，合約審查紀錄保留（驗證：`ApplicationControllerTest`、`ReviewControllerTest` 新增對應測試並通過）
- [ ] 1.5 README API 表加上 `POST /api/jobs/{id}/cancel`（驗證：README 有這一列）

## 2. 前端

- [ ] 2.1 狀態標籤、篩選選項加 CANCELLED；`api/client.js` 加 `jobsApi.cancel`；取消原因驗證函式（驗證：`npm test` 新增測試通過——標籤、篩選計數含已取消、原因超過 200 字有錯誤）
- [ ] 2.2 `CancelJobDialog` 元件；會員中心「我刊登的案件」招募中那一列顯示「取消案件」，成功後列表更新（驗證：`npm run build` 成功，本機按「返回」不取消、確認後狀態變已取消）
- [ ] 2.3 `JobDetail`：發案方招募中時顯示「取消案件」；已取消時顯示提示與原因、隱藏應徵表單；里程碑區塊只在進行中與已結案顯示；`ApplySection` 說明文字更新（驗證：`npm run build` 成功，本機以應徵者帳號開啟已取消案件看到提示）
- [ ] 2.4 `docs/requirements.md` C2 加註取消案件（驗證：文件已更新）

## 3. 驗證

- [ ] 3.1 Server CI 與前端 `npm test`、`npm run build` 綠燈；雲端以兩個帳號走一次「刊登 → 應徵 → 發案方取消（填原因）→ 應徵者看到案件已取消 → 找案件搜不到」（組員確認）
