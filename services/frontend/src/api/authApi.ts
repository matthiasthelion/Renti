// identity-service · FC-01 → FC-04
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail } from '@/mocks/utils'
import type { CurrentUser, LoginResponse, Role } from '@/types/domain'
import { get, post, put } from './http'

export interface RegisterRequest {
  fullName: string
  email: string
  phone: string
  password: string
  role: Exclude<Role, 'ADMIN'>
}

type Profile = CurrentUser & { phone?: string; idCardNumber?: string }

const real = {
  login: (body: { email: string; password: string }) => post<LoginResponse>('/auth/login', body),
  register: (body: RegisterRequest) => post<void>('/auth/register', body),
  forgotPassword: (email: string) => post<void>('/auth/forgot-password', { email }),
  resetPassword: (body: { token: string; newPassword: string }) => post<void>('/auth/reset-password', body),
  getProfile: () => get<Profile>('/me/profile'),
  updateProfile: (body: Partial<Profile>) => put<CurrentUser>('/me/profile', body),
}

const mock: typeof real = {
  login: ({ email, password }) => {
    const user = db.users.find((u) => u.email === email.trim().toLowerCase())
    if (!user || password !== db.demoPassword) return fail('Email hoặc mật khẩu không đúng.')
    return delay({ accessToken: `mock-access-${user.id}`, refreshToken: `mock-refresh-${user.id}`, user })
  },
  register: () => delay(undefined),
  forgotPassword: () => delay(undefined),
  resetPassword: () => delay(undefined),
  getProfile: () => delay({ ...db.users[0], phone: '0912345678' }),
  updateProfile: (body) => delay({ ...db.users[0], ...body }),
}

export const authApi = env.useMock ? mock : real
