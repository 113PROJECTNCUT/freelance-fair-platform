#!/usr/bin/env python3
"""透過網站 API 建立展示資料（openspec: add-demo-seed）。

環境變數：
  API            後端網址，例如 https://freelance-fair-platform.onrender.com
  DEMO_PASSWORD  兩個展示帳號共用的密碼（至少 8 碼，含英文與數字），不要寫進程式碼
  FRESH=true     另外建立一組全新的展示案件；預設只補齊缺少的資料

可以重複執行：已經完成的步驟會略過，中途失敗再跑一次會接著做。
"""
import json
import os
import sys
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone

API = os.environ.get("API", "http://localhost:8080").rstrip("/")
PASSWORD = os.environ.get("DEMO_PASSWORD", "")
FRESH = os.environ.get("FRESH", "").lower() == "true"
TODAY = datetime.now(timezone(timedelta(hours=8))).date()  # 台灣日期

CLIENT = {
    "email": "demo-client@example.com", "displayName": "王小明（展示）",
    "bio": "經營手作甜點品牌，正在找人製作形象網站。", "skills": [], "openForWork": False,
}
FREELANCER = {
    "email": "demo-freelancer@example.com", "displayName": "陳設計（展示）",
    "bio": "五年網站設計與前端經驗，擅長品牌形象網站。", "skills": ["React", "UI 設計", "RWD"], "openForWork": True,
}

MAIN_JOB = "品牌形象網站製作（展示）"
# 名稱、金額、幾天後到期、驗收期、要停在哪個狀態
MILESTONES = [
    ("需求訪談", 10000, 2, 3, "APPROVED"),    # 已驗收、已撥款
    ("設計稿確認", 20000, 5, 14, "SUBMITTED"),  # 待驗收；驗收期設最長，避免展示前就自動驗收
    ("前端頁面", 30000, 14, 10, "HELD"),       # 已託管、待交付
    ("上線與教學", 15000, 21, 7, "UNFUNDED"),   # 未託管
]


class ApiError(Exception):
    def __init__(self, status, message):
        super().__init__(f"HTTP {status}：{message}")
        self.status = status


def call(method, path, token=None, body=None):
    req = urllib.request.Request(API + path, method=method)
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, data, timeout=60) as res:
            raw = res.read()
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "replace")
        try:
            detail = json.loads(raw)
            message = detail.get("message", raw)
            fields = "；".join(f"{x['field']}: {x['message']}" for x in detail.get("errors") or [])
            message += f"（{fields}）" if fields else ""
        except (ValueError, AttributeError):
            message = raw[:300]
        raise ApiError(e.code, f"{method} {path} {message}") from None


def account(person):
    try:
        call("POST", "/api/auth/register", body={
            "email": person["email"], "password": PASSWORD, "displayName": person["displayName"]})
        print(f"建立帳號 {person['email']}")
    except ApiError as e:
        if e.status != 409:
            raise
        print(f"帳號已存在 {person['email']}")
    try:
        token = call("POST", "/api/auth/login", body={"email": person["email"], "password": PASSWORD})["token"]
    except ApiError as e:
        if e.status == 401:
            sys.exit(f"{person['email']} 登入失敗：DEMO_PASSWORD 跟當初建立帳號時的密碼不同")
        raise
    call("PUT", "/api/me/profile", token, {k: person[k] for k in ("displayName", "bio", "skills", "openForWork")})
    return token


def ensure_job(client, title, category, description, budget, criteria, usable):
    """找出可以沿用的同名案件，沒有就刊登一個"""
    if not FRESH:
        for job in call("GET", "/api/me/jobs", client):
            if job["title"] == title and job["status"] in usable:
                print(f"沿用案件「{title}」#{job['id']}")
                return job
    job = call("POST", "/api/jobs", client, {
        "title": title, "category": category, "description": description,
        "budgetMin": budget[0], "budgetMax": budget[1], "deadline": str(TODAY + timedelta(days=45)),
        "revisionLimit": 2, "ipOwnership": "CLIENT_OWNS", "portfolioAllowed": True,
        "acceptanceCriteria": criteria})
    print(f"刊登案件「{title}」#{job['id']}")
    return job


def ensure_applied(freelancer, job_id, message, price, days):
    if any(a["jobId"] == job_id for a in call("GET", "/api/me/applications", freelancer)):
        return
    call("POST", f"/api/jobs/{job_id}/applications", freelancer,
         {"message": message, "quotedPrice": price, "estimatedDays": days})
    print(f"接案者應徵案件 #{job_id}")


def ensure_contract(client, freelancer, job_id):
    """雙方簽署合約後才能存入託管"""
    info = call("GET", f"/api/jobs/{job_id}/contract", client)
    contract = info["contract"]
    if not info["required"] or (contract and contract["status"] == "SIGNED"):
        return
    if contract is None or contract["status"] == "EXPIRED":
        contract = call("POST", f"/api/jobs/{job_id}/contract", client, {"signDays": 14})
    signed = {s["role"] for s in contract["signatures"]}
    for role, token, name in (("CLIENT", client, "王小明"), ("FREELANCER", freelancer, "陳設計")):
        if role not in signed:
            call("POST", f"/api/contracts/{contract['id']}/sign", token,
                 {"signerName": name, "idLast4": "0000", "signMethod": "CARD"})
    print("雙方簽署合約")


def ensure_milestones(client, freelancer, job_id):
    path = f"/api/jobs/{job_id}/milestones"
    existing = {m["title"]: m for m in call("GET", path, client)["milestones"]}
    for title, amount, due, days, _ in MILESTONES:
        if title not in existing:
            existing[title] = call("POST", path, client, {
                "title": title, "amount": amount, "dueDate": str(TODAY + timedelta(days=due)), "acceptanceDays": days})

    need = sum(m["amount"] for t, _, _, _, goal in MILESTONES
               if goal != "UNFUNDED" and (m := existing[t])["escrowStatus"] == "UNFUNDED")
    balance = call("GET", "/api/me/wallet", client)["balance"]
    if need > balance:
        call("POST", "/api/me/wallet/topup", client, {"amount": 100000})

    for title, _, _, _, goal in MILESTONES:
        m = existing[title]
        url = f"/api/milestones/{m['id']}"
        if goal != "UNFUNDED" and m["status"] == "PENDING" and m["escrowStatus"] == "UNFUNDED":
            m = call("POST", url + "/fund", client)
        if goal in ("SUBMITTED", "APPROVED") and m["status"] == "PENDING":
            m = call("POST", url + "/submit", freelancer, {"note": f"{title}已完成，請確認"})
        if goal == "APPROVED" and m["status"] == "SUBMITTED":
            m = call("POST", url + "/approve", client)
        print(f"里程碑「{title}」：{m['status']}／{m['escrowStatus']}，驗收期 {m['acceptanceDays']} 天")


def main():
    if not PASSWORD:
        sys.exit("沒有設定 DEMO_PASSWORD。到 GitHub → Settings → Secrets and variables → Actions 新增")
    client, freelancer = account(CLIENT), account(FREELANCER)

    job = ensure_job(client, MAIN_JOB, "WEB",
                     "為手作甜點品牌製作形象網站，包含首頁、品牌故事、商品介紹與聯絡表單，需支援手機瀏覽。",
                     (60000, 90000), ["支援手機與桌機瀏覽", "聯絡表單可以寄出通知", "提供操作教學"],
                     ("OPEN", "IN_PROGRESS"))
    ensure_applied(freelancer, job["id"], "做過五個品牌形象網站，可以先提供設計稿確認再開發。", 75000, 30)
    if job["status"] == "OPEN":
        apps = call("GET", f"/api/jobs/{job['id']}/applications", client)
        mine = next(a for a in apps if a["applicant"]["displayName"] == FREELANCER["displayName"])
        call("POST", f"/api/jobs/{job['id']}/applications/{mine['id']}/accept", client)
        print("發案方選定接案者")
    ensure_contract(client, freelancer, job["id"])
    ensure_milestones(client, freelancer, job["id"])

    # 有人應徵、還沒選定：現場示範「選定接案者」
    poster = ensure_job(client, "聖誕檔期活動海報設計（展示）", "DESIGN",
                        "設計聖誕檔期活動海報一款，提供社群貼文與 A3 印刷兩種尺寸。",
                        (5000, 10000), ["提供印刷用 PDF 檔", "提供社群用 PNG 檔"], ("OPEN",))
    ensure_applied(freelancer, poster["id"], "擅長節慶主題設計，三天內可以提供初稿。", 8000, 7)
    # 沒有人應徵：現場示範「應徵案件」
    ensure_job(client, "商品介紹短影音剪輯（展示）", "VIDEO",
               "剪輯三支 30 秒商品介紹短影音，素材由發案方提供，需要上字幕與配樂。",
               (6000, 12000), ["三支影片皆有字幕", "輸出 1080x1920 直式影片"], ("OPEN",))

    print(f"\n完成。發案方 {CLIENT['email']}，接案者 {FREELANCER['email']}，密碼是 DEMO_PASSWORD 的內容。")


if __name__ == "__main__":
    try:
        main()
    except ApiError as err:
        sys.exit(f"失敗：{err}")
