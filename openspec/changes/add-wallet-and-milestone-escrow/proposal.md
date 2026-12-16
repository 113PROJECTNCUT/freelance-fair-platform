# Proposal

## Why

里程碑已可交付與驗收（`add-milestones`），但錢的部分仍是 `/milestones` 示範頁的假資料：發案方沒有先付款的保障，接案者驗收通過後也拿不到款項，平台的 6% 手續費沒有實際計算。另外，發案方若一直不驗收也不退回，接案者會被無限期拖住。需求 C5、C6 放款、F7、P3、P4 都卡在這裡。

## What Changes

- 每位會員有一個虛擬錢包（新台幣整數），可模擬儲值（不串接真實金流），並查看餘額與收支紀錄。
- 發案方將某一期里程碑的金額「存入託管」：從錢包扣款並凍結在平台；接案者 MUST 在該期託管後才能交付。
- 驗收通過時撥款：託管金額扣 6% 手續費後撥入接案者錢包，並記錄手續費與實收金額。
- 逾期自動驗收：接案者交付後，發案方有 7 天驗收期；期限內未驗收也未退回，系統自動驗收通過並撥款。
- 刪除已託管但尚未交付的里程碑時，款項退回發案方錢包。
- 前端：錢包頁（餘額、模擬儲值、收支紀錄）、頁首顯示餘額；案件里程碑區塊顯示託管狀態、「存入託管」按鈕、驗收期限與撥款明細。
- 不包含：真實金流、提領到銀行帳戶、爭議仲裁（P5）、管理員查看手續費報表（P1）。

## Capabilities

### New Capabilities
- `escrow`: 虛擬錢包、里程碑託管、驗收撥款與手續費、逾期自動驗收。

### Modified Capabilities
（`milestones` 尚未封存；「交付前須完成託管」與「驗收時撥款」以本 change 的新增需求表示。）

## Impact

- `server/`：新增 `wallet` 套件（`Wallet`、`WalletTransaction`、API）；`Milestone` 加託管狀態、手續費、實收金額、自動驗收欄位；`MilestoneService` 交付、驗收、刪除流程接上託管。
- API：`GET /api/me/wallet`、`POST /api/me/wallet/topup`、`POST /api/milestones/{id}/fund`；里程碑回應多託管欄位。
- 資料庫：新增 `wallets`、`wallet_transactions`；`milestones` 新增欄位（既有資料視為未託管）。
- `web/`：新增錢包頁、頁首餘額；`MilestoneSection`。
