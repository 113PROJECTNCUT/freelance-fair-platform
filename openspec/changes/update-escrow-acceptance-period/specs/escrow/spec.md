# Spec Delta

## Purpose

讓發案方依每期工作量設定驗收期，自動驗收時間依該期的驗收期計算。

## ADDED Requirements

### Requirement: 驗收期由發案方設定
發案方新增里程碑時 MAY 指定驗收期 `acceptanceDays`，範圍 3–14 天；未指定時 MUST 為 7 天，超出範圍回傳 400 並指出欄位 `acceptanceDays`。里程碑回應 SHALL 包含 `acceptanceDays`；未設定驗收期的既有里程碑 MUST 視為 7 天。

#### Scenario: 不填驗收期
- **WHEN** 發案方新增里程碑時沒有填驗收期
- **THEN** 回傳的 acceptanceDays 為 7

#### Scenario: 自訂驗收期
- **WHEN** 發案方新增驗收期 5 天的里程碑
- **THEN** 回傳的 acceptanceDays 為 5

#### Scenario: 驗收期超出範圍
- **WHEN** 發案方新增驗收期 2 天的里程碑
- **THEN** 回傳 400，錯誤欄位為 acceptanceDays

### Requirement: 依驗收期自動驗收
接案者交付後，自動驗收時間 SHALL 為「交付時間 ＋ 該里程碑的驗收期」；超過此時間仍為 `SUBMITTED` 的里程碑 MUST 自動驗收並撥款，未超過的 MUST NOT 自動驗收。

#### Scenario: 超過自訂驗收期自動驗收
- **WHEN** 驗收期 5 天的已託管里程碑在 6 天前交付，發案方沒有驗收或退回
- **THEN** 里程碑為 APPROVED 且標示自動驗收，接案者收到款項

#### Scenario: 自訂驗收期內不自動驗收
- **WHEN** 驗收期 10 天的已託管里程碑在 8 天前交付
- **THEN** 狀態仍為 SUBMITTED，自動驗收時間為交付後 10 天
