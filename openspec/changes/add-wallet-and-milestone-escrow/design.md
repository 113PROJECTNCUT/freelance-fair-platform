# Design

## Context

- `add-milestones` 已有里程碑狀態機（PENDING → SUBMITTED → APPROVED／REVISION），全部驗收後案件結案。
- Render 免費方案閒置會休眠，`@Scheduled` 不會準時執行。
- 金額皆為新台幣整數（`int`）。

## Decisions

1. **錢包與紀錄分兩張表**：`wallets`（每位會員一筆，`user_id` 唯一、`balance`）與 `wallet_transactions`（類型、金額正負、異動後餘額、說明、關聯里程碑）。餘額以錢包為準，紀錄提供 F7 的收款明細與稽核。錢包第一次使用時才建立。
2. **改餘額一律鎖錢包**：以 `SELECT … FOR UPDATE` 讀取錢包後再加減，避免同時兩個請求造成餘額錯誤；每次操作只鎖一個錢包（存入託管鎖發案方、撥款鎖接案者），不會互相等待造成死結。
3. **託管狀態放在里程碑上**：`escrow_status`：`UNFUNDED`／`HELD`／`RELEASED`／`REFUNDED`，另存 `platform_fee`、`payout_amount`、`funded_at`、`released_at`、`auto_approved`。既有里程碑新增欄位後為 NULL，程式一律視為 `UNFUNDED`，不需資料遷移。
4. **先託管才能交付**：保障接案者動工前錢已在平台；發案方驗收後才撥款，保障發案方。
5. **手續費計算**：`fee = round(amount × 0.06)`（四捨五入到元），`payout = amount − fee`，兩者都存在里程碑上，之後管理員報表（P1）可直接加總。
6. **逾期自動驗收以「查看時檢查」實作**：雙方查看里程碑、提醒或錢包時，先在獨立 transaction（`REQUIRES_NEW`）把超過驗收期的 `SUBMITTED` 里程碑自動驗收並撥款，再回傳結果。不依賴排程，所以後端休眠也不會漏；缺點是沒人打開網站時不會「準時」發生，但任何一方下次查看時一定會補上。
7. **驗收期 7 天**，從最後一次交付時間起算；回應提供 `autoApproveAt`，前端顯示「發案方需於 X 前驗收，逾期自動驗收」。
8. **儲值為模擬**：直接加餘額並記錄 TOPUP，畫面明確標示「模擬儲值，不會實際扣款」。之後要接金流沙箱時，只需把儲值改成金流回呼後入帳。
9. **舊資料**：已是 `SUBMITTED` 但未託管的舊里程碑，驗收時不撥款（沒有錢可撥），只改狀態。

## Risks / Trade-offs

- [自動驗收不是準時發生] → 以「查看時補上」換取不需排程；報告時說明理由。
- [沒有提領] → 錢包餘額只能用來託管；提領到銀行屬真實金流，不在專題範圍。
