import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { jobsApi } from '../api/client.js'
import { useBackendStatus } from '../auth/BackendNotice.jsx'
import { JOB_STATUS_LABEL } from '../data/applications.js'
import { CATEGORY_LABEL, IP_LABEL, SAMPLE_JOBS, formatBudget } from '../data/jobs.js'
import ApplySection from './job/ApplySection.jsx'
import MilestoneSection from './job/MilestoneSection.jsx'
import { useAuth } from '../auth/AuthContext.jsx'

export default function JobDetail() {
  const { id } = useParams()
  const backend = useBackendStatus()
  const { user } = useAuth()
  const [job, setJob] = useState(null)
  const [error, setError] = useState('')

  const isDemo = backend === 'down' || String(id).startsWith('demo-')

  useEffect(() => {
    if (backend === 'checking') return
    if (isDemo) {
      const found = SAMPLE_JOBS.find((j) => j.id === id)
      if (found) setJob(found)
      else setError('找不到這個案件')
      return
    }
    jobsApi.get(id).then(setJob).catch((e) => setError(e.message))
  }, [backend, id, isDemo])

  /** 應徵或選定後重新取得案件（狀態、應徵人數會變） */
  const reloadJob = () => jobsApi.get(id).then(setJob).catch(() => {})

  if (error) return <div className="card"><p>{error}</p><Link to="/jobs">← 回案件列表</Link></div>
  if (!job) return <p className="muted">載入中…</p>

  return (
    <>
      <Link to="/jobs" className="muted small">← 回案件列表</Link>
      <h1 className="page-title">{job.title}</h1>
      <p className="page-sub">
        <span className={`tag${job.status === 'OPEN' ? ' open' : ''}`}>{JOB_STATUS_LABEL[job.status] ?? job.status}</span>
        <span className="tag">{CATEGORY_LABEL[job.category]}</span> 發案方：{job.client.id ? <Link to={`/members/${job.client.id}`}>{job.client.displayName}</Link> : job.client.displayName}
        ｜刊登於 {new Date(job.createdAt).toLocaleDateString('zh-TW')}
      </p>
      <div className="grid two">
        <section className="card">
          <h3>需求描述</h3>
          <p className="pre">{job.description}</p>
          <h3>驗收標準</h3>
          <ol className="checklist">
            {job.acceptanceCriteria.map((c, i) => (
              <li key={i}><span className="box">☐</span><span className="txt">{c}</span></li>
            ))}
          </ol>
        </section>
        <section className="card">
          <h3>交易條件</h3>
          <dl className="kv">
            <dt>預算</dt><dd><b>{formatBudget(job.budgetMin, job.budgetMax)}</b></dd>
            <dt>截止日</dt><dd>{job.deadline}</dd>
            <dt>修改次數</dt><dd>免費修改 {job.revisionLimit} 次，超過另計</dd>
            <dt>權利歸屬</dt><dd>{IP_LABEL[job.ipOwnership]}</dd>
            <dt>作品集</dt><dd>{job.portfolioAllowed ? '接案者可放入作品集' : '不可公開展示'}</dd>
            {job.applicationCount != null && <><dt>應徵人數</dt><dd>{job.applicationCount} 人</dd></>}
          </dl>
          <p className="muted small">應徵或簽約前，可先用「雙向合約健檢」檢查合約草案。</p>
          <Link to={isDemo ? "/review" : `/review?jobId=${job.id}`} className="btn ghost">合約健檢 →</Link>
        </section>
      </div>
      {!isDemo && user && job.status !== 'OPEN' && <MilestoneSection jobId={job.id} onChanged={reloadJob} />}
      <ApplySection job={job} demo={isDemo} onChanged={reloadJob} />
    </>
  )
}
