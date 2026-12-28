// identity-service · FC-01 → FC-04
import { tokenStorage } from '@/auth/tokenStorage'
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail } from '@/mocks/utils'
import type { LoginResponse, Profile, Role, UpdateProfileRequest } from '@/types/domain'
import { get, post, put } from './http'

export interface RegisterRequest {
  fullName: string
  email: string
  phone: string
  password: string
  role: Exclude<Role, 'ADMIN'>
}

const real = {
  login: (body: { email: string; password: string }) => post<LoginResponse>('/auth/login', body),
  logout: (refreshToken: string) => post<void>('/auth/logout', { refreshToken }),
  register: (body: RegisterRequest) => post<unknown>('/auth/register', body),
  verifyEmail: (token: string) => post<void>('/auth/verify-email', { token }),
  resendVerification: (email: string) => post<void>('/auth/resend-verification', { email }),
  forgotPassword: (email: string) => post<void>('/auth/forgot-password', { email }),
  resetPassword: (body: { token: string; newPassword: string }) => post<void>('/auth/reset-password', body),
  getProfile: () => get<Profile>('/me/profile'),
  updateProfile: (body: UpdateProfileRequest) => put<Profile>('/me/profile', body),
}

// Hồ sơ giả lập theo từng tài khoản, lấy người đang đăng nhập từ localStorage
// (biến trong bộ nhớ mất khi tải lại trang, còn localStorage thì không)
const mockProfiles = new Map<string, Profile>()

function currentMockProfile(): Profile {
  const user = tokenStorage.getUser() ?? db.users[0]
  let profile = mockProfiles.get(user.id)
  if (!profile) {
    profile = { ...user, phone: '0912345678', status: 'ACTIVE', createdAt: '2026-12-01T02:00:00Z' }
    mockProfiles.set(user.id, profile)
  }
  return profile
}

const mock: typeof real = {
  login: ({ email, password }) => {
    const user = db.users.find((u) => u.email === email.trim().toLowerCase())
    if (!user) return fail('Tài khoản không tồn tại', 'ACCOUNT_NOT_FOUND')
    if (password !== db.demoPassword) return fail('Mật khẩu không đúng', 'WRONG_PASSWORD')
    return delay({ accessToken: `mock-access-${user.id}`, refreshToken: `mock-refresh-${user.id}`, user })
  },
  logout: () => delay(undefined),
  register: () => delay(undefined),
  verifyEmail: (token) => (token === 'expired' ? fail('Liên kết xác thực đã hết hạn', 'VERIFICATION_TOKEN_EXPIRED') : delay(undefined)),
  resendVerification: () => delay(undefined),
  forgotPassword: () => delay(undefined),
  resetPassword: () => delay(undefined),
  getProfile: () => delay(currentMockProfile()),
  updateProfile: (body) => {
    const current = currentMockProfile()
    // Backend bỏ trường null khỏi JSON: mock làm giống để giao diện xử lý đúng trường hợp thiếu trường
    const cleaned = Object.fromEntries(Object.entries(body).filter(([, v]) => v != null))
    const saved = {
      id: current.id,
      email: current.email,
      role: current.role,
      status: current.status,
      createdAt: current.createdAt,
      ...cleaned,
    } as Profile
    if (saved.idDocumentType?.startsWith('VN_')) saved.idDocumentCountry = 'VN' // backend tự gán VN
    mockProfiles.set(saved.id, saved)
    return delay(saved)
  },
}

export const authApi = env.isMocked('auth') ? mock : real