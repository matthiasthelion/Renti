import { Navigate, Outlet, useLocation } from 'react-router'
import type { Role } from '@/types/domain'
import { useAuth } from './AuthContext'

/** Chặn route theo vai trò. Chưa đăng nhập → /login; sai vai trò → /403 */
export function RequireRole({ roles }: { roles: Role[] }) {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (!roles.includes(user.role)) return <Navigate to="/403" replace />
  return <Outlet />
}
