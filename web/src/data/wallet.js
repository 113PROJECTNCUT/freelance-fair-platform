// 錢包與託管的顯示文字（openspec: add-wallet-and-milestone-escrow）

export const TX_TYPE_LABEL = { TOPUP: '儲值', ESCROW_HOLD: '存入託管', ESCROW_REFUND: '託管退款', PAYOUT: '驗收撥款' }
export const ESCROW_LABEL = { UNFUNDED: '未託管', HELD: '已託管', RELEASED: '已撥款', REFUNDED: '已退款' }
export const FEE_PERCENT = 6
export const TOPUP_MAX = 100_000

/** NT$ 12,000；signed 時正數加 + 號 */
export function ntd(n, { signed = false } = {}) {
  const sign = n < 0 ? '−' : signed && n > 0 ? '+' : ''
  return `${sign}NT$ ${Math.abs(n).toLocaleString('en-US')}`
}

/** 與後端相同：round(金額 × 6%) */
export function feeOf(amount) {
  return Math.round((amount * FEE_PERCENT) / 100)
}

/** 自動驗收時間顯示為台灣時間「12/23 14:05」 */
export function taipeiDateTime(iso) {
  return new Intl.DateTimeFormat('zh-TW', {
    timeZone: 'Asia/Taipei', month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(new Date(iso))
}

/** 儲值金額驗證；回傳錯誤訊息或空字串 */
export function topupError(value) {
  if (value === '' || value == null) return '請輸入儲值金額'
  const n = Number(value)
  if (!Number.isInteger(n) || n < 1) return '儲值金額至少 1 元'
  if (n > TOPUP_MAX) return '單次儲值最多 100,000 元'
  return ''
}
