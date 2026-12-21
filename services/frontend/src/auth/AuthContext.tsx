import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi } from '@/api/authApi'
import { authEvents } from '@/api/http'
import { queryClient } from '@/app/queryClient'
import type { CurrentUser } from '@/types/domain'
import { tokenStorage } from './tokenStorage'

interface AuthContextValue {
  user: CurrentUser | null
  isAuthenticated: boolean
  login: (email: string, password: string) => Promise<CurrentUser>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(() => tokenStorage.getUser())

  const logout = useCallback(() => {
    tokenStorage.clear()
    queryClient.clear()
    setUser(null)
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const res = await authApi.login({ email, password })
    tokenStorage.setTokens(res)
    tokenStorage.setUser(res.user)
    setUser(res.user)
    return res.user
  }, [])

  // Refresh token hết hạn → đăng xuất
  useEffect(() => {
    authEvents.onSessionExpired = logout
  }, [logout])

  const value = useMemo(() => ({ user, isAuthenticated: !!user, login, logout }), [user, login, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth phải dùng bên trong <AuthProvider>')
  return ctx
}
