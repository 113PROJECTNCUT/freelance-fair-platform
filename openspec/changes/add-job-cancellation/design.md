# Design

## Context

- 案件狀態 `JobStatus`：`OPEN`、`IN_PROGRESS`、`CLOSED`；搜尋只列 `OPEN`（`JobService.search` 用 `hasStatus(OPEN)`），應徵、邀請、選定都已用 `requireOpen` 擋非招募中的案件。
- 雲端 MySQL 的資料表是 Hibernate 以 `ddl-auto: update` 建的，`@Enumerated(STRING)` 欄位在 MySQL 會建成 `ENUM(...)`；`update` 不會修改既有欄位，所以直接加新的 enum 值，寫入 `CANCELLED` 會失敗。`unify-member-role` 的 `RoleColumnMigration` 已經遇過同樣問題，以啟動時 `ALTER ... VARCHAR(20)` 解決。
- 招募中的案件不可能有里程碑（新增里程碑要求 `IN_PROGRESS`），所以取消時不會牽涉到託管的錢。
- 前端 `JobDetail` 目前以 `job.status !== 'OPEN'` 判斷是否顯示里程碑區塊，加上 `CANCELLED` 後會誤顯示。

## Goals / Non-Goals

**Goals:**
- 取消是單一交易：案件改狀態與待審應徵改狀態一起成功或一起失敗。
- 雲端既有資料不需手動操作即可使用新狀態。

**Non-Goals:**
- 不做實體刪除，也不提供「恢復」。
- 不通知（沒有 Email；應徵者在「我的應徵」看得到）。

## Decisions

### 1. 用狀態 `CANCELLED` 而不是刪除
資料保留、可追溯；搜尋已經只列 `OPEN`，所以已取消的案件自動從列表消失，不需改搜尋。替代方案「軟刪除旗標 `deleted`」需要在每個查詢加條件，容易漏，且與既有狀態機重疊。

### 2. API：`POST /api/jobs/{id}/cancel`
請求 `{ "reason": "..." }`（body 可省略），回傳更新後的 `JobResponse`。用 POST 動作端點而不是 `DELETE /api/jobs/{id}`，避免讓人以為資料被刪除，也與既有 `/accept`、`/submit`、`/approve` 的風格一致。
- 以 `findForUpdate` 鎖住案件，避免與「選定接案者」同時發生時兩邊都成功（選定也用同一個鎖）。
- 檢查順序：401 → 404 → 403 → 409 → 400（原因長度在 DTO 驗證，Spring 會先回 400；規格只要求各錯誤碼成立）。

### 3. 應徵改為 `ApplicationStatus.CANCELLED`
取消時把該案 `PENDING` 的應徵改為 `CANCELLED`，讓「我的應徵」的狀態篩選能正確分類。沒有其他狀態需要處理（招募中的案件不會有 `ACCEPTED`／`REJECTED`）。邀請沒有自己的狀態，前端依 `jobStatus` 顯示「已取消」即可。

### 4. `Job` 新增欄位
`cancelled_at`（Instant，可為空）、`cancel_reason`（VARCHAR(200)，可為空）；`Job.cancel(reason, now)` 設定狀態與欄位。`JobResponse` 增加 `cancelledAt`、`cancelReason`。

### 5. 狀態欄位遷移
新增 `StatusColumnMigration`（與 `RoleColumnMigration` 同樣模式，只在 MySQL 執行、可重複執行）：若 `jobs.status` 或 `job_applications.status` 的 `DATA_TYPE` 為 `enum`，執行 `ALTER TABLE … MODIFY status VARCHAR(20) NOT NULL`。H2 每次都是新資料庫，不需處理。順便檢查 `milestones.status`、`milestones.escrow_status` 不在本次範圍（沒有新增值）。

### 6. 前端
- `JOB_STATUS_LABEL.CANCELLED = '已取消'`、`APPLICATION_STATUS_LABEL.CANCELLED = '案件已取消'`；篩選清單加入對應選項。
- 共用 `CancelJobDialog` 元件（確認視窗＋原因欄位，最多 200 字），會員中心與案件詳情頁都用它；取消成功後更新列表或重新載入案件。
- `JobDetail`：已取消時顯示提示區塊（原因、取消日期）；里程碑區塊改為只在 `IN_PROGRESS`、`CLOSED` 顯示；應徵區塊在已取消時，非發案方顯示「此案件已取消，無法應徵」，發案方仍可看到應徵者清單（唯讀）。
- `ApplySection` 中「選定後無法取消」的說明文字改為「選定後就不能取消案件」。

## Risks / Trade-offs

- [ALTER TABLE 在雲端資料庫啟動時執行，失敗會讓後端起不來] → 只在欄位確定是 ENUM 時才執行；與已上線的 `RoleColumnMigration` 相同做法，已驗證可行。
- [發案方誤按取消，且不能復原] → 確認視窗明確寫出「不能復原」；要的話重新刊登。
- [應徵者不會即時知道案件取消] → 本次不做通知；在「我的應徵」與案件頁都清楚顯示。

## Migration Plan

- 先部署後端：啟動時遷移欄位型別，新增欄位由 `ddl-auto: update` 建立；既有資料不變。
- 再部署前端。
- 回滾：退回舊版後端時，若資料庫已有 `CANCELLED` 的資料，舊版讀到未知 enum 值會出錯；回滾前需把這些案件手動改回 `OPEN` 或保持新版。風險低（取消是新功能，回滾前資料量小）。
