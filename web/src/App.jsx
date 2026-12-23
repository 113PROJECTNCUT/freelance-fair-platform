import { useEffect, useState } from 'react'
import { NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { contractsApi, milestonesApi, walletApi } from './api/client.js'
import { TODOS_CHANGED } from './data/contracts.js'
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
import { useViewMode } from './auth/ViewModeContext.jsx'
import { MODE_LABEL, navVisible, todosFor } from './data/memberCenter.js'

// modes：只在這些檢視模式顯示；沒有 modes 表示兩種模式都顯示；未登入全部顯示（openspec: update-member-center-modes）
const NAV = [
  { to: '/', label: '首頁' },
  { to: '/jobs', label: '找案件', modes: ['FREELANCER'] },
  { to: '/post', label: '刊登案件', modes: ['CLIENT'] },
  { to: '/freelancers', label: '找接案者', modes: ['CLIENT'] },
  { to: '/review', label: '雙向合約健檢' },
  { to: '/milestones', label: '里程碑託管' },
]

/**
 * 頁首的里程碑與合約待辦；登入後一律顯示，只計算目前檢視模式的待辦；換頁時重新取得，切換模式時直接重新過濾
 * （openspec: add-milestones、update-member-center-modes、add-contract-signing）
 */
function ReminderBell({ userId, mode }) {
  const { pathname } = useLocation()
  const [todos, setTodos] = useState([])
  const [contractTodos, setContractTodos] = useState([])
  useEffect(() => {
    let alive = true
    milestonesApi.todos().then((r) => alive && setTodos(r)).catch(() => {})
    const loadContracts = () => contractsApi.todos().then((r) => alive && setContractTodos(r)).catch(() => {})
    loadContracts()
    window.addEventListener(TODOS_CHANGED, loadContracts)
    return () => {
      alive = false
      window.removeEventListener(TODOS_CHANGED, loadContracts)
    }
  }, [pathname, userId])
  const count = todosFor(todos, mode).length + todosFor(contractTodos, mode).length
  const title = count ? `${MODE_LABEL[mode]}有 ${count} 個待辦` : `${MODE_LABEL[mode]}目前沒有待辦`
  return (
    <NavLink to="/account" className={`bell${count ? ' has' : ''}`} title={title} aria-label={`待辦：${title}`}>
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
  const { mode } = useViewMode()
  if (user && mode) {
    return (
      <>
        <NavLink to="/account" className="mode-chip" title="目前的檢視模式，到會員中心切換">{MODE_LABEL[mode]}</NavLink>
        <WalletChip userId={user.id} />
        <ReminderBell userId={user.id} mode={mode} />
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
  const { mode } = useViewMode()
  return (
    <>
      <header className="topbar">
        <div className="wrap topbar-inner">
          <NavLink to="/" className="brand">
            <span className="brand-mark">✓</span> 公平接案平台
          </NavLink>
          <nav>
            {NAV.filter((item) => navVisible(item, mode)).map(({ to, label }) => (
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
