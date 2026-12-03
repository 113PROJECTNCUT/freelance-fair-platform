import { describe, expect, it } from 'vitest'
import { reviewContract, SAMPLE_CONTRACT, SAMPLE_FAIR } from '../engine/contractReview.js'
import { extractText, fromLocal } from './review.js'

const RISKY = '第一條 乙方應配合甲方需求無限次修改。\n第二條 智慧財產權全部歸屬甲方，乙方應負擔一切賠償責任。\n第三條 尾款支付時間由甲方另行約定。'

describe('依立場呈現不同風險（與後端 spec 相同情境）', () => {
  it('同一份合約，接案者與發案方的風險不同', () => {
    const raw = reviewContract(RISKY)
    const f = fromLocal(raw, 'FREELANCER')
    const c = fromLocal(raw, 'CLIENT')
    expect(f.myRisk.level).toBe('high')
    expect(c.myRisk.score).toBeLessThan(f.myRisk.score)
    expect(f.otherRisk.score).toBe(c.myRisk.score)
    expect(c.otherRisk.score).toBe(f.myRisk.score)
  })

  it('對我不利的條款排在前面', () => {
    const r = fromLocal(reviewContract('第一條 網站上線後如有任何問題，乙方不負任何責任。\n第二條 乙方應配合甲方需求無限次修改。'), 'CLIENT')
    expect(r.findings[0].ruleId).toBe('no-warranty')
    expect(r.findings[0].againstMe).toBe(true)
    expect(r.findings.find((x) => x.ruleId === 'unlimited-revision').againstMe).toBe(false)
  })

  it('摘要提到立場與最需要注意的項目', () => {
    const r = fromLocal(reviewContract(RISKY), 'FREELANCER')
    expect(r.summary).toContain('接案者')
    expect(r.summary).toContain('無限修改')
  })

  it('公平合約雙方皆安全', () => {
    const r = fromLocal(reviewContract(SAMPLE_FAIR), 'CLIENT')
    expect(r.myRisk.level).toBe('safe')
    expect(r.otherRisk.level).toBe('safe')
    expect(r.summary).toContain('沒有發現明顯對你不利')
  })

  it('範例合約有 10 項發現', () => {
    expect(fromLocal(reviewContract(SAMPLE_CONTRACT), 'FREELANCER').findings).toHaveLength(10)
  })
})

describe('上傳檔案擷取文字', () => {
  it('.txt 直接讀取', async () => {
    const file = new File(['第一條 測試合約'], 'contract.txt', { type: 'text/plain' })
    expect(await extractText(file)).toBe('第一條 測試合約')
  })
  it('不支援的格式', async () => {
    await expect(extractText(new File(['x'], 'a.pdf'))).rejects.toThrow('只支援')
  })
})
