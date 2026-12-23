import { useEffect, useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { applicationsApi, contractsApi, jobsApi, milestonesApi, profileApi } from '../api/client.js'
import { ROLE_LABEL, useAuth } from '../auth/AuthContext.jsx'
import { useViewMode } from '../auth/ViewModeContext.jsx'
import { MODES, MODE_LABEL } from '../data/memberCenter.js'
import ClientView from './account/ClientView.jsx'
import FreelancerView from './account/FreelancerView.jsx'

/** 會員中心：依檢視模式顯示接案者或發案方的內容；資料一次載入，切換不重新呼叫 API（openspec: update-member-center-modes） */
export default function Account() {
  const { user, loading, logout } = useAuth()
  const { mode, setMode } = useViewMode()
  const [profile, setProfile] = useState(null)
  const [myJobs, setMyJobs] = useState(null)
  const [myApps, setMyApps] = useState(null)
  const [invites, setInvites] = useState(null)
  const [todos, setTodos] = useState(null)
  const [contractTodos, setContractTodos] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!user) return
    profileApi.mine().then(setProfile).catch((e) => setError(e.message))
    jobsApi.mine().then(setMyJobs).catch(() => setMyJobs([]))
    applicationsApi.mine().then(setMyApps).catch(() => setMyApps([]))
    applicationsApi.myInvitations().then(setInvites).catch(() => setInvites([]))
    milestonesApi.todos().then(setTodos).catch(() => setTodos([]))
    contractsApi.todos().then(setContractTodos).catch(() => setContractTodos([]))
  }, [user?.id]) // eslint-disable-line react-hooks/exhaustive-deps

  if (loading) return <p className="muted">載入中…</p>
  if (!user) return <Navigate to="/login" replace />

  return (
    <div className="account">
      <h1 className="page-title">會員中心</h1>
      <p className="page-sub">
        {user.email}{user.role === 'ADMIN' && <span className="tag">{ROLE_LABEL.ADMIN}</span>}
        ｜<Link to={`/members/${user.id}`}>查看我的公開檔案 →</Link>
        ｜<button className="linklike" onClick={logout}>登出</button>
      </p>
      <div className="mode-tabs" role="tablist" aria-label="檢視模式">
        {MODES.map((m) => (
          <button key={m} type="button" role="tab" aria-selected={mode === m} onClick={() => setMode(m)}>
            我是{MODE_LABEL[m]}
          </button>
        ))}
      </div>
      {error && <p className="form-error">{error}</p>}
      {mode === 'CLIENT'
        ? <ClientView profile={profile} setProfile={setProfile} jobs={myJobs} todos={todos} contractTodos={contractTodos}
            onJobChanged={(updated) => setMyJobs((list) => list.map((j) => (j.id === updated.id ? updated : j)))} />
        : <FreelancerView profile={profile} setProfile={setProfile} apps={myApps} invites={invites} todos={todos}
            contractTodos={contractTodos} />}
    </div>
  )
}
