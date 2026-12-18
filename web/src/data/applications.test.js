import { describe, expect, it } from 'vitest'
import { APPLICATION_STATUS_LABEL, JOB_STATUS_LABEL, validateApplication, validateCancelReason } from './applications.js'

const ok = { message: '我做過五個形象網站，熟悉 RWD。', quotedPrice: '30000', estimatedDays: '14' }

describe('應徵表單驗證（與後端規則一致）', () => {
  it('合格的應徵沒有錯誤', () => {
    expect(validateApplication(ok)).toEqual({})
  })
  it('報價為 0', () => {
    expect(validateApplication({ ...ok, quotedPrice: '0' })).toHaveProperty('quotedPrice')
  })
  it('自我推薦太短', () => {
    expect(validateApplication({ ...ok, message: '我可以' })).toHaveProperty('message')
  })
  it('預計天數超過 365', () => {
    expect(validateApplication({ ...ok, estimatedDays: '400' })).toHaveProperty('estimatedDays')
  })
  it('報價不是整數', () => {
    expect(validateApplication({ ...ok, quotedPrice: '12.5' })).toHaveProperty('quotedPrice')
  })
})

describe('取消案件（openspec: add-job-cancellation）', () => {
  it('狀態標籤', () => {
    expect(JOB_STATUS_LABEL.CANCELLED).toBe('已取消')
    expect(APPLICATION_STATUS_LABEL.CANCELLED).toBe('案件已取消')
  })
  it('原因可不填', () => expect(validateCancelReason('')).toBe(''))
  it('原因 200 字可以（前後空白不算）', () => expect(validateCancelReason(`  ${'字'.repeat(200)}  `)).toBe(''))
  it('原因超過 200 字有錯誤', () => expect(validateCancelReason('字'.repeat(201))).toContain('200'))
})
