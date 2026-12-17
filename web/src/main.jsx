import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { HashRouter } from 'react-router-dom'
import './index.css'
import App from './App.jsx'
import { AuthProvider } from './auth/AuthContext.jsx'
import { ViewModeProvider } from './auth/ViewModeContext.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <HashRouter>
      <AuthProvider>
        <ViewModeProvider>
          <App />
        </ViewModeProvider>
      </AuthProvider>
    </HashRouter>
  </StrictMode>,
)
