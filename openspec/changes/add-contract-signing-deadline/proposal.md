# Proposal

## Why

`add-contract-signing` 的合約沒有簽署期限：對方一直不簽，案件就停在待簽署，款項不能託管，發案方也不能重新送簽。本變更加上期限，逾期後合約失效，發案方可以重新送簽。

## What Changes

- 發案方送簽時可以設定簽署期限 1–14 天，不填則為 7 天。
- 超過期限還沒有雙方簽完，合約變成「已逾期」，不能再簽署，已簽的一方也不算數。
- 發案方可以為逾期的案件重新送簽，產生一份新合約，雙方都要重新簽署；舊合約保留在資料庫。
- 案件頁顯示簽署期限與剩餘時間；逾期後提醒發案方重新送簽。
- 本變更上線前已送簽的合約沒有期限，行為不變。

不在範圍：延長已送簽合約的期限、拒簽、Email 通知。

## Capabilities

### New Capabilities
（無）

### Modified Capabilities
- `contract-signing`: 加上簽署期限、逾期失效與重新送簽（`add-contract-signing` 尚未封存，以新增需求表示；其中「已經有合約時回傳 409」改為只限沒有逾期的合約）。

## Impact

- 資料庫：`contracts` 新增欄位 `sign_deadline`（可為 NULL，NULL 表示沒有期限）。
- API：`POST /api/jobs/{id}/contract` 多一個選填欄位 `signDays`；合約回應多 `signDeadline`，狀態多一種 `EXPIRED`；`GET /api/me/contract-todos` 多回傳 `signDeadline`。
- `server/`：`contract` 套件。`web/`：合約區塊、`data/contracts.js`、待辦文字。
