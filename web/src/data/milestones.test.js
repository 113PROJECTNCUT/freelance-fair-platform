import { describe, expect, it } from 'vitest'
import { dueText, reminderAction, todayInTaipei, validateMilestone } from './milestones.js'

describe('到期文字', () => {
  it.each([
    [-2, 'PENDING', '已逾期 2 天'],
    [0, 'PENDING', '今天到期'],
    [3, 'SUBMITTED', '剩 3 天'],
    [-5, 'APPROVED', ''],
  ])('%i 天、%s → %s', (d, s, text) => expect(dueText(d, s)).toBe(text))
})

describe('提醒要做的事', () => {
  it('接案者待交付', () => expect(reminderAction({ myRole: 'FREELANCER', status: 'PENDING' })).toBe('請在到期前交付'))
  it('發案方待驗收', () => expect(reminderAction({ myRole: 'CLIENT', status: 'SUBMITTED' })).toBe('接案者已交付，請驗收'))
})

describe('台灣日期', () => {
  it('UTC 前一天晚上 8 點是台灣隔天', () => {
    expect(todayInTaipei(new Date('2026-12-02T20:00:00Z'))).toBe('2026-12-03')
  })
})

describe('新增里程碑驗證', () => {
  const ok = { title: '設計稿確認', amount: '10000', dueDate: '2026-12-10' }
  it('合格', () => expect(validateMilestone(ok, '2026-12-03')).toEqual({}))
  it('到期日已過', () => expect(validateMilestone({ ...ok, dueDate: '2026-12-02' }, '2026-12-03')).toHaveProperty('dueDate'))
  it('金額為 0', () => expect(validateMilestone({ ...ok, amount: '0' }, '2026-12-03')).toHaveProperty('amount'))
  it('驗收期不填', () => expect(validateMilestone({ ...ok, acceptanceDays: '' }, '2026-12-03')).toEqual({}))
  it('驗收期 5 天', () => expect(validateMilestone({ ...ok, acceptanceDays: '5' }, '2026-12-03')).toEqual({}))
  it('驗收期 2 天', () => expect(validateMilestone({ ...ok, acceptanceDays: '2' }, '2026-12-03')).toHaveProperty('acceptanceDays'))
  it('驗收期 15 天', () => expect(validateMilestone({ ...ok, acceptanceDays: '15' }, '2026-12-03')).toHaveProperty('acceptanceDays'))
})
