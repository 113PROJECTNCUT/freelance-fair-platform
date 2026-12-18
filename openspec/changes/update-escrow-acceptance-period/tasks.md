# Tasks

## 1. 後端

- [x] 1.1 `Milestone` 加 `acceptance_days`、`autoApproveAt()` 改用各自驗收期；`CreateMilestoneRequest` 加 `acceptanceDays`（3–14，預設 7）；回應加 `acceptanceDays`（驗證：不填驗收期、自訂驗收期、驗收期超出範圍）
- [x] 1.2 `AutoApproveService` 先以最短驗收期粗篩，再逐筆判斷（驗證：超過自訂驗收期自動驗收、自訂驗收期內不自動驗收；原本 7 天的測試仍通過）

## 2. 前端

- [x] 2.1 新增里程碑表單加「驗收期（天）」、列表顯示驗收期、錢包頁說明文字（驗證：`npm test` 通過、`npm run build` 成功）

## 3. 驗證

- [ ] 3.1 Server CI 綠燈；雲端新增一個驗收期 3 天的里程碑，交付後畫面顯示的自動驗收時間為交付後 3 天（組員確認）

## Workflow follow-up

- 報告完成後與 `add-wallet-and-milestone-escrow` 一起執行 `openspec archive`
