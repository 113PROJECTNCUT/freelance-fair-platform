# Proposal

## Why

`add-wallet-and-milestone-escrow` 把驗收期固定為 7 天：接案者交付後，發案方 7 天內沒驗收也沒退回就自動驗收撥款。但每一期的工作量不同：「設計稿確認」看一眼就能驗收，「整站上線」可能要測好幾天。固定 7 天對小項目太長（接案者要多等），對大項目又可能太短（發案方來不及測完就被自動驗收）。

## What Changes

- 發案方新增里程碑時可以設定該期的驗收期，3–14 天，不填則為 7 天。
- 自動驗收時間改為「交付時間 ＋ 該里程碑的驗收期」。
- 里程碑回應多一個 `acceptanceDays`；既有里程碑沒有設定，一律視為 7 天，行為不變。
- 前端：新增里程碑表單加「驗收期（天）」欄位，里程碑列表顯示每期的驗收期；錢包頁說明文字改為「驗收期內」。

## Capabilities

### New Capabilities
（無）

### Modified Capabilities
- `escrow`: 逾期自動驗收的驗收期由固定 7 天改為依里程碑設定（`add-wallet-and-milestone-escrow` 尚未封存，以新增需求表示）。

## Impact

- 資料庫：`milestones` 新增欄位 `acceptance_days`（可為 NULL，NULL 視為 7）。
- `server/`：`Milestone`、`CreateMilestoneRequest`、`MilestoneResponse`、`AutoApproveService`、`MilestoneRepository`。
- API：`POST /api/jobs/{id}/milestones` 多一個選填欄位 `acceptanceDays`。
- `web/`：`MilestoneSection`、`data/milestones.js`、`Wallet` 頁。
