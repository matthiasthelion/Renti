// Kiểu dữ liệu nghiệp vụ dùng chung. Đồng bộ với DTO của backend khi API đã chốt.

export type Role = 'TENANT' | 'LANDLORD' | 'ADMIN'

export interface CurrentUser {
  id: number
  email: string
  fullName: string
  role: Role
  avatarUrl?: string
}

export interface AuthTokens {
  accessToken: string
  refreshToken: string
}

export interface LoginResponse extends AuthTokens {
  user: CurrentUser
}

export type RoomStatus = 'VACANT' | 'RENTED' | 'MAINTENANCE'
export type ListingStatus = 'DRAFT' | 'PENDING' | 'APPROVED' | 'REJECTED'

export interface RoomSummary {
  id: number
  title: string
  price: number
  areaM2: number
  address: string
  latitude: number
  longitude: number
  thumbnailUrl?: string
  distanceKm?: number
}

export interface RoomDetail extends RoomSummary {
  deposit: number
  maxOccupants: number
  description: string
  electricPrice: number
  waterPrice: number
  serviceFee: number
  images: string[]
  amenities: string[]
  status: RoomStatus
  landlord: { id: number; fullName: string; phone?: string }
}

export type AppointmentStatus = 'PENDING' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED' | 'DONE'

export interface Appointment {
  id: number
  roomId: number
  roomTitle: string
  scheduledAt: string
  note?: string
  status: AppointmentStatus
}

export type ContractStatus = 'ACTIVE' | 'EXPIRED' | 'TERMINATED'

export interface Contract {
  id: number
  code: string
  roomId: number
  roomTitle: string
  startDate: string
  endDate: string
  monthlyRent: number
  deposit: number
  status: ContractStatus
  pdfUrl?: string
}

export type InvoiceStatus = 'UNPAID' | 'PENDING_CONFIRM' | 'PAID' | 'OVERDUE'

export interface Invoice {
  id: number
  code: string
  period: string // YYYY-MM
  roomTitle: string
  roomFee: number
  electricFee: number
  waterFee: number
  serviceFee: number
  total: number
  dueDate: string
  status: InvoiceStatus
}

export interface AppNotification {
  id: number
  type: string
  title: string
  content: string
  isRead: boolean
  createdAt: string
}
