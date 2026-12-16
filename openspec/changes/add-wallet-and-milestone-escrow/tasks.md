# Tasks

## 1. 後端：錢包

- [x] 1.1 `Wallet`、`WalletTransaction` 實體與 Repository（錢包悲觀鎖查詢）；`GET /api/me/wallet`、`POST /api/me/wallet/topup`（驗證：新會員錢包、模擬儲值、儲值金額不合法）

## 2. 後端：託管與撥款

- [x] 2.1 `Milestone` 加託管欄位；`POST /api/milestones/{id}/fund`（驗證：存入託管成功、餘額不足、接案者不能存入託管）
- [x] 2.2 交付前須託管；驗收撥款與手續費；刪除已託管里程碑退款（驗證：未託管不能交付、驗收後撥款、刪除後退款；既有里程碑測試改為先託管）
- [x] 2.3 逾期自動驗收（查看時檢查）（驗證：超過 7 天自動驗收、驗收期內不自動驗收）

## 3. 前端

- [x] 3.1 `api/client.js` 錢包與託管 API；金額、紀錄類型文字（驗證：`npm test` 通過）
- [x] 3.2 錢包頁（餘額、模擬儲值、收支紀錄）、頁首餘額（驗證：`npm run build` 成功，畫面檢查）
- [x] 3.3 里程碑區塊：託管狀態、存入託管、驗收期限、撥款明細（驗證：`npm run build` 成功，畫面檢查）

## 4. 文件與驗證

- [x] 4.1 README、`docs/requirements.md` C5、C6、F7、P3、P4 狀態更新
- [ ] 4.2 Server CI 綠燈；雲端以兩個帳號走一次「儲值 → 存入託管 → 交付 → 驗收 → 接案者收到款項」（組員確認）

## Workflow follow-up

- 報告完成後執行 `openspec archive add-wallet-and-milestone-escrow`
