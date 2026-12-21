import {
  AppstoreOutlined,
  AuditOutlined,
  BarChartOutlined,
  BellOutlined,
  CalendarOutlined,
  DashboardOutlined,
  FileDoneOutlined,
  FileTextOutlined,
  HomeOutlined,
  ShopOutlined,
  TagsOutlined,
  TeamOutlined,
  ThunderboltOutlined,
  UserOutlined,
} from '@ant-design/icons'
import type { ReactNode } from 'react'
import type { Role } from '@/types/domain'

export interface MenuEntry {
  key: string // đường dẫn route
  label: string
  icon: ReactNode
}

// Menu bên trái cho từng vai trò. Thêm trang mới: thêm route trong router.tsx và một dòng ở đây.
export const menusByRole: Record<Role, MenuEntry[]> = {
  TENANT: [
    { key: '/tenant/appointments', label: 'Lịch hẹn xem phòng', icon: <CalendarOutlined /> },
    { key: '/tenant/contracts', label: 'Hợp đồng', icon: <FileTextOutlined /> },
    { key: '/tenant/invoices', label: 'Hóa đơn & thanh toán', icon: <FileDoneOutlined /> },
    { key: '/tenant/notifications', label: 'Thông báo', icon: <BellOutlined /> },
    { key: '/tenant/profile', label: 'Hồ sơ cá nhân', icon: <UserOutlined /> },
  ],
  LANDLORD: [
    { key: '/landlord', label: 'Tổng quan', icon: <DashboardOutlined /> },
    { key: '/landlord/boarding-houses', label: 'Khu trọ', icon: <ShopOutlined /> },
    { key: '/landlord/rooms', label: 'Phòng & tin đăng', icon: <HomeOutlined /> },
    { key: '/landlord/appointments', label: 'Lịch hẹn', icon: <CalendarOutlined /> },
    { key: '/landlord/contracts', label: 'Hợp đồng', icon: <FileTextOutlined /> },
    { key: '/landlord/meter-readings', label: 'Chốt điện nước', icon: <ThunderboltOutlined /> },
    { key: '/landlord/invoices', label: 'Hóa đơn', icon: <FileDoneOutlined /> },
    { key: '/landlord/reports', label: 'Thống kê', icon: <BarChartOutlined /> },
    { key: '/landlord/notifications', label: 'Thông báo', icon: <BellOutlined /> },
    { key: '/landlord/profile', label: 'Hồ sơ cá nhân', icon: <UserOutlined /> },
  ],
  ADMIN: [
    { key: '/admin/listings', label: 'Kiểm duyệt tin đăng', icon: <AuditOutlined /> },
    { key: '/admin/users', label: 'Tài khoản', icon: <TeamOutlined /> },
    { key: '/admin/amenities', label: 'Danh mục tiện ích', icon: <TagsOutlined /> },
    { key: '/admin/stats', label: 'Thống kê hệ thống', icon: <AppstoreOutlined /> },
  ],
}

export const roleLabel: Record<Role, string> = {
  TENANT: 'Người thuê',
  LANDLORD: 'Chủ trọ',
  ADMIN: 'Quản trị viên',
}
