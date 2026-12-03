# Spec Delta

## Purpose

讓發案方與被選定的接案者依里程碑交付與驗收，並在里程碑快到期或逾期時提醒雙方。

## ADDED Requirements

### Requirement: 新增里程碑
系統 SHALL 允許發案方為自己狀態為 `IN_PROGRESS` 的案件新增里程碑，包含名稱（1–50 字）、金額（1–10,000,000 元）與到期日；到期日 MUST 不早於今天（台灣時間）。成功回傳 201，狀態為 `PENDING`。非發案方 403；案件不是進行中 409；欄位不符 400 並指出欄位。

#### Scenario: 新增成功
- **WHEN** 發案方為已選定接案者的案件新增一個 7 天後到期的里程碑
- **THEN** 回傳 201，狀態為 PENDING

#### Scenario: 接案者不能新增
- **WHEN** 被選定的接案者新增里程碑
- **THEN** 回傳 403

#### Scenario: 案件還在招募不能新增
- **WHEN** 發案方為狀態 OPEN 的案件新增里程碑
- **THEN** 回傳 409

#### Scenario: 到期日已過
- **WHEN** 發案方新增到期日為昨天的里程碑
- **THEN** 回傳 400，錯誤欄位為 dueDate

### Requirement: 查看里程碑
系統 SHALL 讓該案的發案方與被選定的接案者列出案件的所有里程碑，依到期日排序，並回傳雙方資訊、自己的角色（`CLIENT`／`FREELANCER`），以及每個里程碑距到期的天數與到期狀態（`OVERDUE` 已逾期、`DUE_SOON` 3 天內到期，已驗收則為空）。其他會員 MUST 收到 403。

#### Scenario: 接案者查看
- **WHEN** 被選定的接案者查看案件里程碑
- **THEN** 回傳 200，角色為 FREELANCER，包含里程碑清單

#### Scenario: 無關會員不能查看
- **WHEN** 沒有參與案件的會員查看里程碑
- **THEN** 回傳 403

### Requirement: 刪除里程碑
發案方 SHALL 能刪除狀態為 `PENDING` 的里程碑；已交付或已驗收的里程碑 MUST NOT 刪除（409）。

#### Scenario: 刪除待交付里程碑
- **WHEN** 發案方刪除待交付的里程碑
- **THEN** 回傳 204，清單中不再出現

### Requirement: 交付與驗收
被選定的接案者 SHALL 能交付狀態為 `PENDING` 或 `REVISION` 的里程碑（可附 500 字內說明），狀態改為 `SUBMITTED`。發案方 SHALL 能對 `SUBMITTED` 的里程碑驗收通過（`APPROVED`）或退回修改（`REVISION`，原因 1–200 字必填）。角色不符 403，狀態不符 409。所有里程碑都 `APPROVED` 時，案件狀態 MUST 改為 `CLOSED`。

#### Scenario: 交付後驗收通過
- **WHEN** 接案者交付里程碑，發案方驗收通過
- **THEN** 里程碑狀態為 APPROVED

#### Scenario: 退回修改後重新交付
- **WHEN** 發案方以原因退回已交付的里程碑，接案者再次交付
- **THEN** 退回後狀態為 REVISION 並保存原因，重新交付後為 SUBMITTED

#### Scenario: 發案方不能代替交付
- **WHEN** 發案方交付里程碑
- **THEN** 回傳 403

#### Scenario: 未交付不能驗收
- **WHEN** 發案方驗收狀態為 PENDING 的里程碑
- **THEN** 回傳 409

#### Scenario: 全部驗收後結案
- **WHEN** 案件唯一的里程碑驗收通過
- **THEN** 案件狀態為 CLOSED

### Requirement: 里程碑到期提醒
系統 SHALL 讓會員取得自己參與（發案方或被選定的接案者）的案件中，尚未驗收且到期日在 3 天內或已逾期的里程碑，每筆包含案件 id 與標題、里程碑名稱、到期日、距到期天數（逾期為負數）、提醒類型（`DUE_SOON`／`OVERDUE`）、里程碑狀態與自己的角色；已逾期的排在前面，其餘依到期日由近到遠。日期 MUST 以台灣時間（Asia/Taipei）計算。

#### Scenario: 3 天內到期
- **WHEN** 接案者有一個 2 天後到期、尚未交付的里程碑
- **THEN** 提醒中有這筆，類型 DUE_SOON，距到期 2 天

#### Scenario: 已逾期
- **WHEN** 發案方的案件有一個昨天到期、尚未驗收的里程碑
- **THEN** 提醒中有這筆，類型 OVERDUE，距到期 -1 天，且排在第一筆

#### Scenario: 還早或已驗收不提醒
- **WHEN** 里程碑 10 天後才到期，或已驗收通過
- **THEN** 提醒中沒有這筆
