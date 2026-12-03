import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { reviewContract } from '../engine/contractReview.js'
import { LEVEL_LABEL, fromLocal } from '../data/review.js'

// 首頁的示範合約：同一份合約，對接案者與發案方不利的條款不同
const DEMO = [
  '第一條　乙方應配合甲方需求無限次修改，直到甲方滿意為止。',
  '第二條　本案成果之智慧財產權全部歸屬甲方，乙方應負擔一切賠償責任。',
  '第三條　尾款支付時間由甲方視營運情況另行約定。',
  '第四條　網站上線後如有任何問題，乙方不負任何責任。',
  '第五條　乙方應於簽約後 30 日內交付，甲方於交付後 7 日內依驗收清單驗收。',
]

const SIDES = {
  FREELANCER: { label: '我是接案者', worry: '怕做白工、尾款拿不到' },
  CLIENT: { label: '我是發案方', worry: '怕付了錢、成果出問題沒人管' },
}

const FLOW = [
  { title: '刊登案件', desc: '寫清楚預算、驗收標準、修改次數與權利歸屬。', to: '/post', action: '刊登案件' },
  { title: '應徵與選定', desc: '接案者附上報價應徵，發案方看檔案後選定一位。', to: '/jobs', action: '找案件' },
  { title: '合約健檢', desc: '簽約前，雙方各自檢查對自己不利的條款。', to: '/review', action: '審查合約' },
  { title: '里程碑交付', desc: '分期交付、驗收或退回修改，快到期時提醒雙方。', to: '/account', action: '查看我的案件' },
  { title: '結案', desc: '每一期都驗收通過，案件自動結案。' },
]

function ContractDemo() {
  const [side, setSide] = useState('FREELANCER')
  const raw = useMemo(() => reviewContract(DEMO.join('\n')), [])
  const result = fromLocal(raw, side)
  // 每一條對我不利的第一個發現
  const notes = new Map()
  for (const f of result.findings) {
    if (f.againstMe && f.clauseIndex && !notes.has(f.clauseIndex)) notes.set(f.clauseIndex, f)
  }

  return (
    <div className="hd">
      <div className="hd-switch" role="group" aria-label="選擇立場">
        {Object.entries(SIDES).map(([k, s]) => (
          <button key={k} className={side === k ? 'on' : ''} aria-pressed={side === k} onClick={() => setSide(k)}>
            {s.label}
          </button>
        ))}
      </div>
      <div className="hd-sheet">
        <div className="hd-sheet-head">
          <span>網站設計委託合約（草案）</span>
          <span className={`hd-score lv-${result.myRisk.level}`}>
            你的風險 {result.myRisk.score}・{LEVEL_LABEL[result.myRisk.level]}
          </span>
        </div>
        <ol className="hd-clauses">
          {DEMO.map((text, i) => {
            const f = notes.get(i + 1)
            return (
              <li key={i} className={f ? `flag sev-${f.severity}` : ''}>
                <p>{text}</p>
                {f && <span className="hd-note"><b>{f.label}</b>　{f.fix}</span>}
              </li>
            )
          })}
        </ol>
      </div>
      <p className="hd-caption">{SIDES[side].worry}。換個立場，標紅的條款就不一樣。</p>
    </div>
  )
}

export default function Home() {
  return (
    <div className="home">
      <section className="h-hero">
        <div className="h-hero-text">
          <h1>同一份合約，<br />兩種風險</h1>
          <p>接案者在意修改次數和尾款，發案方在意交付品質和保固。我們幫雙方各自標出對自己不利的條款，再用里程碑把交付和驗收講清楚。</p>
          <div className="h-actions">
            <Link to="/review" className="btn primary">審查我的合約</Link>
            <Link to="/jobs" className="btn ghost">找案件</Link>
            <Link to="/post" className="btn ghost">刊登案件</Link>
          </div>
        </div>
        <ContractDemo />
      </section>

      <section className="h-flow">
        <h2>一個案件從刊登到結案</h2>
        <ol>
          {FLOW.map((s, i) => (
            <li key={s.title}>
              <span className="h-dot">{i + 1}</span>
              <h3>{s.title}</h3>
              <p>{s.desc}</p>
              {s.to && <Link to={s.to}>{s.action}</Link>}
            </li>
          ))}
        </ol>
      </section>

      <section className="h-sides">
        <div>
          <h2>對接案者</h2>
          <ul>
            <li>無限修改、驗收標準模糊、尾款沒期限，健檢時直接標出來</li>
            <li>交付後由發案方驗收或寫明原因退回，不會無聲無息被拖著</li>
            <li>里程碑快到期時提醒，不會忘記交付</li>
          </ul>
        </div>
        <div>
          <h2>對發案方</h2>
          <ul>
            <li>不負瑕疵責任、可任意轉包、訂金不退，健檢時直接標出來</li>
            <li>看應徵者的作品集與報價再選人，每一期驗收通過才算完成</li>
            <li>接案者交付後提醒你驗收，逾期也看得到</li>
          </ul>
        </div>
      </section>

      <p className="h-more muted small">
        還在示範階段的功能：<Link to="/freelancers/score-demo">接案者信用評分</Link>、
        <Link to="/milestones">里程碑款項託管</Link>（每期撥款時平台收取 6% 手續費）。
      </p>
    </div>
  )
}
