import type { Role } from '@/types/domain'

/** Trang chủ của từng vai trò sau khi đăng nhập */
export const homePathByRole: Record<Role, string> = {
  TENANT: '/tenant',
  LANDLORD: '/landlord',
  ADMIN: '/admin',
}

/**
 * Trang cần quay lại sau đăng nhập, nếu vai trò mới được vào; không thì về trang của vai trò.
 * Ví dụ: chủ trọ đăng xuất ở /landlord/rooms, Admin đăng nhập ngay sau đó → /admin (không phải /403).
 */
export function afterLoginPath(role: Role, from?: string) {
  if (!from) return homePathByRole[role]
  const areaOfFrom = Object.values(homePathByRole).find((home) => from === home || from.startsWith(`${home}/`))
  return !areaOfFrom || areaOfFrom === homePathByRole[role] ? from : homePathByRole[role]
}