// 里程碑顯示文字（openspec: add-milestones）

export const MILESTONE_STATUS_LABEL = { PENDING: '待交付', SUBMITTED: '待驗收', REVISION: '退回修改', APPROVED: '已驗收' }

/** 距到期的文字：已逾期 N 天／今天到期／剩 N 天；已驗收不顯示 */
export function dueText(daysLeft, status) {
  if (status === 'APPROVED') return ''
  if (daysLeft < 0) return `已逾期 ${-daysLeft} 天`
  if (daysLeft === 0) return '今天到期'
  return `剩 ${daysLeft} 天`
}

/** 提醒要我做什麼，依角色與里程碑狀態 */
export function reminderAction(r) {
  if (r.myRole === 'FREELANCER') {
    return r.status === 'SUBMITTED' ? '已交付，等發案方驗收' : r.status === 'REVISION' ? '請修改後重新交付' : '請在到期前交付'
  }
  return r.status === 'SUBMITTED' ? '接案者已交付，請驗收' : '等待接案者交付'
}

/** 今天（台灣時間）的 yyyy-mm-dd，給日期選擇器的最小值用 */
export function todayInTaipei(now = new Date()) {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Taipei' }).format(now)
}

/** 新增里程碑表單驗證（與後端一致） */
/** 驗收期（天）：3–14，預設 7（openspec: update-escrow-acceptance-period） */
export const ACCEPTANCE_DAYS = { min: 3, max: 14, default: 7 }

export function validateMilestone({ title, amount, dueDate, acceptanceDays }, today = todayInTaipei()) {
  const e = {}
  if (!title?.trim()) e.title = '請輸入里程碑名稱'
  else if (title.trim().length > 50) e.title = '里程碑名稱最多 50 字'
  const n = Number(amount)
  if (amount === '' || amount == null) e.amount = '請輸入金額'
  else if (!Number.isInteger(n) || n < 1) e.amount = '金額至少 1 元'
  else if (n > 10_000_000) e.amount = '金額過高'
  if (!dueDate) e.dueDate = '請選擇到期日'
  else if (dueDate < today) e.dueDate = '到期日不能早於今天'
  if (acceptanceDays !== '' && acceptanceDays != null) {
    const d = Number(acceptanceDays)
    if (!Number.isInteger(d) || d < ACCEPTANCE_DAYS.min || d > ACCEPTANCE_DAYS.max) e.acceptanceDays = '驗收期需 3–14 天'
  }
  return e
}
