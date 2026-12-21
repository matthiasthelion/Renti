import type { AuthTokens, CurrentUser } from '@/types/domain'

// Lưu token trong localStorage cho đơn giản.
// Khi cần bảo mật cao hơn: chuyển refresh token sang cookie HttpOnly do backend đặt.
const ACCESS = 'nt.accessToken'
const REFRESH = 'nt.refreshToken'
const USER = 'nt.user'

export const tokenStorage = {
  getAccessToken: () => localStorage.getItem(ACCESS),
  getRefreshToken: () => localStorage.getItem(REFRESH),
  getUser: (): CurrentUser | null => {
    const raw = localStorage.getItem(USER)
    try {
      return raw ? (JSON.parse(raw) as CurrentUser) : null
    } catch {
      return null
    }
  },
  setTokens: ({ accessToken, refreshToken }: AuthTokens) => {
    localStorage.setItem(ACCESS, accessToken)
    localStorage.setItem(REFRESH, refreshToken)
  },
  setUser: (user: CurrentUser) => localStorage.setItem(USER, JSON.stringify(user)),
  clear: () => {
    localStorage.removeItem(ACCESS)
    localStorage.removeItem(REFRESH)
    localStorage.removeItem(USER)
  },
}
