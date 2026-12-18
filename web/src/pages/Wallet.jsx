import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { walletApi } from '../api/client.js'
import { useAuth } from '../auth/AuthContext.jsx'
import { useBackendStatus } from '../auth/BackendNotice.jsx'
import { FEE_PERCENT, TX_TYPE_LABEL, ntd, topupError } from '../data/wallet.js'

const PRESETS = [1000, 10000, 50000]

/** 我的錢包：餘額、模擬儲值、收支紀錄（openspec: add-wallet-and-milestone-escrow） */
export default function Wallet() {
  const { user, loading } = useAuth()
  const backend = useBackendStatus()
  const [wallet, setWallet] = useState(null)
  const [amount, setAmount] = useState('')
  const [error, setError] = useState('')
  const [done, setDone] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!user || backend !== 'up') return
    walletApi.get().then(setWallet).catch((e) => setError(e.message))
  }, [user, backend])

  async function topup(e) {
    e.preventDefault()
    const msg = topupError(amount)
    setError(msg)
    setDone('')
    if (msg) return
    setBusy(true)
    try {
      setWallet(await walletApi.topup(Number(amount)))
      setDone(`已儲值 ${ntd(Number(amount))}`)
      setAmount('')
    } catch (err) {
      setError(err.errors?.[0]?.message ?? err.message)
    } finally {
      setBusy(false)
    }
  }

  if (backend === 'down') return <p className="notice warn">錢包需要連線後端，請在雲端版網站登入後使用。</p>
  if (loading || backend === 'checking') return <p className="muted">載入中…</p>
  if (!user) return <p className="notice"><Link to="/login">登入</Link>後即可使用錢包。</p>

  return (
    <>
      <h1 className="page-title">我的錢包</h1>
      <p className="page-sub">發案方把每期款項存入託管，接案者交付、發案方驗收通過後撥款，平台收取 {FEE_PERCENT}% 手續費。接案者交付後，發案方要在該期的驗收期內（預設 7 天，可設 3–14 天）驗收或退回，逾期會自動驗收撥款。</p>

      <div className="wallet-top">
        <section className="wallet-balance">
          <span>可用餘額</span>
          <strong>{wallet ? ntd(wallet.balance) : '—'}</strong>
          {wallet?.heldAmount > 0 && <small>另有 {ntd(wallet.heldAmount)} 託管中（你發案的里程碑）</small>}
        </section>

        <form className="card wallet-topup" onSubmit={topup} noValidate>
          <h3>儲值</h3>
          <p className="muted small">模擬儲值，不會實際扣款。單次最多 NT$ 100,000。</p>
          <div className="row">
            {PRESETS.map((p) => (
              <button type="button" key={p} className="btn ghost small" onClick={() => { setAmount(String(p)); setError('') }}>
                {ntd(p)}
              </button>
            ))}
          </div>
          <div className="row">
            <input type="number" min={1} max={100000} step={1} value={amount} placeholder="自訂金額"
              onChange={(e) => setAmount(e.target.value)} aria-label="儲值金額" />
            <button className="btn primary" disabled={busy}>{busy ? '儲值中…' : '儲值'}</button>
          </div>
          {error && <p className="form-error">{error}</p>}
          {done && <p className="ok-text">✓ {done}</p>}
        </form>
      </div>

      <section className="card">
        <h3>收支紀錄</h3>
        {!wallet ? <p className="muted">載入中…</p>
          : wallet.transactions.length === 0 ? <p className="muted">還沒有紀錄。發案方先儲值，再到案件頁把里程碑存入託管。</p>
          : (
            <table className="tx-list">
              <thead><tr><th>時間</th><th>類型</th><th>說明</th><th className="num">金額</th><th className="num">餘額</th></tr></thead>
              <tbody>
                {wallet.transactions.map((t) => (
                  <tr key={t.id}>
                    <td className="muted">{new Date(t.createdAt).toLocaleString('zh-TW', { dateStyle: 'short', timeStyle: 'short' })}</td>
                    <td><span className={`tx-type ${t.type.toLowerCase()}`}>{TX_TYPE_LABEL[t.type] ?? t.type}</span></td>
                    <td>{t.description}</td>
                    <td className={`num ${t.amount > 0 ? 'in' : 'out'}`}>{ntd(t.amount, { signed: true })}</td>
                    <td className="num muted">{ntd(t.balanceAfter)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
      </section>
    </>
  )
}
