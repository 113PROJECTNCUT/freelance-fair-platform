import { useState } from 'react'
import { Link } from 'react-router-dom'
import { JOB_STATUS_LABEL } from '../../data/applications.js'
import { formatBudget } from '../../data/jobs.js'
import { JOB_FILTERS, clientSummary, filterByStatus, todosFor } from '../../data/memberCenter.js'
import CancelJobDialog from '../job/CancelJobDialog.jsx'
import { DisplayNameForm } from './ProfileForms.jsx'
import { ContractTodoList, StatusFilter, SummaryCards, TodoList } from './Shared.jsx'

/** 會員中心：發案方模式（openspec: update-member-center-modes） */
export default function ClientView({ profile, setProfile, jobs, todos, contractTodos, onJobChanged }) {
  const [jobFilter, setJobFilter] = useState('ALL')
  const [cancelling, setCancelling] = useState(null)
  const mine = todos && todosFor(todos, 'CLIENT')
  const toSign = todosFor(contractTodos, 'CLIENT')
  const count = (mine?.length ?? 0) + toSign.length
  const s = clientSummary(jobs, todos)
  const shownJobs = filterByStatus(jobs, jobFilter)

  return (
    <>
      <SummaryCards items={[
        { label: '招募中的案件', value: jobs && s.openJobs, target: 'cl-jobs', onClick: () => setJobFilter('OPEN') },
        { label: '收到的應徵', value: jobs && s.applications, target: 'cl-jobs', onClick: () => setJobFilter('OPEN') },
        { label: '待驗收', value: todos && s.awaitingApproval, target: 'cl-todos', warn: true },
        { label: '待存入託管', value: todos && s.unfunded, target: 'cl-todos', warn: true },
      ]} />
      <section id="cl-todos" className={`card todo-card${count ? '' : ' quiet'}`}>
        <h3>🔔 發案待辦{count ? `（${count}）` : ''}</h3>
        <ContractTodoList items={toSign} />
        <TodoList items={mine} emptyText="目前沒有待驗收、待託管或快到期的里程碑。" />
      </section>
      <div className="grid two">
        <section className="card">
          <h3>發案方資料</h3>
          {!profile ? <p className="muted">載入中…</p>
            : <DisplayNameForm profile={profile} onSaved={setProfile} />}
        </section>
        <section className="card">
          <h3>要找人嗎？</h3>
          <p className="muted">刊登案件後，接案者就能應徵；也可以到「找接案者」直接邀請。</p>
          <div className="row">
            <Link to="/post" className="btn primary">刊登案件</Link>
            <Link to="/freelancers" className="btn ghost">找接案者</Link>
          </div>
        </section>
      </div>
      <section id="cl-jobs" className="card my-jobs-card">
        <h3>我刊登的案件</h3>
        {!jobs ? <p className="muted">載入中…</p>
          : jobs.length === 0 ? <p className="muted">還沒有刊登案件。<Link to="/post">去刊登 →</Link></p>
          : (
            <>
              <StatusFilter label="依案件狀態篩選" options={JOB_FILTERS} list={jobs} value={jobFilter} onChange={setJobFilter} />
              {shownJobs.length === 0 ? <p className="muted">沒有符合的案件。</p> : (
                <ul className="my-jobs-list">
                  {shownJobs.map((j) => (
                    <li key={j.id}>
                      <Link to={`/jobs/${j.id}`}>{j.title}</Link>
                      <span className="job-row-meta">
                        <span className="muted small">{formatBudget(j.budgetMin, j.budgetMax)}｜
                          <span className={j.status === 'CANCELLED' ? 'error-text' : ''}>{JOB_STATUS_LABEL[j.status] ?? j.status}</span>｜應徵 {j.applicationCount ?? 0} 人</span>
                        {j.status === 'OPEN' && (
                          <button type="button" className="btn link-danger" onClick={() => setCancelling(j)}>取消案件</button>
                        )}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </>
          )}
      </section>
      {cancelling && (
        <CancelJobDialog job={cancelling} onClose={() => setCancelling(null)}
          onCancelled={(updated) => { setCancelling(null); onJobChanged(updated) }} />
      )}
    </>
  )
}
