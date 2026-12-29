# Proposal

## Why

合約簽署的標題、戳記與每一步都標示「模擬」，展示時畫面雜亂，看不出功能本身的流程。

## What Changes

- 簽署畫面、合約區塊與簽章戳記不再標示「模擬」，按鈕改為「手機已完成掃碼」。
- 新產生的合約第八條改為「以數位簽章簽署」，不提模擬憑證，也不宣稱經過憑證管理中心驗證。
- PIN 碼欄位保留一句「輸入任意 6–8 位數字即可」：網站是公開的，避免有人輸入真正的 PIN 碼。

憑證仍是模擬的，README 的說明與 `SIM-` 開頭的憑證序號不變。已產生的合約內容不變，驗章不受影響。

## Capabilities

### New Capabilities
（無）

### Modified Capabilities
- `contract-signing`: 調整實體卡、手機掃碼與戳記的畫面文字（需在 `add-contract-signing` 之後封存）。

## Impact

- `web/`：簽署對話框、合約區塊與樣式；`server/`：合約範本文字與姓名的錯誤訊息。
- API、資料表都不變。
