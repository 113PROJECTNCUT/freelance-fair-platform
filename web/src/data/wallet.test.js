import { describe, expect, it } from 'vitest'
import { feeOf, ntd, taipeiDateTime, topupError } from './wallet.js'

describe('金額格式', () => {
  it('一般', () => expect(ntd(12000)).toBe('NT$ 12,000'))
  it('入帳加號', () => expect(ntd(9400, { signed: true })).toBe('+NT$ 9,400'))
  it('扣款', () => expect(ntd(-10000)).toBe('−NT$ 10,000'))
})

describe('手續費（與後端一致）', () => {
  it.each([[10000, 600], [1234, 74], [25, 2]])('%i → %i', (a, f) => expect(feeOf(a)).toBe(f))
})

describe('台灣時間', () => {
  it('UTC 16:30 是台灣隔天 00:30', () => {
    expect(taipeiDateTime('2026-12-22T16:30:00Z')).toContain('12/23')
  })
})

describe('儲值驗證', () => {
  it('合格', () => expect(topupError('50000')).toBe(''))
  it('0 元', () => expect(topupError('0')).not.toBe(''))
  it('超過上限', () => expect(topupError('100001')).not.toBe(''))
})
