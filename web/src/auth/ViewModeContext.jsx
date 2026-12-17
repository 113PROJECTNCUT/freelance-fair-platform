import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { readMode, saveMode } from '../data/memberCenter.js'
import { useAuth } from './AuthContext.jsx'

/** 會員中心檢視模式：只改畫面，不影響權限（openspec: update-member-center-modes） */
const ViewModeContext = createContext(null)

export function ViewModeProvider({ children }) {
  const { user } = useAuth()
  const [stored, setStored] = useState(() => readMode())

  const setMode = useCallback((next) => {
    saveMode(next)
    setStored(next)
  }, [])

  // 未登入時沒有模式（導覽列顯示全部、不套模式顏色）
  const mode = user ? stored : null

  useEffect(() => {
    const body = document.body
    body.classList.remove('mode-freelancer', 'mode-client')
    if (mode) body.classList.add(`mode-${mode.toLowerCase()}`)
  }, [mode])

  const value = useMemo(() => ({ mode, setMode }), [mode, setMode])
  return <ViewModeContext.Provider value={value}>{children}</ViewModeContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useViewMode() {
  const ctx = useContext(ViewModeContext)
  if (!ctx) throw new Error('useViewMode 必須在 ViewModeProvider 裡使用')
  return ctx
}
