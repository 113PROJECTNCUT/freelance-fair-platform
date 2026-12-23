# Design

## Context

- 動機見 proposal.md。選定接案者時，`ApplicationService.accept` 會鎖住案件並把狀態改為 `IN_PROGRESS`；存入託管的入口是 `MilestoneService.fund`。
- 正式資料庫為 MySQL，`ddl-auto: update` 只會新增資料表與欄位，不會補舊資料，也不會移除限制條件。
- 接案者報價在 `job_applications.quoted_price`，其餘合約條件都在 `jobs` 與 `job_acceptance_items`。

## Goals / Non-Goals

**Goals:**
- 簽章與驗章真的計算，能現場證明合約有沒有被改過。
- 不改動案件狀態流程與組員既有的待辦 API。

**Non-Goals:**
- 不具法律效力，不驗證簽署人的真實身分。
- 不防範能同時改寫合約、公鑰與簽章的資料庫管理者（見 Risks）。

## Decisions

### 1. 資料表

`contracts`（一份合約）

| 欄位 | 型別 | 說明 |
|---|---|---|
| `id` | BIGINT PK | 合約編號 |
| `job_id` | BIGINT FK → jobs，索引 | 所屬案件 |
| `client_id`、`freelancer_id` | BIGINT FK → users | 簽約雙方 |
| `content` | 長文字 | 產生當下的合約全文 |
| `content_hash` | VARCHAR(64) | 合約全文的 SHA-256 |
| `status` | VARCHAR(20) | `PENDING_SIGNATURE`／`SIGNED` |
| `created_at`、`signed_at` | DATETIME | 送簽時間、雙方簽完的生效時間 |

`contract_signatures`（一方的簽章；`contract_id` + `signer_role` 唯一）

| 欄位 | 型別 | 說明 |
|---|---|---|
| `id` | BIGINT PK | |
| `contract_id` | BIGINT FK → contracts | 所屬合約 |
| `signer_id` | BIGINT FK → users | 簽署的會員 |
| `signer_role` | VARCHAR(20) | `CLIENT`／`FREELANCER` |
| `signer_name`、`id_last4` | VARCHAR(30)、VARCHAR(4) | 模擬憑證上的姓名與身分證末四碼 |
| `sign_method` | VARCHAR(20) | 簽署方式：`CARD`（實體卡）／`MOBILE`（手機掃碼） |
| `certificate_serial` | VARCHAR(40) | 模擬憑證序號 |
| `public_key` | VARCHAR(1000) | 驗章用公鑰（Base64） |
| `signature` | VARCHAR(1000) | 數位簽章（Base64） |
| `signed_at` | DATETIME | 簽署時間 |

`jobs.contract_required`（BOOLEAN，可為 NULL）：選定接案者時設為 true；NULL 視為不需要，因此舊案件不必轉換資料。

合約全文存成快照，不在查看時重新產生，否則範本改版後舊合約會驗章失敗。狀態欄位明確使用 VARCHAR，避免 MySQL ENUM 之後不能新增狀態。`job_id` 不設唯一限制，由程式鎖住案件列來避免重複；之後若要保留多次送簽的歷史，不必移除限制。

### 2. 每次簽署產生一組 RSA 2048 金鑰

後端用 JDK 內建的 `KeyPairGenerator` 與 `SHA256withRSA`。私鑰簽完就丟棄，只存公鑰與簽章。考慮過用 BouncyCastle 發真的 X.509 憑證，但會多一個套件且沒有真的發證單位，對展示沒有幫助。

簽章內容固定為一段文字：版本、合約編號、合約雜湊、角色、姓名、末四碼、憑證序號、簽署方式、簽署時間。簽署時間先截到秒再簽，避免資料庫小數位數不同造成驗章失敗。

### 3. 驗章一律由全文重算

驗章時重新計算全文雜湊並組出簽章內容，不相信資料庫裡的 `content_hash`；同時比對兩者是否一致。`POST /api/contracts/{id}/verify` 可帶選填的 `content`：有帶就用該文字驗證（竄改示範），不寫入資料庫。

### 4. PIN 碼只在前端檢查

憑證驗證是模擬的，PIN 碼不影響簽章結果，因此不送到後端，避免有人誤填真實 PIN 碼而外流。代價是直接呼叫 API 不需要 PIN 碼；身分仍以登入帳號（JWT）判斷。

### 5. 兩種簽署方式共用同一個 API

實體卡與手機掃碼只有前端畫面不同，最後都呼叫 `POST /api/contracts/{id}/sign`，以 `signMethod` 區分。QR Code 是前端畫的示意圖，不含網址或資料，不需要新套件；完成掃碼由按鈕觸發而不是計時，展示時可以控制節奏。

### 6. 是否讀完合約只在前端檢查

捲到底只是提醒使用者閱讀，後端無法證明使用者真的讀過，因此不存資料庫，也不列為 API 的必要條件。簽章戳記直接由簽章資料組成，不另外存圖片。

### 7. 併發

產生合約時鎖住案件列；簽署時鎖住合約列，避免雙方同時簽署時都以為對方還沒簽，造成合約停在待簽署。

### 8. 待辦用獨立 API

新增 `GET /api/me/contract-todos`，不改 `/api/me/todos`。後者每筆都以里程碑為主（`milestoneId`、託管狀態），合約塞不進去；前端把兩者數量相加顯示在鈴鐺。

## Risks / Trade-offs

- [公鑰與簽章放在同一個資料庫，能改資料庫的人可以整組重簽] → 真實系統由憑證管理中心保證公鑰屬於誰；這是模擬的限制，報告時說明。
- [新案件沒簽約會被擋住託管，既有測試的託管流程會失敗] → 測試的前置步驟補上雙方簽約，另加舊案件不受限制的測試。
- [使用者誤以為是正式簽署] → 簽署畫面與合約區塊都標示「模擬」。

## Migration Plan

部署時 Hibernate 自動新增兩張表與一個可為 NULL 的欄位，不需手動轉換。要退回時還原程式即可，多出的表與欄位不影響舊版。
