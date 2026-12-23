// 合約簽署的檢查與顯示文字（openspec: add-contract-signing、add-contract-signing-deadline）

export const CONTRACT_STATUS_LABEL = { PENDING_SIGNATURE: '待簽署', SIGNED: '已生效', EXPIRED: '已逾期' }
export const SIGN_METHOD_LABEL = { CARD: '實體卡', MOBILE: '手機掃碼' }
export const SIDES = [['CLIENT', '甲方（發案方）'], ['FREELANCER', '乙方（接案者）']]
export const SIDE_LABEL = Object.fromEntries(SIDES)
/** 合約待辦有變動時發出的事件，頁首鈴鐺收到後重新取得數量 */
export const TODOS_CHANGED = 'ff:todos-changed'
const NAME_MAX = 30

/** 簽署期限（天） */
export const SIGN_DAYS = { min: 1, max: 14, default: 7 }

/** 簽署期限的檢查；回傳錯誤訊息或空字串 */
export function signDaysError(value) {
  const n = Number(value)
  return value !== '' && Number.isInteger(n) && n >= SIGN_DAYS.min && n <= SIGN_DAYS.max
    ? '' : `簽署期限需 ${SIGN_DAYS.min}–${SIGN_DAYS.max} 天`
}

/** 距簽署期限的剩餘時間，例如「剩 2 天 5 小時」 */
export function remainingText(deadline, now = Date.now()) {
  const hours = Math.floor((new Date(deadline) - now) / 36e5)
  if (new Date(deadline) <= now) return '已逾期'
  if (hours < 1) return '剩不到 1 小時'
  const days = Math.floor(hours / 24)
  return `剩${days ? ` ${days} 天` : ''}${hours % 24 ? ` ${hours % 24} 小時` : ''}`
}

/** 姓名與身分證末四碼的檢查（與後端一致） */
export function validateSigner({ signerName, idLast4 }) {
  const e = {}
  const name = signerName?.trim() ?? ''
  if (!name) e.signerName = '請輸入真實姓名'
  else if (name.length > NAME_MAX) e.signerName = `姓名最多 ${NAME_MAX} 字`
  if (!/^[0-9]{4}$/.test(idLast4 ?? '')) e.idLast4 = '身分證末四碼需為 4 位數字'
  return e
}

/** 模擬 PIN 碼只檢查格式；回傳錯誤訊息或空字串 */
export function pinError(pin) {
  return /^[0-9]{6,8}$/.test(pin ?? '') ? '' : 'PIN 碼需為 6–8 位數字'
}

/** 送到伺服器的簽署資料；只挑需要的欄位，PIN 碼不會離開瀏覽器 */
export function signPayload({ signerName, idLast4 }, signMethod) {
  return { signerName: signerName.trim(), idLast4, signMethod }
}

/** 合約全文是否已經捲到底；不需捲動時也算讀完（容許 4px 誤差） */
export function reachedEnd({ scrollTop, clientHeight, scrollHeight }) {
  return scrollTop + clientHeight >= scrollHeight - 4
}

/** 竄改示範：把合約中的報酬多加一個 0 */
export function tamperAmount(content) {
  return content.replace(/(NT\$）)([\d,]+)( 元)/, (_, before, amount, after) =>
    `${before}${(Number(amount.replaceAll(',', '')) * 10).toLocaleString('en-US')}${after}`)
}

/** 戳記上的簽署時間（台灣時間，含年份與秒） */
export function stampTime(iso) {
  return new Intl.DateTimeFormat('zh-TW', {
    timeZone: 'Asia/Taipei', year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23',
  }).format(new Date(iso))
}

/** 合約待辦要顯示的文字 */
export function contractTodoText(t) {
  return t.kind === 'TO_SEND'
    ? { badge: '待送簽', action: '請產生合約並送簽，雙方簽完才能存入託管' }
    : {
        badge: '待簽署',
        action: t.signDeadline
          ? `請在 ${stampTime(t.signDeadline)} 前簽署（${remainingText(t.signDeadline)}），逾期合約失效`
          : '合約等你簽署，雙方簽完才會生效',
      }
}
