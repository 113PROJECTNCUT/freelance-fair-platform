import { useEffect, useState } from 'react'
import { NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { milestonesApi, walletApi } from './api/client.js'
import { ntd } from './data/wallet.js'
import Home from './pages/Home.jsx'
import Review from './pages/Review.jsx'
import PostJob from './pages/PostJob.jsx'
import Freelancers from './pages/Freelancers.jsx'
import ScoreDemo from './pages/ScoreDemo.jsx'
import MemberProfile from './pages/MemberProfile.jsx'
import Milestones from './pages/Milestones.jsx'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import Account from './pages/Account.jsx'
import Jobs from './pages/Jobs.jsx'
import JobDetail from './pages/JobDetail.jsx'
import Wallet from './pages/Wallet.jsx'
import { ROLE_LABEL, useAuth } from './auth/AuthContext.jsx'

const NAV = [
  ['/', '首頁'],
  ['/jobs', '找案件'],
  ['/post', '刊登案件'],
  ['/freelancers', '找接案者'],
  ['/review', '雙向合約健檢'],
  ['/milestones', '里程碑託管'],
]

/** 頁首的里程碑提醒；登入後一律顯示，有提醒時加上數量；換頁時重新取得（openspec: add-milestones） */
function ReminderBell({ userId }) {
  const { pathname } = useLocation()
  const [count, setCount] = useState(0)
  useEffect(() => {
    let alive = true
    milestonesApi.reminders().then((r) => alive && setCount(r.length)).catch(() => {})
    return () => { alive = false }
  }, [pathname, userId])
  const title = count ? `${count} 個里程碑快到期或已逾期` : '目前沒有快到期的里程碑'
  return (
    <NavLink to="/account" className={`bell${count ? ' has' : ''}`} title={title} aria-label={`里程碑提醒：${title}`}>
      🔔{count > 0 && <span className="bell-count">{count}</span>}
    </NavLink>
  )
}

/** 頁首錢包餘額；換頁時重新取得（openspec: add-wallet-and-milestone-escrow） */
function WalletChip({ userId }) {
  const { pathname } = useLocation()
  const [balance, setBalance] = useState(null)
  useEffect(() => {
    let alive = true
    walletApi.get().then((w) => alive && setBalance(w.balance)).catch(() => {})
    return () => { alive = false }
  }, [pathname, userId])
  if (balance == null) return null
  return (
    <NavLink to="/wallet" className="wallet-chip" title="我的錢包">{ntd(balance)}</NavLink>
  )
}

function UserMenu() {
  const { user } = useAuth()
  if (user) {
    return (
      <>
        <WalletChip userId={user.id} />
        <ReminderBell userId={user.id} />
        <NavLink to="/account" className="user-chip" title="我的帳號">
          {user.displayName}{user.role === 'ADMIN' && <small>{ROLE_LABEL.ADMIN}</small>}
        </NavLink>
      </>
    )
  }
  return (
    <NavLink to="/login" className={({ isActive }) => `login-link${isActive ? ' active' : ''}`}>
      登入／註冊
    </NavLink>
  )
}

export default function App() {
  return (
    <>
      <header className="topbar">
        <div className="wrap topbar-inner">
          <NavLink to="/" className="brand">
            <span className="brand-mark">✓</span> 公平接案平台
          </NavLink>
          <nav>
            {NAV.map(([to, label]) => (
              <NavLink key={to} to={to} end={to === '/'} className={({ isActive }) => (isActive ? 'active' : '')}>
                {label}
              </NavLink>
            ))}
          </nav>
          <UserMenu />
        </div>
      </header>
      <main className="wrap">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/jobs" element={<Jobs />} />
          <Route path="/jobs/:id" element={<JobDetail />} />
          <Route path="/post" element={<PostJob />} />
          <Route path="/freelancers" element={<Freelancers />} />
          <Route path="/freelancers/score-demo" element={<ScoreDemo />} />
          <Route path="/members/:id" element={<MemberProfile />} />
          <Route path="/review" element={<Review />} />
          <Route path="/milestones" element={<Milestones />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/account" element={<Account />} />
          <Route path="/wallet" element={<Wallet />} />
          <Route path="*" element={<Home />} />
        </Routes>
      </main>
      <footer className="footer wrap">
        勤益科大 資管系 專題｜具 AI 智慧合約風險審查之自由接案媒合平台｜指導老師：廖文忠 老師｜組員：方瑞鈞、王宏哲、洪翊盛
      </footer>
    </>
  )
}
