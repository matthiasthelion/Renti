import type React from 'react'
import { createBrowserRouter, Navigate } from 'react-router'
import { RequireRole } from '@/auth/RequireRole'
import { PageLoading } from '@/components/PageLoading'
import { DashboardLayout } from '@/layouts/DashboardLayout'
import { PublicLayout } from '@/layouts/PublicLayout'
import ForgotPasswordPage from '@/pages/public/ForgotPasswordPage'
import HomePage from '@/pages/public/HomePage'
import LoginPage from '@/pages/public/LoginPage'
import RegisterPage from '@/pages/public/RegisterPage'
import RoomDetailPage from '@/pages/public/RoomDetailPage'
import { ForbiddenPage, NotFoundPage } from '@/pages/public/StatusPages'
import ResetPasswordPage from '@/pages/public/ResetPasswordPage'
import VerifyEmailPage from '@/pages/public/VerifyEmailPage'

// Trang trong khu quản lý được tải khi cần (code splitting) để trang chủ mở nhanh hơn
const page = (load: () => Promise<{ default: React.ComponentType }>) => async () => ({
  Component: (await load()).default,
})

export const router = createBrowserRouter([
  // ---- Khách (không cần đăng nhập) ----
  {
    element: <PublicLayout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'rooms/:id', element: <RoomDetailPage /> },
      { path: 'login', element: <LoginPage /> },
      { path: 'register', element: <RegisterPage /> },
      { path: 'forgot-password', element: <ForgotPasswordPage /> },
      { path: 'reset-password', element: <ResetPasswordPage /> },
      { path: 'verify-email', element: <VerifyEmailPage /> },
      { path: '403', element: <ForbiddenPage /> },
    ],
  },

  // ---- Người thuê ----
  {
    path: 'tenant',
    element: <RequireRole roles={['TENANT']} />,
    hydrateFallbackElement: <PageLoading />,
    children: [
      {
        element: <DashboardLayout role="TENANT" />,
        children: [
          { index: true, element: <Navigate to="appointments" replace /> },
          { path: 'appointments', lazy: page(() => import('@/pages/tenant/AppointmentsPage')) },
          { path: 'contracts', lazy: page(() => import('@/pages/tenant/ContractsPage')) },
          { path: 'invoices', lazy: page(() => import('@/pages/tenant/InvoicesPage')) },
          { path: 'notifications', lazy: page(() => import('@/pages/shared/NotificationsPage')) },
          { path: 'profile', lazy: page(() => import('@/pages/shared/ProfilePage')) },
        ],
      },
    ],
  },

  // ---- Chủ trọ ----
  {
    path: 'landlord',
    element: <RequireRole roles={['LANDLORD']} />,
    hydrateFallbackElement: <PageLoading />,
    children: [
      {
        element: <DashboardLayout role="LANDLORD" />,
        children: [
          { index: true, lazy: page(() => import('@/pages/landlord/DashboardPage')) },
          { path: 'boarding-houses', lazy: page(() => import('@/pages/landlord/BoardingHousesPage')) },
          { path: 'rooms', lazy: page(() => import('@/pages/landlord/RoomsPage')) },
          { path: 'appointments', lazy: page(() => import('@/pages/landlord/AppointmentsPage')) },
          { path: 'contracts', lazy: page(() => import('@/pages/landlord/ContractsPage')) },
          { path: 'meter-readings', lazy: page(() => import('@/pages/landlord/MeterReadingsPage')) },
          { path: 'invoices', lazy: page(() => import('@/pages/landlord/InvoicesPage')) },
          { path: 'reports', lazy: page(() => import('@/pages/landlord/ReportsPage')) },
          { path: 'notifications', lazy: page(() => import('@/pages/shared/NotificationsPage')) },
          { path: 'profile', lazy: page(() => import('@/pages/shared/ProfilePage')) },
        ],
      },
    ],
  },

  // ---- Quản trị viên ----
  {
    path: 'admin',
    element: <RequireRole roles={['ADMIN']} />,
    hydrateFallbackElement: <PageLoading />,
    children: [
      {
        element: <DashboardLayout role="ADMIN" />,
        children: [
          { index: true, element: <Navigate to="listings" replace /> },
          { path: 'listings', lazy: page(() => import('@/pages/admin/ListingsPage')) },
          { path: 'users', lazy: page(() => import('@/pages/admin/UsersPage')) },
          { path: 'amenities', lazy: page(() => import('@/pages/admin/AmenitiesPage')) },
          { path: 'stats', lazy: page(() => import('@/pages/admin/StatsPage')) },
        ],
      },
    ],
  },

  { path: '*', element: <NotFoundPage /> },
])
