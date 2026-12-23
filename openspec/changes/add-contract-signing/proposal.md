# Proposal

## Why

目前發案方選定接案者後，案件直接變成「進行中」，雙方沒有簽下任何合約就能託管款項、開始工作。發生爭議時，沒有一份雙方都確認過、且能證明沒被改過的文件。本變更補上「選定接案者 → 簽約 → 託管」中間缺少的簽約步驟，以**模擬的自然人憑證**做數位簽章。

## What Changes

- 發案方選定接案者後，可以由系統依案件資料產生合約並送出簽署；送出後內容固定。
- 雙方各自以模擬自然人憑證簽署，不限先後，兩人都簽完合約才生效。簽署方式二選一：
  - 實體卡：偵測讀卡機 → 讀取憑證 → 輸入 PIN 碼 → 完成。
  - 手機掃碼（模擬行動自然人憑證）：顯示示意 QR Code → 按「模擬手機已掃碼」→ 完成。
- 合約全文要捲到底才能開始簽署；簽完後合約下方顯示電子簽章戳記。
- 憑證與身分驗證是**模擬的**，不連接內政部憑證管理中心；SHA-256 雜湊與 RSA 數位簽章是**真的計算**，合約被竄改時驗章會失敗。
- 雙方可以隨時驗章，並可用「竄改示範」試改文字，看到驗章失敗（不會改到資料庫）。
- 本功能上線後才選定接案者的案件，雙方簽完合約前不能存入託管；上線前已在進行中的案件不受影響。
- 會員中心與頁首鈴鐺顯示待送簽、待簽署的合約。

不在範圍：真的讀卡機、手機 App 與憑證驗證、手寫簽名、簽署期限與拒簽、修改合約條款、PDF 匯出。

## Capabilities

### New Capabilities
- `contract-signing`: 合約的產生、雙方以模擬自然人憑證簽署、驗章、竄改偵測與待簽提醒。

### Modified Capabilities
- `escrow`: 需要簽約的案件，合約簽完才能存入託管（`add-wallet-and-milestone-escrow` 尚未封存，以新增需求表示）。

## Impact

- 資料庫：新增 `contracts`、`contract_signatures` 兩張表；`jobs` 新增欄位 `contract_required`。
- API：新增 `GET`／`POST /api/jobs/{id}/contract`、`POST /api/contracts/{id}/sign`、`POST /api/contracts/{id}/verify`、`GET /api/me/contract-todos`；`POST /api/milestones/{id}/fund` 多一種 409；里程碑總覽回應多一個欄位 `contractPending`。
- `server/`：新增 `contract` 套件；修改選定接案者與存入託管的流程。
- `web/`：案件頁新增合約區塊與簽署對話框；里程碑區塊、會員中心、頁首鈴鐺配合調整。
- 不需要新的套件或環境變數。
