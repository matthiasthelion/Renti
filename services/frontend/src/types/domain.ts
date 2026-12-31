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
export type WaterPricing = 'PER_M3' | 'PER_PERSON'

/** FL-01: khu trọ của chủ trọ (house-service). Trường ngân hàng vắng mặt khi chưa khai */
export interface BoardingHouse {
  id: string
  name: string
  address: string
  provinceCode: string
  wardCode: string
  latitude: number
  longitude: number
  electricPrice: number
  waterPrice: number
  waterPricing: WaterPricing
  serviceFee: number
  bankBin?: string
  bankAccountNo?: string
  bankAccountName?: string
  roomCount: number
  createdAt: string
  updatedAt: string
}

/** POST/PUT khu trọ: gửi đủ trường; ba trường ngân hàng null nghĩa là không khai.
 * Chủ trọ không khai ngân hàng được hiểu là nhận tiền thuê bằng tiền mặt.
 */
export interface BoardingHouseRequest {
  name: string
  address: string
  provinceCode: string
  wardCode: string
  latitude: number
  longitude: number
  electricPrice: number
  waterPrice: number
  waterPricing: WaterPricing
  serviceFee: number
  bankBin: string | null
  bankAccountNo: string | null
  bankAccountName: string | null
}

export interface RoomImage {
  id: string
  url: string
  sortOrder: number
}

/** FL-02, FL-03: phòng trong trang quản lý của chủ trọ */
export interface LandlordRoom {
  id: string
  boardingHouseId: string
  /** RoomResponse luôn trả; dữ liệu giả lập của trang chủ trọ không cần */
  boardingHouseName?: string
  roomNumber: string
  title: string
  areaM2: number
  price: number
  deposit: number
  maxOccupants: number
  description?: string
  status: RoomStatus
  listingStatus: ListingStatus
  rejectReason?: string
  submittedAt?: string
  publishedAt?: string
  images: RoomImage[]
  amenities: Amenity[]
  createdAt: string
  updatedAt: string
}

export interface RoomRequest {
  boardingHouseId?: string
  roomNumber: string
  title: string
  areaM2: number
  price: number
  deposit: number
  maxOccupants: number
  description: string | null
  amenityIds: string[]
}

/** FA-01: một dòng trong hàng chờ kiểm duyệt, khớp record ListingSummary của house-service */
export interface ListingSummary {
  /** Id phòng (Snowflake, dạng chuỗi) */
  id: string
  title: string
  roomNumber: string
  price: number
  areaM2: number
  /** Ảnh đầu tiên của phòng; vắng mặt khi phòng chưa có ảnh */
  thumbnailUrl?: string
  boardingHouseName: string
  /** Số nhà, tên đường của khu trọ (chưa gồm phường, tỉnh) */
  address: string
  landlordId: string
  listingStatus: ListingStatus
  rejectReason?: string
  submittedAt?: string
  reviewedAt?: string
}

/**
 * FA-01: chi tiết tin để Admin đối chiếu trước khi duyệt (GET /admin/listings/{id}).
 * Khớp record ListingDetail của house-service: phòng nằm trong `room`, vị trí khu trọ ở ngoài.
 */
export interface ListingDetail {
  room: LandlordRoom
  landlordId: string
  /** Số nhà, tên đường của khu trọ */
  address: string
  provinceCode: string
  wardCode: string
  latitude: number
  longitude: number
}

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
