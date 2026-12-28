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
  /** Cập nhật thông tin hiển thị (họ tên, ảnh đại diện) sau khi sửa hồ sơ */
  updateUser: (changes: Partial<Pick<CurrentUser, 'fullName' | 'avatarUrl'>>) => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(() => tokenStorage.getUser())

  const clearSession = useCallback(() => {
    tokenStorage.clear()
    queryClient.clear()
    setUser(null)
  }, [])

  const logout = useCallback(() => {
    // Thu hồi refresh token trên server; lỗi mạng cũng không giữ người dùng ở trạng thái đăng nhập
    const refreshToken = tokenStorage.getRefreshToken()
    if (refreshToken) authApi.logout(refreshToken).catch(() => {})
    clearSession()
  }, [clearSession])

  const login = useCallback(async (email: string, password: string) => {
    const res = await authApi.login({ email, password })
    tokenStorage.setTokens(res)
    tokenStorage.setUser(res.user)
    setUser(res.user)
    return res.user
  }, [])

  const updateUser = useCallback((changes: Partial<Pick<CurrentUser, 'fullName' | 'avatarUrl'>>) => {
    setUser((current) => {
      if (!current) return current
      const next = { ...current, ...changes }
      tokenStorage.setUser(next)
      return next
    })
  }, [])

  // Refresh token hết hạn: token đã bị xóa trong http.ts, chỉ cần dọn trạng thái
  useEffect(() => {
    authEvents.onSessionExpired = clearSession
  }, [clearSession])

  const value = useMemo(
    () => ({ user, isAuthenticated: !!user, login, logout, updateUser }),
    [user, login, logout, updateUser],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth phải dùng bên trong <AuthProvider>')
  return ctx
}