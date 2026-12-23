import { describe, expect, it } from 'vitest'
import { contractTodoText, pinError, reachedEnd, signPayload, stampTime, tamperAmount, validateSigner } from './contracts.js'

describe('簽署資料檢查', () => {
  it('姓名與末四碼正確時沒有錯誤', () => {
    expect(validateSigner({ signerName: '王小明', idLast4: '1234' })).toEqual({})
  })
  it('姓名空白、過長、末四碼格式錯誤', () => {
    expect(validateSigner({ signerName: ' ', idLast4: '12A4' })).toHaveProperty('signerName')
    expect(validateSigner({ signerName: '王'.repeat(31), idLast4: '12A4' })).toHaveProperty('signerName')
    expect(validateSigner({ signerName: '王小明', idLast4: '12A4' })).toEqual({ idLast4: '身分證末四碼需為 4 位數字' })
  })
  it('PIN 碼需為 6–8 位數字', () => {
    for (const ok of ['123456', '12345678']) expect(pinError(ok)).toBe('')
    for (const bad of ['', '1234', '123456789', '12345a', undefined]) expect(pinError(bad)).not.toBe('')
  })
  it('送到伺服器的資料不包含 PIN 碼', () => {
    const body = signPayload({ signerName: ' 王小明 ', idLast4: '1234', pin: '123456' }, 'CARD')
    expect(body).toEqual({ signerName: '王小明', idLast4: '1234', signMethod: 'CARD' })
  })
})

describe('讀完合約', () => {
  it('捲到底才算讀完，不需捲動時視為讀完', () => {
    expect(reachedEnd({ scrollTop: 0, clientHeight: 300, scrollHeight: 900 })).toBe(false)
    expect(reachedEnd({ scrollTop: 599.5, clientHeight: 300, scrollHeight: 900 })).toBe(true)
    expect(reachedEnd({ scrollTop: 0, clientHeight: 300, scrollHeight: 300 })).toBe(true)
  })
})

describe('顯示文字', () => {
  it('竄改示範只改報酬', () => {
    expect(tamperAmount('報酬為新臺幣（NT$）40,000 元。修改 2 次')).toBe('報酬為新臺幣（NT$）400,000 元。修改 2 次')
  })
  it('簽署時間以台灣時間顯示', () => {
    expect(stampTime('2026-12-23T18:05:09Z')).toMatch(/2026\/12\/24.*02:05:09/)
  })
  it('合約待辦文字', () => {
    expect(contractTodoText({ kind: 'TO_SEND' }).badge).toBe('待送簽')
    expect(contractTodoText({ kind: 'TO_SIGN' }).badge).toBe('待簽署')
  })
})
