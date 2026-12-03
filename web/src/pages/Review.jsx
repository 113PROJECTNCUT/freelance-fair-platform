import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { reviewsApi } from '../api/client.js'
import { useAuth } from '../auth/AuthContext.jsx'
import { useBackendStatus } from '../auth/BackendNotice.jsx'
import {
  AGAINST_LABEL, LEVEL_LABEL, PERSPECTIVE_LABEL, REVIEW_TEXT_LIMITS, extractText, fromLocal,
} from '../data/review.js'
import { reviewContract, SAMPLE_CONTRACT, SAMPLE_FAIR } from '../engine/contractReview.js'

const OTHER = { FREELANCER: 'CLIENT', CLIENT: 'FREELANCER' }

function Gauge({ title, data, main }) {
  return (
    <div className={`gauge lv-${data.level}${main ? ' main' : ''}`}>
      <div className="gauge-title">{title}</div>
      <div className="gauge-score">{data.score}</div>
      <div className="gauge-level">{LEVEL_LABEL[data.level]}</div>
      <div className="gauge-sub">{data.count} 個風險項目</div>
    </div>
  )
}

function Finding({ f }) {
  return (
    <div className={`finding sev-${f.severity}${f.againstMe ? ' mine' : ''}`}>
      <div className="finding-head">
        <span className={`pill sev-${f.severity}`}>{LEVEL_LABEL[f.severity] ?? f.severity}</span>
        <span className={`pill who-${f.against.toLowerCase()}`}>{AGAINST_LABEL[f.against]}</span>
        {f.againstMe && <span className="pill me">對你不利</span>}
        {f.conflictWith && <span className="pill conflict">與第 {f.conflictWith} 條矛盾</span>}
        <b>{f.label}</b>
      </div>
      <p className="clause-ref">{f.clauseIndex ? `原文：${f.clauseText}` : '整份合約缺少的約定'}</p>
      <p>{f.plain}</p>
      <p className="fix">建議修改：{f.fix}</p>
    </div>
  )
}

function History({ items, onOpen, activeId }) {
  if (!items) return <p className="muted">載入中…</p>
  if (!items.length) return <p className="muted">還沒有審查紀錄。</p>
  return (
    <ul className="my-jobs-list">
      {items.map((r) => (
        <li key={r.id}>
          <button className={`linklike${r.id === activeId ? ' on' : ''}`} onClick={() => onOpen(r.id)}>
            {new Date(r.createdAt).toLocaleString('zh-TW', { dateStyle: 'short', timeStyle: 'short' })}
            {r.job ? `・${r.job.title}` : ''}
          </button>
          <span className="small">
            以{PERSPECTIVE_LABEL[r.perspective]}立場　<span className={`lv-text lv-${r.myLevel}`}>{LEVEL_LABEL[r.myLevel]}（{r.myScore}）</span>
          </span>
        </li>
      ))}
    </ul>
  )
}

export default function Review() {
  const { user } = useAuth()
  const backend = useBackendStatus()
  const [params] = useSearchParams()
  const jobId = params.get('jobId')
  const online = backend === 'up' && !!user

  const [text, setText] = useState('')
  const [perspective, setPerspective] = useState('FREELANCER')
  const [result, setResult] = useState(null)
  const [onlyMine, setOnlyMine] = useState(true)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [history, setHistory] = useState(null)

  const loadHistory = () => reviewsApi.mine().then(setHistory).catch(() => setHistory([]))
  useEffect(() => { if (online) loadHistory() }, [online]) // eslint-disable-line react-hooks/exhaustive-deps

  const changePerspective = (p) => { setPerspective(p); setResult(null) }

  async function upload(e) {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) return
    try {
      setText((await extractText(file)).trim())
      setResult(null)
      setError('')
    } catch (err) {
      setError(err.message)
    }
  }

  async function run() {
    const t = text.trim()
    if (t.length < REVIEW_TEXT_LIMITS.min) return setError('請貼上或上傳合約內容（至少 20 字）。')
    if (t.length > REVIEW_TEXT_LIMITS.max) return setError('合約內容超過 10,000 字上限。')
    setError('')
    if (!online) {
      setResult(fromLocal(reviewContract(t), perspective))
      return
    }
    setBusy(true)
    try {
      setResult(await reviewsApi.create({ contractText: t, perspective, jobId: jobId ? Number(jobId) : undefined }))
      loadHistory()
    } catch (err) {
      setError(err.errors?.[0]?.message ?? err.message)
    } finally {
      setBusy(false)
    }
  }

  async function open(id) {
    setError('')
    try {
      const r = await reviewsApi.get(id)
      setResult(r)
      setPerspective(r.perspective)
    } catch (err) {
      setError(err.message)
    }
  }

  const shown = result ? result.findings.filter((f) => !onlyMine || f.againstMe) : []

  return (
    <>
      <h1 className="page-title">雙向合約健檢</h1>
      <p className="page-sub">同一份合約，接案者和發案方要注意的風險不一樣。先選你的立場，再貼上或上傳合約。</p>
      {backend === 'up' && !user && (
        <p className="notice"><Link to="/login">登入</Link>後審查結果會保存，可在下方查看紀錄；未登入時只在瀏覽器裡試用。</p>
      )}
      {backend === 'down' && <p className="notice warn">目前是示範模式（未連線後端），結果不會保存。</p>}

      <div className="grid two">
        <section className="card">
          <h3>① 你的立場</h3>
          <div className="seg">
            {['FREELANCER', 'CLIENT'].map((p) => (
              <button key={p} className={perspective === p ? 'on' : ''} onClick={() => changePerspective(p)}>
                我是{PERSPECTIVE_LABEL[p]}
              </button>
            ))}
          </div>

          <h3>② 合約內容</h3>
          {jobId && online && <p className="small muted">審查結果會綁定案件 #{jobId}</p>}
          <textarea value={text} onChange={(e) => { setText(e.target.value); setResult(null) }} placeholder={'第一條 …\n第二條 …'} />
          <div className="row">
            <button className="btn primary" onClick={run} disabled={busy}>{busy ? '審查中…' : '開始健檢'}</button>
            <label className="btn ghost file-btn">上傳 .txt／.docx
              <input type="file" accept=".txt,.docx" onChange={upload} hidden />
            </label>
            <button className="btn ghost small" onClick={() => { setText(SAMPLE_CONTRACT); setResult(null) }}>範例：問題合約</button>
            <button className="btn ghost small" onClick={() => { setText(SAMPLE_FAIR); setResult(null) }}>範例：公平合約</button>
            <span className="muted right">{text.trim().length.toLocaleString()} / 10,000 字</span>
          </div>
          {error && <p className="error">{error}</p>}

          {online && (
            <div className="review-history">
              <h3>我的審查紀錄</h3>
              <History items={history} onOpen={open} activeId={result?.id} />
            </div>
          )}
        </section>

        <section className="card">
          <h3>③ 審查結果{result && `（以${PERSPECTIVE_LABEL[result.perspective]}立場）`}</h3>
          {!result ? (
            <p className="empty">選好立場、貼上合約後按「開始健檢」，結果會顯示在這裡。</p>
          ) : (
            <>
              <div className="gauges">
                <Gauge main title={`你的風險（${PERSPECTIVE_LABEL[result.perspective]}）`} data={result.myRisk} />
                <Gauge title={`對方風險（${PERSPECTIVE_LABEL[OTHER[result.perspective]]}）`} data={result.otherRisk} />
              </div>
              <p className={`notice review-summary lv-${result.myRisk.level}`}>{result.summary}</p>
              {result.job && <p className="small muted">綁定案件：<Link to={`/jobs/${result.job.id}`}>{result.job.title}</Link></p>}
              <div className="tabs">
                <button className={onlyMine ? 'on' : ''} onClick={() => setOnlyMine(true)}>對我不利（{result.myRisk.count}）</button>
                <button className={!onlyMine ? 'on' : ''} onClick={() => setOnlyMine(false)}>全部（{result.findings.length}）</button>
              </div>
              {shown.length === 0
                ? <p className="empty">沒有{onlyMine ? '對你不利的' : ''}風險項目。</p>
                : shown.map((f, i) => <Finding key={`${f.ruleId}-${f.clauseIndex}-${i}`} f={f} />)}
              <p className="muted small">偵測引擎：{result.engine}　{result.disclaimer}</p>
            </>
          )}
        </section>
      </div>
    </>
  )
}
