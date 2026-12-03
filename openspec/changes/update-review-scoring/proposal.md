# Proposal

## Why

實測發現：把公平條款接在問題合約後面，分數幾乎不變（接案者仍 100、發案方 100 → 90）。原因是計分方式為「各項加分後封頂 100」，問題合約實際是 165 分，少了幾項仍超過 100，畫面看不出改善。另外，同一份合約同時寫「無限次修改」與「修改以 2 次為限」這種互相矛盾的條款，系統沒有提示。

## What Changes

- 風險分數改為機率疊加：`100 ×（1 − Π(1 − w)）`，高風險 w＝0.35、中 0.2、低 0.1。分數不超過 100，每少一項都會下降；單一高風險仍為 35 分，高／中／安全的門檻（60／30）不變。
- 新增條款矛盾偵測：壞條款（無限修改、驗收標準模糊、付款條件不明、接案者不負瑕疵責任、成果權利歸接案者）在另一條款有衝突的好約定時，嚴重度降一級、標出矛盾的條號，說明與修改建議改為「刪除其中一條」。
- 新增嚴重度 `low`（矛盾降級後才會出現）。
- 前後端引擎同步修改，引擎版本改為 v2；審查結果的發現多一個 `conflictWith` 欄位。
- 前端：發現顯示「與第 N 條矛盾」標籤、低風險樣式。

## Capabilities

### New Capabilities
（無）

### Modified Capabilities
- `contract-review`: 新增風險分數計算方式與條款矛盾的需求（`add-contract-review-api` 尚未封存，這裡以新增需求表示）。

## Impact

- `server/`：`ContractReviewEngine`、`ReviewResponse.FindingDto`、`ReviewService`。
- `web/`：`engine/contractReview.js`、`data/review.js`、`Review` 頁、樣式。
- 舊的審查紀錄：列表中的分數是當時保存的 v1 分數；點開單筆會以 v2 重算。
