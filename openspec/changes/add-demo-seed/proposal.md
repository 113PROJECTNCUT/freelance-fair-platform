# Proposal

## Why

雲端資料庫的免費方案停止服務，帳號、案件、里程碑全部消失。重建一套可以展示的資料要用兩個帳號手動操作十幾步，報告前很容易漏掉。

## What Changes

- 新增腳本，透過網站既有的 API 建立展示帳號、案件、合約與各種狀態的里程碑。
- 新增 GitHub Actions「建立展示資料」，手動按一下就對雲端執行。
- 展示帳號的密碼放在 GitHub Secrets，不寫進公開的程式碼。
- Server CI 對測試後端實際執行腳本兩次，API 改動讓腳本失效時會立刻發現。

## Capabilities

### New Capabilities
- `demo-seed`: 一鍵建立可重複執行的展示資料。

### Modified Capabilities
（無）

## Impact

- 新增 `scripts/seed_demo.py`、`.github/workflows/seed-demo.yml`；修改 `server-ci.yml` 與 README。
- 後端、前端、資料表都不變。
