import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { milestonesApi } from '../../api/client.js'
import { ACCEPTANCE_DAYS, MILESTONE_STATUS_LABEL, dueText, todayInTaipei, validateMilestone } from '../../data/milestones.js'
import { ESCROW_LABEL, FEE_PERCENT, feeOf, ntd, taipeiDateTime } from '../../data/wallet.js'

const STATUS_TAG = { PENDING: '', SUBMITTED: ' sub', REVISION: ' rev', APPROVED: ' open' }

function errorsOf(err) {
  const fe = {}
  for (const { field, message } of err.errors ?? []) fe[field] = message
  if (!Object.keys(fe).length) fe.form = err.message
  return fe
}

function AddForm({ jobId, onAdded }) {
  const empty = { title: '', amount: '', dueDate: '', acceptanceDays: String(ACCEPTANCE_DAYS.default) }
  const [form, setForm] = useState(empty)
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    const fe = validateMilestone(form)
    setErrors(fe)
    if (Object.keys(fe).length) return
    setBusy(true)
    try {
      await milestonesApi.create(jobId, {
        title: form.title.trim(),
        amount: Number(form.amount),
        dueDate: form.dueDate,
        acceptanceDays: form.acceptanceDays === '' ? undefined : Number(form.acceptanceDays),
      })
      setForm(empty)
      onAdded()
    } catch (err) {
      setErrors(errorsOf(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="ms-add" onSubmit={submit} noValidate>
      <h4>新增里程碑</h4>
      <div className="row">
        <label>名稱
          <input value={form.title} onChange={set('title')} maxLength={50} placeholder="例如：設計稿確認" />
          {errors.title && <small className="form-error">{errors.title}</small>}
        </label>
        <label>金額（NT$）
          <input type="number" min={1} step={1} value={form.amount} onChange={set('amount')} />
          {errors.amount && <small className="form-error">{errors.amount}</small>}
        </label>
        <label>到期日
          <input type="date" min={todayInTaipei()} value={form.dueDate} onChange={set('dueDate')} />
          {errors.dueDate && <small className="form-error">{errors.dueDate}</small>}
        </label>
        <label>驗收期（天）
          <input type="number" min={ACCEPTANCE_DAYS.min} max={ACCEPTANCE_DAYS.max} step={1} value={form.acceptanceDays}
            onChange={set('acceptanceDays')} />
          <small className="muted">交付後幾天內要驗收，逾期自動驗收（3–14 天）</small>
          {errors.acceptanceDays && <small className="form-error">{errors.acceptanceDays}</small>}
        </label>
      </div>
      {errors.form && <p className="form-error">{errors.form}</p>}
      <button className="btn primary small" disabled={busy}>{busy ? '新增中…' : '新增'}</button>
    </form>
  )
}

/** 一個里程碑的操作：接案者交付；發案方驗收／退回／刪除 */
function Actions({ m, role, contractPending, onDone }) {
  const [mode, setMode] = useState(null) // 'submit' | 'reject'
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function run(fn) {
    setBusy(true)
    setError('')
    try {
      await fn()
      setMode(null)
      setText('')
      onDone()
    } catch (err) {
      setError(err.errors?.[0]?.message ?? err.message)
    } finally {
      setBusy(false)
    }
  }

  const held = m.escrowStatus === 'HELD'
  const waiting = m.status === 'PENDING' || m.status === 'REVISION'
  const canSubmit = role === 'FREELANCER' && waiting && held
  const canFund = role === 'CLIENT' && m.status !== 'APPROVED' && m.escrowStatus === 'UNFUNDED'
  const canReview = role === 'CLIENT' && m.status === 'SUBMITTED'
  const canDelete = role === 'CLIENT' && m.status === 'PENDING'
  const insufficient = error.includes('餘額不足')

  if (mode) {
    return (
      <div className="ms-inline">
        <input value={text} onChange={(e) => setText(e.target.value)} maxLength={mode === 'submit' ? 500 : 200}
          placeholder={mode === 'submit' ? '交付說明（選填），例如檔案連結' : '退回原因（必填）'} autoFocus />
        <button className="btn primary small" disabled={busy || (mode === 'reject' && !text.trim())}
          onClick={() => run(() => (mode === 'submit' ? milestonesApi.submit(m.id, text) : milestonesApi.reject(m.id, text)))}>
          {mode === 'submit' ? '確定交付' : '確定退回'}
        </button>
        <button className="btn ghost small" disabled={busy} onClick={() => { setMode(null); setText('') }}>取消</button>
        {error && <small className="form-error">{error}</small>}
      </div>
    )
  }
  return (
    <div className="ms-actions">
      {canFund && (
        <button className="btn primary small" disabled={busy || contractPending}
          title={contractPending ? '雙方簽完合約後才能存入託管' : `從你的錢包扣 ${ntd(m.amount)}，驗收通過後才撥給接案者`}
          onClick={() => run(() => milestonesApi.fund(m.id))}>存入託管</button>
      )}
      {role === 'FREELANCER' && waiting && !held && <span className="muted small">等發案方存入託管後才能交付</span>}
      {canSubmit && <button className="btn primary small" onClick={() => setMode('submit')}>{m.status === 'REVISION' ? '重新交付' : '交付'}</button>}
      {canReview && <button className="btn primary small" disabled={busy} onClick={() => run(() => milestonesApi.approve(m.id))}>驗收通過</button>}
      {canReview && <button className="btn ghost small" onClick={() => setMode('reject')}>退回修改</button>}
      {canDelete && <button className="linklike small" disabled={busy} onClick={() => run(() => milestonesApi.remove(m.id))}>刪除</button>}
      {error && <small className="form-error">{error}{insufficient && <> <Link to="/wallet">去儲值</Link></>}</small>}
    </div>
  )
}

/** 託管狀態與撥款明細 */
function EscrowCell({ m }) {
  const cls = { UNFUNDED: '', HELD: ' held', RELEASED: ' open', REFUNDED: '' }[m.escrowStatus] ?? ''
  return (
    <>
      <span className={`tag${cls}`}>{ESCROW_LABEL[m.escrowStatus] ?? m.escrowStatus}</span>
      {m.escrowStatus === 'RELEASED' && (
        <div className="muted small">接案者實收 {ntd(m.payoutAmount)}<br />手續費 {ntd(m.platformFee)}</div>
      )}
      {m.escrowStatus === 'HELD' && m.status !== 'APPROVED' && (
        <div className="muted small">驗收後撥 {ntd(m.amount - feeOf(m.amount))}</div>
      )}
    </>
  )
}

/** 案件詳情頁的里程碑區塊；只有發案方與被選定的接案者看得到（openspec: add-milestones） */
export default function MilestoneSection({ jobId, contractVersion, onChanged }) {
  const [data, setData] = useState(undefined) // undefined＝載入中，null＝沒有權限
  const [error, setError] = useState('')

  const load = () => milestonesApi.list(jobId)
    .then(setData)
    .catch((e) => (e.status === 403 ? setData(null) : setError(e.message)))
  useEffect(() => { load() }, [jobId, contractVersion]) // eslint-disable-line react-hooks/exhaustive-deps

  const refresh = () => { load(); onChanged?.() }

  if (data === null) return null
  if (error) return <section className="card apply-card"><p className="form-error">{error}</p></section>
  if (!data) return null

  const { myRole, milestones, totalAmount, approvedAmount, client, freelancer, jobStatus, contractPending } = data
  return (
    <section className="card apply-card">
      <h3>里程碑</h3>
      <p className="muted small">
        發案方：{client.displayName}　接案者：{freelancer?.displayName ?? '—'}　你是<b>{myRole === 'CLIENT' ? '發案方' : '接案者'}</b>
        {jobStatus === 'CLOSED' && <span className="ok-text">　✓ 全部驗收完成，案件已結案</span>}
      </p>
      {contractPending && <p className="contract-pending">雙方簽完合約後才能存入託管{myRole === 'CLIENT' ? '；現在可以先規劃各期里程碑' : ''}。</p>}
      {milestones.length === 0 ? (
        <p className="muted">{myRole === 'CLIENT' ? '還沒有里程碑，請在下方新增各期的交付項目與到期日。' : '發案方還沒有設定里程碑。'}</p>
      ) : (
        <table className="ms-list">
          <thead><tr><th>名稱</th><th>金額</th><th>到期日</th><th>狀態</th><th>託管</th><th /></tr></thead>
          <tbody>
            {milestones.map((m) => (
              <tr key={m.id} className={m.dueState ? `due-${m.dueState.toLowerCase()}` : ''}>
                <td>
                  <b>{m.title}</b>
                  {m.submissionNote && <div className="muted small">交付說明：{m.submissionNote}</div>}
                  {m.status === 'REVISION' && m.revisionReason && <div className="form-error">退回原因：{m.revisionReason}</div>}
                </td>
                <td>NT$ {m.amount.toLocaleString()}</td>
                <td>
                  {m.dueDate}
                  {dueText(m.daysLeft, m.status) && <div className={`due-badge ${m.dueState ? m.dueState.toLowerCase() : ''}`}>{dueText(m.daysLeft, m.status)}</div>}
                </td>
                <td>
                  <span className={`tag${STATUS_TAG[m.status]}`}>{MILESTONE_STATUS_LABEL[m.status]}</span>
                  {m.autoApproved && <div className="muted small">逾期自動驗收</div>}
                  {m.status !== 'APPROVED' && m.status !== 'SUBMITTED' && <div className="muted small">驗收期 {m.acceptanceDays ?? ACCEPTANCE_DAYS.default} 天</div>}
                  {m.status === 'SUBMITTED' && m.autoApproveAt && (
                    <div className="small auto-note">發案方需於 {taipeiDateTime(m.autoApproveAt)} 前驗收，逾期自動驗收</div>
                  )}
                </td>
                <td><EscrowCell m={m} /></td>
                <td><Actions m={m} role={myRole} contractPending={contractPending} onDone={refresh} /></td>
              </tr>
            ))}
          </tbody>
          <tfoot>
            <tr><td colSpan={6} className="muted small">
              合計 {ntd(totalAmount)}，已驗收 {ntd(approvedAmount)}，託管中 {ntd(milestones.filter((x) => x.escrowStatus === 'HELD').reduce((a, x) => a + x.amount, 0))}。
              撥款時平台收取 {FEE_PERCENT}% 手續費。
            </td></tr>
          </tfoot>
        </table>
      )}
      {myRole === 'CLIENT' && jobStatus === 'IN_PROGRESS' && <AddForm jobId={jobId} onAdded={refresh} />}
    </section>
  )
}
