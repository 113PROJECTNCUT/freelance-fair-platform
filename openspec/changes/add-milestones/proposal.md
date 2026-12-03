# Proposal

## Why

老師要求「通知案件里程碑到期日」。目前 `/milestones` 頁只是前端假資料，里程碑沒有到期日、不會保存，也沒有任何通知；選定接案者（`add-job-application`）之後，案件就停在「進行中」，沒有後續流程。

## What Changes

- 選定接案者後，發案方可為案件新增里程碑：名稱、金額、到期日；待交付的里程碑可刪除。
- 里程碑流程：待交付 → 接案者交付（可附說明）→ 發案方驗收通過，或退回修改（需附原因）→ 接案者重新交付。
- 所有里程碑都驗收通過後，案件自動改為「已結案」（`CLOSED`）。
- 只有該案的發案方與被選定的接案者可以查看與操作里程碑。
- 到期提醒：會員可取得自己參與案件中「3 天內到期」與「已逾期」且尚未驗收的里程碑；日期以台灣時間計算。
- 前端：案件詳情頁新增里程碑區塊（依角色顯示新增、交付、驗收、退回）；頁首顯示提醒數量；帳號頁顯示里程碑提醒清單。
- 不包含：Email 通知（Render 免費方案會休眠，排程不可靠，之後以 GitHub Actions 定時觸發另做）、金流託管與手續費（仍為 `/milestones` 示範頁）、爭議仲裁。

## Capabilities

### New Capabilities
- `milestones`: 案件里程碑的建立、交付、驗收，以及到期提醒。

### Modified Capabilities
（無。案件狀態 `CLOSED` 已在 `job-posting` 預留。）

## Impact

- `server/`：新增 `milestone` 套件（`Milestone` 實體、API、提醒查詢）、台灣時區的 `Clock`；`JobApplicationRepository` 加查詢被選定接案者；`Job` 加結案方法。
- API：`GET/POST /api/jobs/{id}/milestones`、`DELETE /api/milestones/{id}`、`POST /api/milestones/{id}/submit`、`/approve`、`/reject`、`GET /api/me/reminders`。
- 資料庫：新增 `milestones` 資料表。
- `web/`：`JobDetail`、`Account`、頁首、`api/client.js`。
