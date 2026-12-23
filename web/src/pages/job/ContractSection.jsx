import { useEffect, useRef, useState } from 'react'
import { contractsApi } from '../../api/client.js'
import { CONTRACT_STATUS_LABEL, SIDES, SIDE_LABEL, SIGN_DAYS, SIGN_METHOD_LABEL, TODOS_CHANGED, reachedEnd, remainingText, signDaysError, stampTime, tamperAmount } from '../../data/contracts.js'
import SignContractDialog from './SignContractDialog.jsx'

/** 電子簽章戳記；還沒簽的一方顯示「尚未簽署」 */
function Stamp({ label, signature: s }) {
  if (!s) return <div className="stamp empty-stamp"><b>{label}</b><span>尚未簽署</span></div>
  return (
    <div className="stamp">
      <span className="sim-tag">模擬</span>
      <b>{label}</b>
      <span className="stamp-name">{s.signerName}</span>
      <span className="small">{stampTime(s.signedAt)}</span>
      <span className="small">{SIGN_METHOD_LABEL[s.signMethod]}｜身分證末四碼 {s.idLast4}</span>
      <code>{s.certificateSerial}</code>
    </div>
  )
}

function VerifyResult({ result: r }) {
  return (
    <div className={`verify-result ${r.valid ? 'ok' : 'bad'}`} role="status">
      <b>{r.valid ? '✓' : '✕'} {r.message}</b>
      <ul className="small">
        <li>合約內容：{r.contentIntact ? '與送簽時相同' : '與送簽時不同'}</li>
        {r.signatures.map((s) => <li key={s.role}>{SIDE_LABEL[s.role]} {s.signerName}：{s.valid ? '簽章有效' : '簽章無效'}</li>)}
      </ul>
      <p className="small hash">目前內容的 SHA-256：<code>{r.contentHash}</code></p>
    </div>
  )
}

/** 竄改示範：試改文字後驗章，不會改到已保存的合約 */
function TamperDemo({ contract }) {
  const [text, setText] = useState(contract.content)
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const edit = (value) => { setText(value); setResult(null) }

  async function verify() {
    setError('')
    try {
      setResult(await contractsApi.verify(contract.id, text))
    } catch (e) {
      setError(e.errors?.[0]?.message ?? e.message)
    }
  }

  return (
    <details className="tamper-demo">
      <summary>竄改示範：改了合約會怎樣？</summary>
      <p className="muted small">在這裡改文字後驗章，看簽章能不能抓到。只是示範，不會改到正式合約。</p>
      <textarea className="short" aria-label="示範用合約文字" value={text} onChange={(e) => edit(e.target.value)} />
      <div className="row">
        <button type="button" className="btn ghost small" onClick={() => edit(tamperAmount(text))}>報酬多加一個 0</button>
        <button type="button" className="btn ghost small" onClick={() => edit(contract.content)}>恢復原文</button>
        <button type="button" className="btn primary small" onClick={verify}>用這份文字驗章</button>
      </div>
      {error && <p className="form-error">{error}</p>}
      {result && <VerifyResult result={result} />}
    </details>
  )
}

/** 送簽：設定簽署期限並產生合約；逾期後重新送簽也用這個（openspec: add-contract-signing-deadline） */
function SendForm({ label, busy, onSend }) {
  const [days, setDays] = useState(String(SIGN_DAYS.default))
  const [error, setError] = useState('')

  function submit(e) {
    e.preventDefault()
    const message = signDaysError(days)
    setError(message)
    if (!message) onSend(Number(days))
  }

  return (
    <form className="send-contract" onSubmit={submit} noValidate>
      <label className="inline">簽署期限（天）
        <input type="number" min={SIGN_DAYS.min} max={SIGN_DAYS.max} step={1} value={days}
          onChange={(e) => { setError(''); setDays(e.target.value) }} />
      </label>
      <button className="btn primary" disabled={busy}>{busy ? '產生中…' : label}</button>
      <small className="muted">{SIGN_DAYS.min}–{SIGN_DAYS.max} 天，雙方沒有在期限內簽完，合約就會失效。</small>
      {error && <small className="form-error">{error}</small>}
    </form>
  )
}

/** 案件頁的合約區塊；只有發案方與被選定的接案者看得到（openspec: add-contract-signing） */
export default function ContractSection({ job, onChanged }) {
  const [data, setData] = useState(undefined) // undefined＝載入中，null＝沒有權限
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [read, setRead] = useState(false)
  const [signing, setSigning] = useState(false)
  const [result, setResult] = useState(null)
  const textRef = useRef(null)
  const contract = data?.contract

  const load = () => contractsApi.ofJob(job.id).then(setData)
    .catch((e) => (e.status === 403 ? setData(null) : setError(e.message)))
  useEffect(() => { load() }, [job.id]) // eslint-disable-line react-hooks/exhaustive-deps

  // 全文不需捲動就能完整顯示時，視為已讀完；重新送簽的新合約要重新讀過
  useEffect(() => {
    setRead(Boolean(textRef.current && reachedEnd(textRef.current)))
  }, [contract?.id])

  if (data === null) return null
  if (!data) return error ? <section className="card apply-card"><p className="form-error">{error}</p></section> : null
  if (!contract && job.status !== 'IN_PROGRESS') return null

  const update = (next) => {
    setData((d) => ({ ...d, contract: next }))
    setResult(null)
    onChanged?.()
    window.dispatchEvent(new Event(TODOS_CHANGED))
  }

  async function run(fn) {
    setBusy(true)
    setError('')
    try {
      await fn()
    } catch (e) {
      setError(e.errors?.[0]?.message ?? e.message)
    } finally {
      setBusy(false)
    }
  }

  const signatureOf = (role) => contract?.signatures.find((s) => s.role === role)
  const expired = contract?.status === 'EXPIRED'
  const send = (days) => run(async () => update(await contractsApi.create(job.id, days)))
  const isClient = data.myRole === 'CLIENT'
  const signed = Boolean(signatureOf(data.myRole))

  return (
    <section className="card apply-card" id="contract">
      <h3>
        合約簽署 <span className="sim-tag">模擬憑證</span>
        {contract && <span className={`tag${contract.status === 'SIGNED' ? ' open' : expired ? ' rev' : ' sub'}`}>{CONTRACT_STATUS_LABEL[contract.status]}</span>}
      </h3>

      {!contract && (isClient ? (
        <>
          <p className="muted">
            系統會依案件條件與接案者報價產生合約，產生後內容就不能修改。
            {data.required ? '雙方都簽完，才能把款項存入託管。' : '這個案件在簽約功能上線前就已開始，可以不簽約。'}
          </p>
          <SendForm label="產生合約並送簽" busy={busy} onSend={send} />
        </>
      ) : <p className="muted">{data.required ? '等待發案方產生合約。雙方都簽完後，發案方才能存入託管。' : '發案方還沒有產生合約。'}</p>)}

      {contract && (
        <>
          {contract.status === 'PENDING_SIGNATURE' && contract.signDeadline && (
            <p className="contract-pending">簽署期限：{stampTime(contract.signDeadline)}（{remainingText(contract.signDeadline)}），雙方沒有在期限內簽完，合約就會失效。</p>
          )}
          {expired && (
            <div className="contract-expired">
              <p><b>合約已逾期失效</b>：期限為 {stampTime(contract.signDeadline)}，雙方沒有在期限內簽完。
                {isClient ? '重新送簽會產生新的合約，雙方都要重新簽署。' : '請等發案方重新送簽，再簽署新的合約。'}</p>
              {isClient && job.status === 'IN_PROGRESS' && <SendForm label="重新送簽" busy={busy} onSend={send} />}
            </div>
          )}
          <div className="contract-text pre" key={`text-${contract.id}`} ref={textRef} tabIndex={0} role="region" aria-label="合約全文"
            onScroll={(e) => { if (reachedEnd(e.currentTarget)) setRead(true) }}>{contract.content}</div>
          <div className="stamps">
            {SIDES.map(([role, label]) => <Stamp key={role} label={label} signature={signatureOf(role)} />)}
          </div>
          {contract.signedAt && <p className="ok-text small">合約已於 {stampTime(contract.signedAt)} 生效。</p>}
          <div className="row">
            {!signed && !expired && (
              <button type="button" className="btn primary" disabled={!read} onClick={() => setSigning(true)}>用自然人憑證簽署</button>
            )}
            {contract.signatures.length > 0 && (
              <button type="button" className="btn ghost" disabled={busy}
                onClick={() => run(async () => setResult(await contractsApi.verify(contract.id)))}>驗證簽章</button>
            )}
            {!signed && !expired && !read && <span className="muted small">請先把合約全文捲到底，讀完才能簽署。</span>}
            {signed && contract.status === 'PENDING_SIGNATURE' && <span className="muted small">你已簽署，等待{isClient ? '接案者' : '發案方'}簽署。</span>}
          </div>
          {result && <VerifyResult result={result} />}
          {contract.signatures.length > 0 && <TamperDemo key={`demo-${contract.id}`} contract={contract} />}
        </>
      )}
      {error && <p className="form-error">{error}</p>}
      {signing && (
        <SignContractDialog contractId={contract.id} onClose={() => setSigning(false)} onFailed={load}
          onSigned={(next) => { update(next); return next.signatures.find((s) => s.role === data.myRole) }} />
      )}
    </section>
  )
}
