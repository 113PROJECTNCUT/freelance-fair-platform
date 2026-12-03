# Tasks

## 1. 後端：審查引擎

- [x] 1.1 `ContractReviewEngine`：切分條款、10 條條款規則、3 項缺漏檢查、否定語判斷、計分（驗證：偵測無限修改、否定語不誤判、公平合約）

## 2. 後端：API 與紀錄

- [x] 2.1 `ContractReview` 實體與 Repository；`POST /api/reviews` 與驗證、依立場組成結果與白話摘要（驗證：審查成功、未登入不能審查、合約太短、沒有選立場、同一份合約接案者與發案方的風險不同、對我不利的條款排在前面、有不利條款的摘要）
- [x] 2.2 綁定案件權限（驗證：發案方綁定自己的案件、不能綁定無關的案件）
- [x] 2.3 `GET /api/me/reviews`、`GET /api/reviews/{id}`（驗證：查看我的審查紀錄、不能看別人的審查）

## 3. 前端

- [x] 3.1 `api/client.js` 加審查 API；上傳 `.txt`／`.docx` 擷取文字（驗證：`npm test` 通過）
- [x] 3.2 合約健檢頁：立場選擇、登入時呼叫 API、我的審查紀錄；後端不可用時維持瀏覽器版（驗證：`npm run build` 成功，畫面截圖）

## 4. 文件與驗證

- [x] 4.1 README API 表、`docs/requirements.md` F3、F4、C4 狀態更新
- [ ] 4.2 Server CI 綠燈；雲端以接案者、發案方各審查同一份合約一次（組員確認）

## Workflow follow-up

- 報告完成後執行 `openspec archive add-contract-review-api`
