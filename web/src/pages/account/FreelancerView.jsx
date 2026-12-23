import { useState } from 'react'
import { Link } from 'react-router-dom'
import { APPLICATION_STATUS_LABEL, JOB_STATUS_LABEL } from '../../data/applications.js'
import { APPLICATION_FILTERS, filterByStatus, freelancerSummary, todosFor } from '../../data/memberCenter.js'
import { Portfolio, ProfileForm } from './ProfileForms.jsx'
import { ContractTodoList, StatusFilter, SummaryCards, TodoList } from './Shared.jsx'

/** 會員中心：接案者模式（openspec: update-member-center-modes） */
export default function FreelancerView({ profile, setProfile, apps, invites, todos, contractTodos }) {
  const [appFilter, setAppFilter] = useState('ALL')
  const mine = todos && todosFor(todos, 'FREELANCER')
  const toSign = todosFor(contractTodos, 'FREELANCER')
  const count = (mine?.length ?? 0) + toSign.length
  const s = freelancerSummary(apps, invites, todos)
  const shownApps = filterByStatus(apps, appFilter)

  return (
    <>
      <SummaryCards items={[
        { label: '待審的應徵', value: apps && s.pendingApplications, target: 'fl-apps', onClick: () => setAppFilter('PENDING') },
        { label: '未回覆的邀請', value: invites && s.unansweredInvites, target: 'fl-invites' },
        { label: '待交付的里程碑', value: todos && s.toDeliver, target: 'fl-todos', warn: true },
      ]} />
      <section id="fl-todos" className={`card todo-card${count ? '' : ' quiet'}`}>
        <h3>🔔 接案待辦{count ? `（${count}）` : ''}</h3>
        <ContractTodoList items={toSign} />
        <TodoList items={mine} emptyText="目前沒有 3 天內到期或逾期、需要你交付的里程碑。" />
      </section>
      {!profile ? <p className="muted">載入中…</p> : (
        <div className="grid two">
          <section className="card">
            <h3>基本資料</h3>
            <ProfileForm profile={profile} onSaved={setProfile} />
          </section>
          <section className="card">
            <h3>作品集</h3>
            <Portfolio items={profile.portfolio} onChange={(portfolio) => setProfile({ ...profile, portfolio })} />
          </section>
        </div>
      )}
      <div className="grid two my-jobs-card">
        <section id="fl-apps" className="card">
          <h3>我的應徵</h3>
          {!apps ? <p className="muted">載入中…</p>
            : apps.length === 0 ? <p className="muted">還沒有應徵案件。<Link to="/jobs">去找案件 →</Link></p>
            : (
              <>
                <StatusFilter label="依應徵狀態篩選" options={APPLICATION_FILTERS} list={apps} value={appFilter} onChange={setAppFilter} />
                {shownApps.length === 0 ? <p className="muted">沒有符合的應徵。</p> : (
                  <ul className="my-jobs-list">
                    {shownApps.map((a) => (
                      <li key={a.id}>
                        <Link to={`/jobs/${a.jobId}`}>{a.jobTitle}</Link>
                        <span className="muted small">報價 NT$ {a.quotedPrice.toLocaleString()}｜
                          <b className={a.status === 'ACCEPTED' ? 'ok-text' : ''}>{APPLICATION_STATUS_LABEL[a.status] ?? a.status}</b></span>
                      </li>
                    ))}
                  </ul>
                )}
              </>
            )}
        </section>
        <section id="fl-invites" className="card">
          <h3>收到的邀請</h3>
          {!invites ? <p className="muted">載入中…</p>
            : invites.length === 0 ? <p className="muted">還沒有收到邀請。打開「開放接案」，發案方就能在找接案者看到你。</p>
            : (
              <ul className="my-jobs-list">
                {invites.map((i) => (
                  <li key={i.id}>
                    <div>
                      <Link to={`/jobs/${i.jobId}`}>{i.jobTitle}</Link>
                      <span className="muted small">　來自 {i.client.displayName}</span>
                      {i.message && <p className="muted small">「{i.message}」</p>}
                    </div>
                    <span className="small">
                      {i.applied ? <span className="ok-text">已應徵</span>
                        : i.jobStatus === 'OPEN' ? <Link to={`/jobs/${i.jobId}`}>去應徵 →</Link>
                        : <span className="muted">{JOB_STATUS_LABEL[i.jobStatus] ?? i.jobStatus}</span>}
                    </span>
                  </li>
                ))}
              </ul>
            )}
        </section>
      </div>
    </>
  )
}
