import { Link } from 'react-router-dom'
import { contractTodoText } from '../../data/contracts.js'
import { countByStatus, todoText } from '../../data/memberCenter.js'

// 會員中心兩種模式共用的元件（openspec: update-member-center-modes）

function scrollToSection(id) {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

/** 一排數字卡片；點擊捲到對應區塊 */
export function SummaryCards({ items }) {
  return (
    <div className="summary-cards">
      {items.map(({ label, value, target, warn, onClick }) => (
        <button key={label} type="button" className={`summary-card${warn && value > 0 ? ' warn' : ''}`}
          onClick={() => { onClick?.(); scrollToSection(target) }}>
          <b>{value ?? '–'}</b>
          <span>{label}</span>
        </button>
      ))}
    </div>
  )
}

/** 狀態篩選按鈕，每個選項附數量 */
export function StatusFilter({ options, list, value, onChange, label }) {
  const counts = countByStatus(list)
  return (
    <div className="status-filter" role="group" aria-label={label}>
      {options.map(([key, text]) => (
        <button key={key} type="button" aria-pressed={value === key} onClick={() => onChange(key)}>
          {text} {counts[key] ?? 0}
        </button>
      ))}
    </div>
  )
}

/** 待送簽與待簽署的合約；沒有時不顯示（openspec: add-contract-signing） */
export function ContractTodoList({ items }) {
  if (!items.length) return null
  return (
    <ul className="reminder-list">
      {items.map((t) => {
        const { badge, action } = contractTodoText(t)
        return (
          <li key={`${t.kind}-${t.jobId}`}>
            <span className={`due-badge ${t.kind.toLowerCase()}`}>{badge}</span>
            <div>
              <Link to={`/jobs/${t.jobId}`}><b>{t.jobTitle}</b></Link>
              <div className="small">{action}</div>
            </div>
          </li>
        )
      })}
    </ul>
  )
}

/** 里程碑待辦清單 */
export function TodoList({ items, emptyText }) {
  if (!items) return <p className="muted">載入中…</p>
  if (!items.length) return <p className="muted">{emptyText}</p>
  return (
    <ul className="reminder-list">
      {items.map((t) => {
        const { badge, action, urgent } = todoText(t)
        return (
          <li key={`${t.myRole}-${t.milestoneId}`}>
            <span className={`due-badge ${t.kind.toLowerCase()}${urgent && t.kind !== 'OVERDUE' ? ' urgent' : ''}`}>{badge}</span>
            <div>
              <Link to={`/jobs/${t.jobId}`}><b>{t.title}</b></Link>
              <span className="muted small">　{t.jobTitle}｜{t.kind === 'AWAITING_APPROVAL' ? `驗收期限 ${t.date}` : `${t.date} 到期`}</span>
              <div className="small">{action}</div>
            </div>
          </li>
        )
      })}
    </ul>
  )
}
