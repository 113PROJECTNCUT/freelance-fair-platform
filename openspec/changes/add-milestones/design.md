# Design

## Context

- `add-job-application` 選定接案者後，案件為 `IN_PROGRESS`，被選定者是該案唯一 `ACCEPTED` 的應徵。
- Render 免費方案閒置 15 分鐘會休眠，後端排程（`@Scheduled`）不會準時執行。

## Decisions

1. **提醒在查詢時即時計算，不用排程**：`GET /api/me/reminders` 依「今天（台灣時間）＋3 天」查出未驗收的里程碑。使用者打開網站就會看到，不受後端休眠影響，也不需要另存通知資料表。Email 通知需要能叫醒後端的外部排程（GitHub Actions cron），留給之後的 change。
2. **台灣時區的 `Clock` bean**：Render 主機是 UTC，台灣早上 8 點前用 `LocalDate.now()` 會差一天；所有「今天」都由 `Clock.system(Asia/Taipei)` 取得，測試可替換。
3. **角色由關係決定**：發案方＝案件刊登者；接案者＝該案 `ACCEPTED` 的應徵者。兩者以外一律 403。
4. **狀態機**：`PENDING`（待交付）→ `SUBMITTED`（待驗收）→ `APPROVED`（已驗收）；`SUBMITTED` 可退回 `REVISION`（退回修改），`REVISION` 可再交付。只有 `PENDING` 可刪除，避免刪掉已交付的紀錄。
5. **自動結案**：驗收通過時若該案所有里程碑都 `APPROVED`，案件改為 `CLOSED`。結案後不能再新增里程碑（案件不是 `IN_PROGRESS`）。
6. **金額只記錄、不託管**：金流、手續費、仲裁仍是 `/milestones` 示範頁，避免本 change 過大；里程碑金額之後可直接接上託管流程。
7. **提醒查詢**：一個 JPQL 查詢，條件為未驗收、到期日 ≤ 今天＋3、且（我是發案方 或 存在我被選定的應徵）；排序：到期日由早到晚，已逾期的自然在前。

## Risks / Trade-offs

- [沒有主動推播] → 使用者要打開網站才看得到；頁首顯示提醒數量，登入後第一眼就看到。
- [里程碑金額總和不檢查是否等於報價] → 雙方可能協議調整；只在畫面上顯示合計供參考。
