// Kiểu dữ liệu nghiệp vụ dùng chung. Đồng bộ với DTO của backend khi API đã chốt.
// Mọi id là Snowflake ID (khoảng 18 chữ số, vượt quá Number.MAX_SAFE_INTEGER) nên backend trả về dạng chuỗi.

export type Role = 'TENANT' | 'LANDLORD' | 'ADMIN'

export interface CurrentUser {
  id: string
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

export type UserStatus = 'UNVERIFIED' | 'ACTIVE' | 'LOCKED'

export type IdDocumentType =
  | 'VN_CITIZEN_ID'
  | 'VN_DRIVING_LICENSE_PET'
  | 'VN_DRIVING_LICENSE_PAPER'
  | 'VN_PASSPORT'
  | 'INTERNATIONAL_DRIVING_PERMIT'
  | 'FOREIGN_PASSPORT'

/** GET /me/profile. Backend bỏ các trường null khỏi JSON nên đều có thể vắng mặt */
export interface Profile {
  id: string
  email: string
  fullName: string
  phone?: string
  avatarUrl?: string
  idDocumentType?: IdDocumentType
  idDocumentNumber?: string
  idDocumentCountry?: string
  role: Role
  status: UserStatus
  createdAt: string
}

/** PUT /me/profile: gửi đủ các trường, null nghĩa là xóa */
export interface UpdateProfileRequest {
  fullName: string
  phone: string | null
  avatarUrl: string | null
  idDocumentType: IdDocumentType | null
  idDocumentNumber: string | null
  idDocumentCountry: string | null
}

/** Tiện ích của phòng (FA-04). icon là khóa ngắn, AmenityIcon đổi thành biểu tượng */
export interface Amenity {
  id: string
  name: string
  icon: string
}

/** Dòng trong trang Admin: thêm số phòng đang dùng để biết tiện ích nào xóa được */
export interface AdminAmenity extends Amenity {
  roomCount: number
  createdAt: string
}

export type RoomStatus = 'VACANT' | 'RENTED' | 'MAINTENANCE'
export type ListingStatus = 'DRAFT' | 'PENDING' | 'APPROVED' | 'REJECTED'

export interface RoomSummary {
  id: string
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
  landlord: { id: string; fullName: string; phone?: string }
}

export type AppointmentStatus = 'PENDING' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED' | 'DONE'

export interface Appointment {
  id: string
  roomId: string
  roomTitle: string
  scheduledAt: string
  note?: string
  status: AppointmentStatus
}

export type ContractStatus = 'ACTIVE' | 'EXPIRED' | 'TERMINATED'

export interface Contract {
  id: string
  code: string
  roomId: string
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
  id: string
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
  id: string
  type: string
  title: string
  content: string
  isRead: boolean
  createdAt: string
}
