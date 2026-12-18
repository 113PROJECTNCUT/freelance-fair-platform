import { useEffect, useState } from 'react'
import { jobsApi } from '../../api/client.js'
import { CANCEL_REASON_MAX, validateCancelReason } from '../../data/applications.js'

/** 取消案件的確認視窗；確認後才送出（openspec: add-job-cancellation） */
export default function CancelJobDialog({ job, onClose, onCancelled }) {
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    const onKey = (e) => { if (e.key === 'Escape' && !busy) onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [busy, onClose])

  async function confirm() {
    const err = validateCancelReason(reason)
    if (err) return setError(err)
    setBusy(true)
    try {
      const updated = await jobsApi.cancel(job.id, reason.trim() || undefined)
      onCancelled(updated)
    } catch (e) {
      setError(e.errors?.[0]?.message ?? e.message)
      setBusy(false)
    }
  }

  return (
    <div className="modal-backdrop" onClick={() => !busy && onClose()}>
      <div className="modal card" role="dialog" aria-modal="true" aria-labelledby="cancel-job-title" onClick={(e) => e.stopPropagation()}>
        <h3 id="cancel-job-title">取消案件「{job.title}」？</h3>
        <ul className="small modal-notes">
          <li>取消後<b>不能復原</b>，也不能重新上架；需要的話請重新刊登。</li>
          <li>案件會從「找案件」移除，不能再應徵或邀請。</li>
          <li>已應徵的人會在「我的應徵」看到「案件已取消」{job.applicationCount ? `（目前 ${job.applicationCount} 人）` : ''}。</li>
        </ul>
        <label>取消原因（選填，應徵者看得到）
          <textarea className="short" value={reason} maxLength={CANCEL_REASON_MAX + 50} autoFocus
            onChange={(e) => { setError(''); setReason(e.target.value) }} placeholder="例如：需求改變、已找到合作對象" />
          <small className="muted">{reason.trim().length} / {CANCEL_REASON_MAX}</small>
        </label>
        {error && <p className="form-error">{error}</p>}
        <div className="row">
          <button type="button" className="btn danger" disabled={busy} onClick={confirm}>{busy ? '取消中…' : '確定取消案件'}</button>
          <button type="button" className="btn ghost" disabled={busy} onClick={onClose}>返回</button>
        </div>
      </div>
    </div>
  )
}
