// 會員中心檢視模式、待處理摘要、狀態篩選、待辦文字（openspec: update-member-center-modes）
import { dueText } from './milestones.js'

export const MODES = ['FREELANCER', 'CLIENT']
export const DEFAULT_MODE = 'FREELANCER'
export const MODE_LABEL = { FREELANCER: '接案者', CLIENT: '發案方' }
export const MODE_STORAGE_KEY = 'ff.viewMode'

/** 讀取儲存的模式；不存在或不合法時回到預設（接案者） */
export function readMode(storage = globalThis.localStorage) {
  try {
    const v = storage?.getItem(MODE_STORAGE_KEY)
    return MODES.includes(v) ? v : DEFAULT_MODE
  } catch {
    return DEFAULT_MODE
  }
}

export function saveMode(mode, storage = globalThis.localStorage) {
  try { storage?.setItem(MODE_STORAGE_KEY, mode) } catch { /* 無痕模式等情況無法儲存，忽略 */ }
}

/** 導覽列項目是否在目前模式顯示；未登入（mode 為 null）全部顯示 */
export function navVisible(item, mode) {
  return !mode || !item.modes || item.modes.includes(mode)
}

export function todosFor(todos, mode) {
  return (todos ?? []).filter((t) => t.myRole === mode)
}

/** 接案者模式的數字卡片 */
export function freelancerSummary(apps, invites, todos) {
  return {
    pendingApplications: (apps ?? []).filter((a) => a.status === 'PENDING').length,
    unansweredInvites: (invites ?? []).filter((i) => !i.applied && i.jobStatus === 'OPEN').length,
    toDeliver: todosFor(todos, 'FREELANCER').length,
  }
}

/** 發案方模式的數字卡片；招募中案件的應徵都尚未處理，因此「收到的應徵」用招募中案件的應徵人數合計 */
export function clientSummary(jobs, todos) {
  const open = (jobs ?? []).filter((j) => j.status === 'OPEN')
  const mine = todosFor(todos, 'CLIENT')
  return {
    openJobs: open.length,
    applications: open.reduce((sum, j) => sum + (j.applicationCount ?? 0), 0),
    awaitingApproval: mine.filter((t) => t.kind === 'AWAITING_APPROVAL').length,
    unfunded: mine.filter((t) => t.kind === 'UNFUNDED').length,
  }
}

/** 各狀態的數量，ALL 為全部 */
export function countByStatus(list, key = 'status') {
  const counts = { ALL: (list ?? []).length }
  for (const item of list ?? []) counts[item[key]] = (counts[item[key]] ?? 0) + 1
  return counts
}

export function filterByStatus(list, status, key = 'status') {
  return status === 'ALL' ? (list ?? []) : (list ?? []).filter((item) => item[key] === status)
}

export const JOB_FILTERS = [['ALL', '全部'], ['OPEN', '招募中'], ['IN_PROGRESS', '進行中'], ['CLOSED', '已結案'], ['CANCELLED', '已取消']]
export const APPLICATION_FILTERS = [['ALL', '全部'], ['PENDING', '待審'], ['ACCEPTED', '已錄取'], ['REJECTED', '未錄取'], ['CANCELLED', '案件已取消']]

/** 待辦的標籤文字、要我做什麼、是否緊急 */
export function todoText(t) {
  if (t.kind === 'AWAITING_APPROVAL') {
    return {
      badge: t.daysLeft <= 0 ? '今天驗收截止' : `驗收期限剩 ${t.daysLeft} 天`,
      action: '接案者已交付，請在期限內驗收或退回（逾期將自動驗收撥款）',
      urgent: t.daysLeft <= 2,
    }
  }
  if (t.kind === 'UNFUNDED') {
    return { badge: '尚未託管', action: '請存入託管，接案者才能交付', urgent: t.daysLeft <= 3 }
  }
  const badge = dueText(t.daysLeft, t.status)
  if (t.myRole === 'FREELANCER') {
    return { badge, action: t.status === 'REVISION' ? '請修改後重新交付' : '請在到期前交付', urgent: true }
  }
  return { badge, action: '等待接案者交付', urgent: t.kind === 'OVERDUE' }
}
