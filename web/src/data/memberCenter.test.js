import { describe, expect, it } from 'vitest'
import {
  APPLICATION_FILTERS, JOB_FILTERS, clientSummary, countByStatus, filterByStatus, freelancerSummary, navVisible, readMode, saveMode, todoText,
} from './memberCenter.js'

function memoryStorage(init = {}) {
  const data = { ...init }
  return { getItem: (k) => (k in data ? data[k] : null), setItem: (k, v) => { data[k] = String(v) }, data }
}

describe('檢視模式', () => {
  it('從未選擇過預設接案者', () => expect(readMode(memoryStorage())).toBe('FREELANCER'))
  it('不合法的值回到預設', () => expect(readMode(memoryStorage({ 'ff.viewMode': 'ADMIN' }))).toBe('FREELANCER'))
  it('儲存後讀回', () => {
    const s = memoryStorage()
    saveMode('CLIENT', s)
    expect(readMode(s)).toBe('CLIENT')
  })
  it('無法存取 storage 時用預設', () => {
    const broken = { getItem: () => { throw new Error('denied') } }
    expect(readMode(broken)).toBe('FREELANCER')
  })
})

describe('導覽列', () => {
  const post = { modes: ['CLIENT'] }
  const home = {}
  it('未登入全部顯示', () => expect(navVisible(post, null)).toBe(true))
  it('接案者模式不顯示刊登案件', () => expect(navVisible(post, 'FREELANCER')).toBe(false))
  it('發案方模式顯示刊登案件', () => expect(navVisible(post, 'CLIENT')).toBe(true))
  it('共同項目都顯示', () => expect(navVisible(home, 'FREELANCER')).toBe(true))
})

const todos = [
  { myRole: 'FREELANCER', kind: 'DUE_SOON', daysLeft: 2, status: 'PENDING' },
  { myRole: 'CLIENT', kind: 'AWAITING_APPROVAL', daysLeft: 6, status: 'SUBMITTED' },
  { myRole: 'CLIENT', kind: 'AWAITING_APPROVAL', daysLeft: 1, status: 'SUBMITTED' },
  { myRole: 'CLIENT', kind: 'UNFUNDED', daysLeft: 30, status: 'PENDING' },
]

describe('待處理摘要', () => {
  it('接案者', () => {
    const apps = [{ status: 'PENDING' }, { status: 'ACCEPTED' }, { status: 'PENDING' }]
    const invites = [{ applied: false, jobStatus: 'OPEN' }, { applied: true, jobStatus: 'OPEN' }, { applied: false, jobStatus: 'CLOSED' }]
    expect(freelancerSummary(apps, invites, todos)).toEqual({ pendingApplications: 2, unansweredInvites: 1, toDeliver: 1 })
  })
  it('發案方', () => {
    const jobs = [{ status: 'OPEN', applicationCount: 3 }, { status: 'OPEN', applicationCount: 2 }, { status: 'IN_PROGRESS', applicationCount: 4 }]
    expect(clientSummary(jobs, todos)).toEqual({ openJobs: 2, applications: 5, awaitingApproval: 2, unfunded: 1 })
  })
  it('沒有資料時都是 0', () => {
    expect(freelancerSummary([], [], [])).toEqual({ pendingApplications: 0, unansweredInvites: 0, toDeliver: 0 })
    expect(clientSummary(null, null)).toEqual({ openJobs: 0, applications: 0, awaitingApproval: 0, unfunded: 0 })
  })
})

describe('狀態篩選', () => {
  const jobs = [{ status: 'OPEN' }, { status: 'IN_PROGRESS' }, { status: 'OPEN' }]
  it('計數', () => expect(countByStatus(jobs)).toEqual({ ALL: 3, OPEN: 2, IN_PROGRESS: 1 }))
  it('篩選', () => expect(filterByStatus(jobs, 'OPEN')).toHaveLength(2))
  it('全部', () => expect(filterByStatus(jobs, 'ALL')).toHaveLength(3))
  it('沒有符合的', () => expect(filterByStatus(jobs, 'CLOSED')).toEqual([]))
})

describe('待辦文字', () => {
  it('待驗收', () => expect(todoText(todos[1]).badge).toBe('驗收期限剩 6 天'))
  it('待驗收快到期為緊急', () => expect(todoText(todos[2]).urgent).toBe(true))
  it('未託管', () => expect(todoText(todos[3]).action).toContain('存入託管'))
  it('接案者退回修改', () => expect(todoText({ myRole: 'FREELANCER', kind: 'OVERDUE', daysLeft: -1, status: 'REVISION' }))
    .toEqual({ badge: '已逾期 1 天', action: '請修改後重新交付', urgent: true }))
  it('發案方等待交付', () => expect(todoText({ myRole: 'CLIENT', kind: 'DUE_SOON', daysLeft: 2, status: 'PENDING' }).action)
    .toBe('等待接案者交付'))
})

describe('篩選含已取消（openspec: add-job-cancellation）', () => {
  const jobs = [{ status: 'OPEN' }, { status: 'CANCELLED' }, { status: 'CANCELLED' }]
  it('案件篩選有已取消', () => expect(JOB_FILTERS.map(([k]) => k)).toContain('CANCELLED'))
  it('應徵篩選有案件已取消', () => expect(APPLICATION_FILTERS.map(([k]) => k)).toContain('CANCELLED'))
  it('計數含已取消', () => expect(countByStatus(jobs).CANCELLED).toBe(2))
  it('篩選已取消', () => expect(filterByStatus(jobs, 'CANCELLED')).toHaveLength(2))
})
