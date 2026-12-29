# Spec Delta

## MODIFIED Requirements

### Requirement: 實體卡簽署畫面
選擇實體卡時，畫面 SHALL 依序呈現：偵測讀卡機、讀取憑證、輸入 PIN 碼、簽章完成。PIN 碼 MUST 為 6–8 位數字才能繼續，且 MUST NOT 送到伺服器或被保存。畫面 MUST 說明輸入任意 6–8 位數字即可，MUST NOT 要求真正的 PIN 碼。

#### Scenario: 完成簽署流程
- **WHEN** 使用者填好姓名與末四碼，輸入 6 位數字的 PIN 碼並確認
- **THEN** 顯示簽章完成與憑證序號，合約區塊更新為已簽署

#### Scenario: PIN 碼格式錯誤
- **WHEN** 使用者輸入 4 位數字的 PIN 碼
- **THEN** 顯示格式錯誤，不送出簽署

#### Scenario: PIN 碼不離開瀏覽器
- **WHEN** 使用者完成簽署
- **THEN** 送到伺服器的簽署請求不包含 PIN 碼

### Requirement: 手機掃碼簽署畫面
選擇手機掃碼時，畫面 SHALL 顯示QR Code 與「手機已完成掃碼」按鈕，按下後才送出簽署並顯示簽章完成，MUST NOT 自動完成，也不要求 PIN 碼。QR Code MUST NOT 包含網址或資料。

#### Scenario: 完成掃碼簽署
- **WHEN** 使用者填好姓名與末四碼，選擇手機掃碼並按「手機已完成掃碼」
- **THEN** 顯示簽章完成與憑證序號，簽署方式記錄為 MOBILE

#### Scenario: 沒有按下按鈕
- **WHEN** 使用者停留在 QR Code 畫面或關閉視窗
- **THEN** 合約不會被簽署

### Requirement: 電子簽章戳記
已簽署的一方 SHALL 在合約下方顯示簽章戳記，內容 MUST 包含角色、姓名、簽署時間（台灣時間）、憑證序號與簽署方式。尚未簽署的一方 MUST 顯示「尚未簽署」。

#### Scenario: 雙方都已簽署
- **WHEN** 任一方查看雙方已簽署的合約
- **THEN** 合約下方顯示兩個簽章戳記

#### Scenario: 只有一方簽署
- **WHEN** 只有接案者簽署完成
- **THEN** 接案者的位置顯示戳記，發案方的位置顯示「尚未簽署」
