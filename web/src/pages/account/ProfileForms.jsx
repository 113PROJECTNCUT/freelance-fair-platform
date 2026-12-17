import { useState } from 'react'
import { profileApi } from '../../api/client.js'
import { useAuth } from '../../auth/AuthContext.jsx'
import { MAX_SKILL_LENGTH, MAX_SKILLS, parseSkills } from '../../data/skills.js'

// 會員中心的資料表單（由 Account.jsx 搬出；openspec: update-member-center-modes）

export function ProfileForm({ profile, onSaved }) {
  const { refresh } = useAuth()
  const [form, setForm] = useState({
    displayName: profile.displayName,
    bio: profile.bio ?? '',
    skills: profile.skills.join(', '),
    openForWork: profile.openForWork,
  })
  const [errors, setErrors] = useState({})
  const [saved, setSaved] = useState(false)
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => {
    setSaved(false)
    setForm({ ...form, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })
  }

  async function save(e) {
    e.preventDefault()
    const skills = parseSkills(form.skills)
    const fe = {}
    if (!form.displayName.trim()) fe.displayName = '請輸入顯示名稱'
    else if (form.displayName.trim().length > 30) fe.displayName = '顯示名稱最多 30 字'
    if (form.bio.length > 500) fe.bio = '自我介紹最多 500 字'
    if (skills.length > MAX_SKILLS) fe.skills = `技能最多 ${MAX_SKILLS} 個`
    else if (skills.some((s) => s.length > MAX_SKILL_LENGTH)) fe.skills = `每個技能最多 ${MAX_SKILL_LENGTH} 字`
    setErrors(fe)
    if (Object.keys(fe).length) return
    setBusy(true)
    try {
      const p = await profileApi.update({ displayName: form.displayName.trim(), bio: form.bio, skills, openForWork: form.openForWork })
      onSaved(p)
      await refresh()
      setSaved(true)
    } catch (err) {
      const be = {}
      for (const { field, message } of err.errors ?? []) be[field.replace(/\[.*$/, '')] = message
      if (!Object.keys(be).length) be.form = err.message
      setErrors(be)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={save} noValidate className="profile-form">
      <label>顯示名稱
        <input value={form.displayName} onChange={set('displayName')} maxLength={30} />
        {errors.displayName && <small className="form-error">{errors.displayName}</small>}
      </label>
      <label>自我介紹
        <textarea className="short" value={form.bio} onChange={set('bio')} maxLength={500}
          placeholder="擅長什麼、做過哪些案子、怎麼合作" />
        <small className="muted">{form.bio.length} / 500</small>
        {errors.bio && <small className="form-error">{errors.bio}</small>}
      </label>
      <label>技能
        <input value={form.skills} onChange={set('skills')} placeholder="用逗號分隔，例如：React, Figma, Logo 設計" />
        <small className="muted">最多 {MAX_SKILLS} 個，每個 {MAX_SKILL_LENGTH} 字以內</small>
        {errors.skills && <small className="form-error">{errors.skills}</small>}
      </label>
      <label className="check">
        <input type="checkbox" checked={form.openForWork} onChange={set('openForWork')} />
        開放接案（打開後，你會出現在「找接案者」，發案方可以看到你的檔案）
      </label>
      {errors.form && <p className="form-error">{errors.form}</p>}
      <div className="row">
        <button className="btn primary" disabled={busy}>{busy ? '儲存中…' : '儲存'}</button>
        {saved && <span className="ok-text">✓ 已儲存</span>}
      </div>
    </form>
  )
}

export function Portfolio({ items, onChange }) {
  const [form, setForm] = useState({ title: '', description: '', link: '' })
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  async function add(e) {
    e.preventDefault()
    const fe = {}
    if (!form.title.trim()) fe.title = '請輸入作品標題'
    if (form.link && !/^https?:\/\/\S+$/.test(form.link.trim())) fe.link = '連結需以 http:// 或 https:// 開頭'
    setErrors(fe)
    if (Object.keys(fe).length) return
    setBusy(true)
    try {
      const item = await profileApi.addPortfolio({ title: form.title.trim(), description: form.description, link: form.link.trim() })
      onChange([item, ...items])
      setForm({ title: '', description: '', link: '' })
    } catch (err) {
      const be = {}
      for (const { field, message } of err.errors ?? []) be[field] = message
      if (!Object.keys(be).length) be.form = err.message
      setErrors(be)
    } finally {
      setBusy(false)
    }
  }

  async function remove(id) {
    try {
      await profileApi.deletePortfolio(id)
      onChange(items.filter((i) => i.id !== id))
    } catch (err) {
      setErrors({ form: err.message })
    }
  }

  return (
    <>
      {items.length === 0 ? <p className="muted">還沒有作品。</p> : (
        <ul className="portfolio-list">
          {items.map((p) => (
            <li key={p.id}>
              <div>
                <b>{p.title}</b>
                {p.description && <p className="muted small">{p.description}</p>}
                {p.link && <a href={p.link} target="_blank" rel="noopener noreferrer" className="small">{p.link}</a>}
              </div>
              <button className="btn ghost small" onClick={() => remove(p.id)}>刪除</button>
            </li>
          ))}
        </ul>
      )}
      <form onSubmit={add} noValidate className="portfolio-add">
        <h4>新增作品</h4>
        <label>標題<input value={form.title} onChange={set('title')} maxLength={60} placeholder="例如：咖啡店形象網站" />
          {errors.title && <small className="form-error">{errors.title}</small>}</label>
        <label>說明（選填）<input value={form.description} onChange={set('description')} maxLength={500} /></label>
        <label>連結（選填）<input value={form.link} onChange={set('link')} maxLength={300} placeholder="https://" />
          {errors.link && <small className="form-error">{errors.link}</small>}</label>
        {errors.form && <p className="form-error">{errors.form}</p>}
        <button className="btn ghost" disabled={busy}>{busy ? '新增中…' : '新增作品'}</button>
      </form>
    </>
  )
}

/** 發案方模式：只改顯示名稱，其他欄位帶入原值，不會改到自我介紹、技能與開放接案 */
export function DisplayNameForm({ profile, onSaved }) {
  const { refresh } = useAuth()
  const [name, setName] = useState(profile.displayName)
  const [error, setError] = useState('')
  const [saved, setSaved] = useState(false)
  const [busy, setBusy] = useState(false)

  async function save(e) {
    e.preventDefault()
    const trimmed = name.trim()
    if (!trimmed) return setError('請輸入顯示名稱')
    if (trimmed.length > 30) return setError('顯示名稱最多 30 字')
    setError('')
    setBusy(true)
    try {
      const p = await profileApi.update({
        displayName: trimmed, bio: profile.bio ?? '', skills: profile.skills, openForWork: profile.openForWork,
      })
      onSaved(p)
      await refresh()
      setSaved(true)
    } catch (err) {
      setError(err.errors?.[0]?.message ?? err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={save} noValidate className="profile-form">
      <label>顯示名稱
        <input value={name} onChange={(e) => { setSaved(false); setName(e.target.value) }} maxLength={30} />
        {error && <small className="form-error">{error}</small>}
      </label>
      <p className="muted small">接案者模式的自我介紹、技能與作品集不會因此改變。</p>
      <div className="row">
        <button className="btn primary" disabled={busy}>{busy ? '儲存中…' : '儲存'}</button>
        {saved && <span className="ok-text">✓ 已儲存</span>}
      </div>
    </form>
  )
}
