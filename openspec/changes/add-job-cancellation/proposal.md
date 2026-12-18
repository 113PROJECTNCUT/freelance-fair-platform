# Proposal

## Why

發案方刊登案件後沒有辦法撤回：刊錯、需求取消或已經找到人，案件都會一直留在「找案件」裡，還會持續收到應徵。直接刪除會讓應徵者與受邀者的紀錄憑空消失，也會讓日後的爭議處理（P5）少了依據，所以改用「取消案件」：資料保留，只是不再招募。

## What Changes

- 發案方可以「取消案件」：只限自己刊登、狀態為招募中（`OPEN`）的案件；可填取消原因（選填，最多 200 字）。案件狀態改為「已取消」（`CANCELLED`），記錄取消時間與原因。
- 取消後：
  - 案件不再出現在「找案件」列表與搜尋結果。
  - 案件頁仍可用網址開啟，顯示「此案件已取消」與原因，不能應徵、不能邀請。
  - 該案件尚未處理的應徵改為「案件已取消」（新的應徵狀態 `CANCELLED`），應徵者在「我的應徵」看得到。
  - 收到邀請的人在「收到的邀請」看到「已取消」，不能再應徵。
  - 綁定該案件的合約審查紀錄保留不動。
- 進行中（已選定接案者）與已結案的案件不能取消；取消後也不能重新上架。
- 前端：會員中心「我刊登的案件」每一列與案件詳情頁（發案方看自己的案件時）都有「取消案件」按鈕，按下後跳出確認視窗並可填原因；「我刊登的案件」與「我的應徵」的篩選各加上「已取消」／「案件已取消」。
- 資料庫：雲端 MySQL 上的狀態欄位若是舊版建立的 ENUM，啟動時轉為 VARCHAR，讓新狀態值存得進去。
- 不包含：真的刪除資料、取消進行中的案件（退款與雙方同意，之後與爭議處理一起做）、重新上架或複製案件、編輯案件、管理員下架。

## Capabilities

### New Capabilities
- `job-cancellation`: 發案方取消招募中的案件，以及取消後案件、應徵、邀請的呈現與限制。

### Modified Capabilities
（無。`job-posting`、`job-application` 尚未封存；「搜尋只列招募中」與「只有招募中可應徵／邀請」的既有行為不變，取消相關的行為以本 change 的新增需求表示。）

## Impact

- `server/`：`JobStatus` 加 `CANCELLED`；`Job` 加取消時間、原因與取消方法；`ApplicationStatus` 加 `CANCELLED`；`JobService` 取消流程；新增狀態欄位遷移（ENUM → VARCHAR）；測試。
- API：新增 `POST /api/jobs/{id}/cancel`（`{reason?}`）；`JobResponse` 多 `cancelledAt`、`cancelReason`。
- 資料庫：`jobs` 新增 `cancelled_at`、`cancel_reason` 欄位（`ddl-auto: update` 自動建立）；MySQL 上 `jobs.status`、`job_applications.status` 若為 ENUM 則改為 VARCHAR(20)。
- `web/`：`api/client.js`、狀態標籤、`JobDetail`（取消按鈕、已取消提示、里程碑區塊只在進行中與已結案顯示）、會員中心發案方與接案者篩選。
- 文件：README API 表、`docs/requirements.md`（C2）。
