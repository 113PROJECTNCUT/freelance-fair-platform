# Tasks

## 1. 引擎

- [x] 1.1 前端引擎：機率疊加計分、條款矛盾降級（驗證：`npm test`：單一高風險、範例問題合約、加入公平條款後分數下降、無限修改與修改上限矛盾、沒有矛盾時不降級）
- [x] 1.2 後端引擎同步修改，`FindingDto` 加 `conflictWith`（驗證：與前端 7 組範例結果一致；Server CI 綠燈）

## 2. 前端

- [x] 2.1 合約健檢頁顯示「與第 N 條矛盾」與低風險樣式（驗證：`npm run build` 成功）

## 3. 驗證

- [ ] 3.1 雲端實測：問題合約 → 接上公平條款，分數下降並顯示矛盾標籤（組員確認）

## Workflow follow-up

- 報告完成後與 `add-contract-review-api` 一起執行 `openspec archive`
