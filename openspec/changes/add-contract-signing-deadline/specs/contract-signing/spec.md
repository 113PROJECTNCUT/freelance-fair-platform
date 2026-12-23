# Spec Delta

## ADDED Requirements

### Requirement: 送簽時設定簽署期限
發案方產生合約時 SHALL 能以 `signDays` 指定簽署期限 1–14 天；未指定時 MUST 為 7 天，超出範圍 MUST 回傳 400 並指出欄位 `signDays`。期限為送簽時間加上指定天數，合約回應 MUST 包含 `signDeadline`，送簽後 MUST NOT 能修改。

#### Scenario: 不填期限
- **WHEN** 發案方產生合約時沒有填簽署期限
- **THEN** 簽署期限為送簽後 7 天

#### Scenario: 自訂期限
- **WHEN** 發案方產生合約並設定 3 天
- **THEN** 簽署期限為送簽後 3 天

#### Scenario: 期限超出範圍
- **WHEN** 發案方設定 15 天
- **THEN** 回傳 400，錯誤欄位為 signDays，沒有產生合約

### Requirement: 逾期未簽完即失效
超過簽署期限仍未雙方簽完的合約 SHALL 顯示為 `EXPIRED`，之後簽署 MUST 回傳 409，且 MUST NOT 能存入託管。期限內已簽完的合約 MUST NOT 因時間經過而失效。沒有期限的既有合約 MUST NOT 逾期。

#### Scenario: 一方簽署後逾期
- **WHEN** 只有接案者簽署，超過期限後發案方才簽署
- **THEN** 回傳 409 並說明合約已逾期，合約狀態為 EXPIRED

#### Scenario: 期限內簽完不受影響
- **WHEN** 雙方在期限內簽完，之後超過期限再查看
- **THEN** 合約狀態仍為 SIGNED，可以存入託管

#### Scenario: 既有合約沒有期限
- **WHEN** 本變更上線前送簽、尚未簽完的合約
- **THEN** 狀態為 PENDING_SIGNATURE，仍可簽署

### Requirement: 逾期後重新送簽
合約逾期後，發案方 SHALL 能重新產生合約並設定新的期限；新合約 MUST 由雙方重新簽署，舊合約與其簽章 MUST 保留且不影響新合約。合約待簽署或已生效時重新產生 MUST 回傳 409。

#### Scenario: 重新送簽
- **WHEN** 合約逾期後，發案方再次產生合約
- **THEN** 回傳 201，案件目前的合約為新合約，狀態為 PENDING_SIGNATURE，沒有任何簽章

#### Scenario: 尚未逾期不能重新送簽
- **WHEN** 合約還在簽署期限內，發案方再次產生合約
- **THEN** 回傳 409，原合約不變

### Requirement: 期限的顯示與提醒
待簽署的合約 SHALL 在案件頁顯示期限（台灣時間）與剩餘時間，待簽署的待辦 MUST 顯示期限。需要簽約的案件合約逾期後，發案方 MUST 有一筆待送簽（`TO_SEND`）待辦，雙方 MUST NOT 再有該合約的待簽署待辦。

#### Scenario: 顯示剩餘時間
- **WHEN** 雙方查看 3 天後到期的待簽署合約
- **THEN** 畫面顯示簽署期限與剩餘天數

#### Scenario: 逾期後的待辦
- **WHEN** 待簽署的合約超過期限
- **THEN** 發案方的待辦為 TO_SEND，接案者沒有合約待辦
