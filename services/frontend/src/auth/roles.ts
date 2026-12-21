import type { Role } from '@/types/domain'

/** Trang chủ của từng vai trò sau khi đăng nhập */
export const homePathByRole: Record<Role, string> = {
  TENANT: '/tenant',
  LANDLORD: '/landlord',
  ADMIN: '/admin',
}
