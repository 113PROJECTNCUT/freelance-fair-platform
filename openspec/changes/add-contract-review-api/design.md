# Design

## Context

- 前端 `web/src/engine/contractReview.js` 已有規則式雙向審查：10 條條款規則＋3 項缺漏檢查，分數 high 35／medium 20 分，各方上限 100，≥60 為 high、≥30 為 medium，其餘 safe；`engine.test.js` 已涵蓋範例合約與公平合約。
- 後端目前沒有任何審查相關程式；帳號統一為 `MEMBER`，與案件的關係決定是發案方或接案者。
- Render 後端、Aiven MySQL、`ddl-auto: update`；測試用 H2。

## Decisions

1. **規則搬到後端，前端引擎保留為離線示範**：Java 版 `ContractReviewEngine` 逐條移植正規表示式與否定語判斷，輸出與前端相同的發現（id、label、對誰不利、嚴重度、白話說明、修改建議）。前端引擎只在後端不可用（GitHub Pages 示範）時使用。兩邊規則要同步修改，這是已知的重複，之後接 LLM 時前端引擎會移除。
2. **立場決定「我的風險」**：引擎照樣算出接案者分數與發案方分數；API 依 `perspective` 組成 `myRisk`／`otherRisk`，發現加上 `againstMe`（`against` 等於我的立場或 `BOTH`），排序：對我不利 → 嚴重度 high → 條款順序。這樣同一份合約兩種立場會看到不同的分數、不同的排序與不同的摘要。
3. **只存原文與分數，結果即時重算**：`contract_reviews` 存合約原文、立場、綁定案件、雙方分數、引擎版本與時間；查看單筆時用同一個引擎重算發現。規則是確定性的，不需存一大包 JSON；`engine` 欄位記錄版本，之後換 LLM 時再改為保存結果。
4. **合約長度 20–10000 字**：以 `@Lob` 保存（MySQL 為 longtext、測試 H2 為 clob），不受 varchar 列長度限制。
5. **白話摘要用模板產生**：「以接案者立場，這份合約有 N 項對你不利（其中 M 項高風險），最需要注意：A、B、C。」沒有不利條款時說明未發現明顯不利條款，並提醒仍需自行確認。LLM 摘要留給之後的 change。
6. **綁定案件的權限**：`jobId` 選填；須是自己刊登的案件，或自己應徵過的案件（查 `job_applications`），否則 403。
7. **紀錄隱私**：查看別人的審查回 404 而不是 403，不透露該 id 是否存在。合約原文只回給本人。
8. **檔案上傳在前端處理**：`.txt` 用 `File.text()`，`.docx` 用 `mammoth` 在瀏覽器擷取純文字後送 API；後端只收文字，不必處理檔案上傳與解析。PDF 不支援（擷取中文常出錯，之後再評估）。
9. **路徑**：`POST /api/reviews`、`GET /api/reviews/{id}`、`GET /api/me/reviews`；全部需登入（`SecurityConfig` 的 `anyRequest().authenticated()` 已涵蓋）。

## Risks / Trade-offs

- [規則式不是 AI] → 報告時說明目前為規則引擎＋白話模板，引擎版本欄位與 API 格式已為 LLM 預留；下一步串接 LLM。
- [前後端規則重複] → 測試用同一批範例合約（範例、公平、否定語），確保兩邊結果一致。
- [正規表示式移植差異] → Java 與 JavaScript 的 regex 語法在這批規則內相容（無 lookbehind、無具名群組）；以 MockMvc 測試逐條驗證。
