// 後端 API 位址：本機開發走 Vite proxy（/api → localhost:8080），部署時用 VITE_API_BASE 指定
const BASE = (import.meta.env.VITE_API_BASE ?? '').replace(/\/$/, '')
const TOKEN_KEY = 'fairgig.token'

export function getToken() {
  try { return localStorage.getItem(TOKEN_KEY) } catch { return null }
}
export function setToken(token) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch { /* 瀏覽器不允許儲存時忽略 */ }
}

export class ApiError extends Error {
  constructor(status, message, errors = []) {
    super(message)
    this.status = status
    this.errors = errors
  }
  /** 取某欄位的錯誤訊息，給表單顯示用 */
  fieldError(field) {
    return this.errors.find((e) => e.field === field)?.message
  }
}

export async function api(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = auth ? getToken() : null
  if (token) headers.Authorization = `Bearer ${token}`

  let res
  try {
    res = await fetch(`${BASE}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, '連不到後端伺服器，請確認後端已啟動')
  }

  const isJson = res.headers.get('content-type')?.includes('application/json')
  const data = isJson ? await res.json().catch(() => null) : null
  if (!res.ok) {
    throw new ApiError(res.status, data?.message ?? `伺服器錯誤（${res.status}）`, data?.errors ?? [])
  }
  if (res.status === 204) return null
  if (!isJson) throw new ApiError(res.status, '連不到後端伺服器，請確認後端已啟動')
  return data
}

/** 後端有沒有開：GitHub Pages 上沒有後端，會回 false */
export async function backendAvailable() {
  try {
    const data = await api('/api/health', { auth: false })
    return data?.status === 'ok'
  } catch {
    return false
  }
}

export const authApi = {
  register: (form) => api('/api/auth/register', { method: 'POST', body: form, auth: false }),
  login: (email, password) => api('/api/auth/login', { method: 'POST', body: { email, password }, auth: false }),
  me: () => api('/api/auth/me'),
}

export const jobsApi = {
  search: (filters = {}) => {
    const q = new URLSearchParams()
    for (const [k, v] of Object.entries(filters)) if (v !== '' && v != null) q.set(k, v)
    const qs = q.toString()
    return api(`/api/jobs${qs ? `?${qs}` : ''}`, { auth: false })
  },
  get: (id) => api(`/api/jobs/${encodeURIComponent(id)}`, { auth: false }),
  create: (job) => api('/api/jobs', { method: 'POST', body: job }),
  mine: () => api('/api/me/jobs'),
  /** 發案方取消招募中的案件（openspec: add-job-cancellation） */
  cancel: (id, reason) => api(`/api/jobs/${encodeURIComponent(id)}/cancel`, { method: 'POST', body: { reason } }),
}

export const profileApi = {
  mine: () => api('/api/me/profile'),
  update: (profile) => api('/api/me/profile', { method: 'PUT', body: profile }),
  addPortfolio: (item) => api('/api/me/portfolio', { method: 'POST', body: item }),
  deletePortfolio: (id) => api(`/api/me/portfolio/${encodeURIComponent(id)}`, { method: 'DELETE' }),
  get: (id) => api(`/api/members/${encodeURIComponent(id)}`, { auth: false }),
  searchFreelancers: (filters = {}) => {
    const q = new URLSearchParams()
    for (const [k, v] of Object.entries(filters)) if (v) q.set(k, v)
    const qs = q.toString()
    return api(`/api/members${qs ? `?${qs}` : ''}`, { auth: false })
  },
}

/** 應徵與邀請（openspec: add-job-application） */
export const applicationsApi = {
  apply: (jobId, body) => api(`/api/jobs/${encodeURIComponent(jobId)}/applications`, { method: 'POST', body }),
  listForJob: (jobId) => api(`/api/jobs/${encodeURIComponent(jobId)}/applications`),
  accept: (jobId, applicationId) =>
    api(`/api/jobs/${encodeURIComponent(jobId)}/applications/${encodeURIComponent(applicationId)}/accept`, { method: 'POST' }),
  mine: () => api('/api/me/applications'),
  invite: (jobId, body) => api(`/api/jobs/${encodeURIComponent(jobId)}/invitations`, { method: 'POST', body }),
  myInvitations: () => api('/api/me/invitations'),
}

/** 合約審查（openspec: add-contract-review-api） */
export const reviewsApi = {
  create: (body) => api('/api/reviews', { method: 'POST', body }),
  get: (id) => api(`/api/reviews/${encodeURIComponent(id)}`),
  mine: () => api('/api/me/reviews'),
}

/** 里程碑與到期提醒（openspec: add-milestones） */
export const milestonesApi = {
  list: (jobId) => api(`/api/jobs/${encodeURIComponent(jobId)}/milestones`),
  create: (jobId, body) => api(`/api/jobs/${encodeURIComponent(jobId)}/milestones`, { method: 'POST', body }),
  remove: (id) => api(`/api/milestones/${encodeURIComponent(id)}`, { method: 'DELETE' }),
  submit: (id, note) => api(`/api/milestones/${encodeURIComponent(id)}/submit`, { method: 'POST', body: { note } }),
  approve: (id) => api(`/api/milestones/${encodeURIComponent(id)}/approve`, { method: 'POST' }),
  reject: (id, reason) => api(`/api/milestones/${encodeURIComponent(id)}/reject`, { method: 'POST', body: { reason } }),
  reminders: () => api('/api/me/reminders'),
  /** 我的里程碑待辦，依角色分類（openspec: update-member-center-modes） */
  todos: () => api('/api/me/todos'),
  /** 存入託管（openspec: add-wallet-and-milestone-escrow） */
  fund: (id) => api(`/api/milestones/${encodeURIComponent(id)}/fund`, { method: 'POST' }),
}

/** 虛擬錢包（openspec: add-wallet-and-milestone-escrow） */
export const walletApi = {
  get: () => api('/api/me/wallet'),
  topup: (amount) => api('/api/me/wallet/topup', { method: 'POST', body: { amount } }),
}

/** 合約簽署與驗章（openspec: add-contract-signing） */
export const contractsApi = {
  ofJob: (jobId) => api(`/api/jobs/${encodeURIComponent(jobId)}/contract`),
  /** signDays：簽署期限天數，1–14（openspec: add-contract-signing-deadline） */
  create: (jobId, signDays) => api(`/api/jobs/${encodeURIComponent(jobId)}/contract`, { method: 'POST', body: { signDays } }),
  sign: (id, body) => api(`/api/contracts/${encodeURIComponent(id)}/sign`, { method: 'POST', body }),
  /** content 有值時以該文字驗章（竄改示範），不會改變已保存的合約 */
  verify: (id, content) => api(`/api/contracts/${encodeURIComponent(id)}/verify`, { method: 'POST', body: { content } }),
  todos: () => api('/api/me/contract-todos'),
}
