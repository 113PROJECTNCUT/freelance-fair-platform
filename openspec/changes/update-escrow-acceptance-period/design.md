# Design

## Context

- 目前 `Milestone.ACCEPTANCE_PERIOD` 固定 7 天；`AutoApproveService` 以「現在 − 7 天」為界線，一次查出所有該自動驗收的里程碑。
- 組員的「我的待辦」（`update-member-center-modes`）用 `Milestone.autoApproveAt()` 算發案方的驗收期限。

## Decisions

1. **新增欄位 `milestones.acceptance_days`，可為 NULL**：`ddl-auto: update` 只會新增欄位、不會補值，既有資料為 NULL；程式以 `getAcceptanceDays()` 把 NULL 當 7，不需資料遷移，舊里程碑行為完全不變。
2. **範圍 3–14 天、預設 7**：少於 3 天發案方來不及看；超過 14 天接案者等太久，失去自動驗收保障接案者的意義。
3. **自動驗收改成「先粗篩、再逐筆判斷」**：每筆天數不同，JPQL 無法可攜地寫「交付時間 ＋ 各自天數」。改成先查「交付已超過 3 天（最短驗收期）」的待驗收里程碑，再用 `autoApproveAt()` 逐筆判斷是否到期。資料量是專題規模，逐筆判斷沒有效能問題。
4. **`autoApproveAt()` 改用各自的驗收期**：所有呼叫端（里程碑回應、組員的待辦清單）自動跟著正確，不必各自修改。
5. **建立後不能修改驗收期**：避免接案者已交付後，發案方臨時把驗收期拉長；要改只能刪除未交付的里程碑重建（已託管會退款）。

## Risks / Trade-offs

- [粗篩會多查一些里程碑] → 只多查「交付 3 天以上、還在驗收期內」的少量資料，可接受。
