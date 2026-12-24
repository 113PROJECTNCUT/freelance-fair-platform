# Spec Delta

## Purpose

資料庫清空或報告前，一鍵建立可以展示完整流程的資料。

## ADDED Requirements

### Requirement: 建立展示資料
腳本 SHALL 只透過網站 API 建立一個發案方帳號、一個接案者帳號與三個案件：一個進行中、一個有人應徵、一個沒有人應徵。進行中案件的合約 MUST 已由雙方簽署，並有已撥款、待驗收、已託管、未託管各一個里程碑。

#### Scenario: 空的資料庫
- **WHEN** 在沒有任何資料的後端執行腳本
- **THEN** 發案方有三個案件，進行中案件的四個里程碑狀態分別為已撥款、待驗收、已託管、未託管

### Requirement: 可重複執行
重複執行 SHALL 只補齊缺少的資料，MUST NOT 重複建立帳號、案件或里程碑；指定 `fresh` 時 SHALL 另外建立一組新的案件。

#### Scenario: 連續執行兩次
- **WHEN** 腳本成功後再執行一次
- **THEN** 發案方仍為三個案件，錢包餘額與託管中金額不變

### Requirement: 密碼不公開
展示帳號的密碼 MUST 由環境變數 `DEMO_PASSWORD` 提供；沒有設定時腳本 SHALL 停止並說明設定方式。

#### Scenario: 沒有設定密碼
- **WHEN** 沒有設定 `DEMO_PASSWORD` 就執行腳本
- **THEN** 腳本以失敗結束，不呼叫任何 API
