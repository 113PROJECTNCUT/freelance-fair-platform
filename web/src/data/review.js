// 合約審查結果的「立場」呈現；後端 API 與瀏覽器版示範共用同一個結果格式
// openspec: add-contract-review-api

export const PERSPECTIVE_LABEL = { FREELANCER: '接案者', CLIENT: '發案方' }
export const AGAINST_LABEL = { FREELANCER: '對接案者不利', CLIENT: '對發案方不利', BOTH: '雙方皆不利' }
export const LEVEL_LABEL = { high: '高風險', medium: '中風險', low: '低風險', safe: '安全' }
export const REVIEW_TEXT_LIMITS = { min: 20, max: 10000 }

const SIDE = { freelancer: 'FREELANCER', client: 'CLIENT', both: 'BOTH' }

const isAgainst = (against, side) => against === side || against === 'BOTH'

function level(score) {
  if (score >= 60) return 'high'
  if (score >= 30) return 'medium'
  return 'safe'
}

/** 對我不利優先 → 高風險優先 → 條款順序（缺漏放最後）；與後端 ReviewService 相同 */
export function sortFindings(findings) {
  return [...findings].sort((a, b) =>
    (b.againstMe - a.againstMe)
    || ((b.severity === 'high') - (a.severity === 'high'))
    || ((a.clauseIndex ?? Infinity) - (b.clauseIndex ?? Infinity)))
}

/** 與後端模板相同的白話摘要 */
export function summaryText(perspective, sorted) {
  const who = PERSPECTIVE_LABEL[perspective]
  const mine = sorted.filter((f) => f.againstMe)
  if (!mine.length) return `以${who}立場，這份合約沒有發現明顯對你不利的條款；仍建議逐條確認雙方的權利義務。`
  const high = mine.filter((f) => f.severity === 'high').length
  const top = [...new Set(mine.map((f) => f.label))].slice(0, 3)
  return `以${who}立場，這份合約有 ${mine.length} 項對你不利（其中 ${high} 項高風險），最需要注意：${top.join('、')}。`
}

/** 把瀏覽器版引擎（reviewContract）的結果轉成與 API 相同的立場格式 */
export function fromLocal(result, perspective) {
  const other = perspective === 'FREELANCER' ? 'CLIENT' : 'FREELANCER'
  const flat = [
    ...result.clauses.flatMap((c) => c.findings.map((f) => ({ ...f, clauseIndex: c.index, clauseText: c.text }))),
    ...result.missing.map((f) => ({ ...f, clauseIndex: null, clauseText: null })),
  ].map(({ id, against, ...f }) => {
    const side = SIDE[against]
    return { ...f, ruleId: id, against: side, conflictWith: f.conflictWith ?? null, againstMe: isAgainst(side, perspective) }
  })
  const findings = sortFindings(flat)
  const score = (side) => (side === 'FREELANCER' ? result.summary.freelancer.score : result.summary.client.score)
  const risk = (side) => ({ score: score(side), level: level(score(side)), count: flat.filter((f) => isAgainst(f.against, side)).length })
  return {
    id: null,
    perspective,
    job: null,
    myRisk: risk(perspective),
    otherRisk: risk(other),
    clauseCount: result.summary.clauseCount,
    findings,
    summary: summaryText(perspective, findings),
    engine: result.engine,
    disclaimer: result.disclaimer,
  }
}

/** 從上傳的檔案擷取純文字：.txt 直接讀，.docx 用 mammoth（需要時才載入） */
export async function extractText(file) {
  const name = file.name.toLowerCase()
  if (name.endsWith('.txt')) return file.text()
  if (name.endsWith('.docx')) {
    const mammoth = await import('mammoth/mammoth.browser.js')
    const { value } = await mammoth.extractRawText({ arrayBuffer: await file.arrayBuffer() })
    return value
  }
  throw new Error('只支援 .txt 或 .docx 檔案')
}
