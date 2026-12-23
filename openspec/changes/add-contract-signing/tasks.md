# Tasks

## 1. 後端：合約與簽章

- [ ] 1.1 新增 `Contract`、`ContractSignature` 實體與 Repository、`jobs.contract_required`；選定接案者時設為 true（驗證：應徵測試通過，選定後查詢合約顯示需要簽約）
- [ ] 1.2 合約範本產生器，由案件與應徵產生全文（驗證：單元測試確認雙方、報酬、截止日、修改次數、權利歸屬、作品集、每項驗收標準都在內）
- [ ] 1.3 簽章服務：SHA-256、RSA 簽章與驗章（驗證：單元測試涵蓋未竄改有效，改內容、姓名、時間後無效）
- [ ] 1.4 產生、查看、簽署、驗章 API，含權限、欄位檢查與鎖定（驗證：新增 `ContractControllerTest`，對應 contract-signing 規格的後端情境）

## 2. 後端：託管限制與待辦

- [ ] 2.1 `MilestoneService.fund` 檢查合約、里程碑總覽加 `contractPending`；既有託管與里程碑測試的前置步驟補簽約（驗證：escrow 規格四個情境與既有測試通過）
- [ ] 2.2 `GET /api/me/contract-todos`（驗證：TO_SEND、TO_SIGN、簽完不提醒三個情境的測試通過）

## 3. 前端

- [ ] 3.1 `contractsApi` 與 `data/contracts.js`（PIN 碼、末四碼、姓名檢查與文字），附單元測試（驗證：`npm test` 通過，含簽署請求不含 PIN 碼）
- [ ] 3.2 案件頁合約區塊：產生、全文、雙方簽署狀態、驗章、竄改示範（驗證：瀏覽器實際操作並截圖）
- [ ] 3.3 模擬自然人憑證簽署對話框：讀卡機 → 讀取憑證 → PIN 碼 → 完成（驗證：瀏覽器走完流程，4 位 PIN 碼被擋下）
- [ ] 3.4 里程碑區塊在合約未簽完時說明原因並停用託管；會員中心與鈴鐺加入合約待辦（驗證：單元測試與瀏覽器操作確認數量正確）
- [ ] 3.5 更新 README 與 `docs/requirements.md`（驗證：API 路徑與實作一致，並標明憑證為模擬）

## 4. 整合驗證

- [ ] 4.1 `mvn test`、`npm test`、`npm run build` 全部通過
- [ ] 4.2 本機啟動前後端，用兩個帳號走完：選定 → 產生合約 → 雙方簽署 → 驗章 → 竄改示範 → 託管（驗證：每一步截圖）

## Workflow follow-up

- 開第一個 PR，由組員確認並合併。
- 合併後以新的 change 加上簽署期限（預設 7 天，可設 1–14 天，逾期失效可重新送簽），開第二個 PR。
- 報告完成後執行 `openspec archive`。
