import type { AppointmentStatus, ContractStatus, InvoiceStatus, ListingStatus, RoomStatus } from '@/types/domain'

// Nhãn tiếng Việt và màu Tag cho các trạng thái
export const appointmentStatus: Record<AppointmentStatus, { label: string; color: string }> = {
  PENDING: { label: 'Chờ duyệt', color: 'gold' },
  CONFIRMED: { label: 'Đã xác nhận', color: 'green' },
  REJECTED: { label: 'Từ chối', color: 'red' },
  CANCELLED: { label: 'Đã hủy', color: 'default' },
  DONE: { label: 'Đã xem phòng', color: 'blue' },
}

export const contractStatus: Record<ContractStatus, { label: string; color: string }> = {
  ACTIVE: { label: 'Đang hiệu lực', color: 'green' },
  EXPIRED: { label: 'Hết hạn', color: 'default' },
  TERMINATED: { label: 'Đã thanh lý', color: 'red' },
}

export const invoiceStatus: Record<InvoiceStatus, { label: string; color: string }> = {
  UNPAID: { label: 'Chưa thanh toán', color: 'gold' },
  PENDING_CONFIRM: { label: 'Chờ xác nhận', color: 'blue' },
  PAID: { label: 'Đã thanh toán', color: 'green' },
  OVERDUE: { label: 'Quá hạn', color: 'red' },
}

export const roomStatus: Record<RoomStatus, { label: string; color: string }> = {
  VACANT: { label: 'Đang trống', color: 'green' },
  RENTED: { label: 'Đang cho thuê', color: 'blue' },
  MAINTENANCE: { label: 'Đang sửa chữa', color: 'orange' },
}

export const listingStatus: Record<ListingStatus, { label: string; color: string }> = {
  DRAFT: { label: 'Chưa đăng', color: 'default' },
  PENDING: { label: 'Chờ duyệt', color: 'gold' },
  APPROVED: { label: 'Đang hiển thị', color: 'green' },
  REJECTED: { label: 'Bị từ chối', color: 'red' },
}
