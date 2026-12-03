import { Link } from 'react-router-dom'
import { MILESTONE_STATUS_LABEL, dueText, reminderAction } from '../../data/milestones.js'

/** 里程碑到期提醒清單（openspec: add-milestones） */
export default function ReminderList({ items }) {
  if (!items) return <p className="muted">載入中…</p>
  if (!items.length) return <p className="muted">目前沒有 3 天內到期或逾期的里程碑。</p>
  return (
    <ul className="reminder-list">
      {items.map((r) => (
        <li key={r.milestoneId} className={r.kind === 'OVERDUE' ? 'overdue' : 'soon'}>
          <span className={`due-badge ${r.kind.toLowerCase()}`}>{dueText(r.daysLeft, r.status)}</span>
          <div>
            <Link to={`/jobs/${r.jobId}`}><b>{r.title}</b></Link>
            <span className="muted small">　{r.jobTitle}｜{r.dueDate} 到期｜{MILESTONE_STATUS_LABEL[r.status]}</span>
            <div className="small">{reminderAction(r)}</div>
          </div>
        </li>
      ))}
    </ul>
  )
}
