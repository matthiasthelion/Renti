// house-service · FA-01 Admin kiểm duyệt tin đăng (FL-03 phía chủ trọ ở landlordRoomApi)
import { env } from '@/config/env'
import { landlordStore } from '@/mocks/landlordStore'
import { delay, fail } from '@/mocks/utils'
import type { Page } from '@/types/api'
import type { BoardingHouse, LandlordRoom, ListingDetail, ListingStatus, ListingSummary } from '@/types/domain'
import { get, post } from './http'

/** Khóa cache của trang kiểm duyệt (danh sách theo trạng thái, số tin chờ) */
export const LISTINGS_KEY = ['admin', 'listings']

/** Lý do từ chối: giống RejectListingRequest (10–500 ký tự) */
export const REJECT_REASON = { min: 10, max: 500 }

/** Trạng thái Admin lọc được; DRAFT là tin chủ trọ chưa gửi nên không có ở đây */
export type ReviewStatus = Exclude<ListingStatus, 'DRAFT'>

const real = {
  /** Chờ duyệt: tin gửi sớm nhất lên đầu; đã duyệt / bị từ chối: duyệt gần nhất lên đầu */
  list: (status: ReviewStatus, page: number, size: number) =>
    get<Page<ListingSummary>>('/admin/listings', { params: { status, page, size } }),
  get: (roomId: string) => get<ListingDetail>(`/admin/listings/${roomId}`),
  // Trang không đọc kết quả duyệt / từ chối (tải lại danh sách), nên không ràng buộc kiểu trả về
  approve: (roomId: string) => post<unknown>(`/admin/listings/${roomId}/approve`),
  reject: (roomId: string, reason: string) => post<unknown>(`/admin/listings/${roomId}/reject`, { reason }),
}

// ---- Giả lập ----
// Tin của chủ trọ demo lấy thẳng từ landlordStore: chủ trọ gửi tin ở tab này,
// đăng nhập Admin (không tải lại trang) là thấy trong hàng chờ, duyệt xong chủ trọ thấy kết quả.
// Thêm vài tin của chủ trọ khác để hàng chờ có dữ liệu ngay từ đầu.

const hoursAgo = (h: number) => new Date(Date.now() - h * 3_600_000).toISOString()

const others: ListingDetail[] = [
  {
    room: {
      id: '8001',
      boardingHouseId: '5101',
      boardingHouseName: 'Nhà trọ Hoa Sứ',
      roomNumber: 'A2',
      title: 'Phòng mới xây, có gác, cửa sổ lớn',
      areaM2: 22,
      price: 3800000,
      deposit: 3800000,
      maxOccupants: 2,
      description: 'Phòng mới xây năm 2026, có gác lửng, cửa sổ lớn hướng đông. Gần chợ Bến Thành 5 phút đi bộ.',
      status: 'VACANT',
      listingStatus: 'PENDING',
      submittedAt: hoursAgo(26),
      images: [
        { id: '9001', url: 'https://picsum.photos/seed/rentiA2a/800/600', sortOrder: 0 },
        { id: '9002', url: 'https://picsum.photos/seed/rentiA2b/800/600', sortOrder: 1 },
      ],
      amenities: [{ id: 'm-wifi', name: 'Wi-Fi', icon: 'wifi' }],
      createdAt: hoursAgo(30),
      updatedAt: hoursAgo(26),
    },
    landlordId: '21',
    address: '45 Lý Tự Trọng',
    provinceCode: '79',
    wardCode: '26743',
    latitude: 10.7745,
    longitude: 106.6988,
  },
  {
    room: {
      id: '8002',
      boardingHouseId: '5102',
      boardingHouseName: 'Ký túc xá mini Phạm Ngũ Lão',
      roomNumber: '305',
      title: 'Cho thuê phòng giá rẻ, liên hệ Zalo 09xx',
      areaM2: 12,
      price: 1500000,
      deposit: 1500000,
      maxOccupants: 1,
      description: 'Liên hệ Zalo 09xx để xem phòng, không nghe máy.',
      status: 'VACANT',
      listingStatus: 'PENDING',
      submittedAt: hoursAgo(3),
      images: [{ id: '9003', url: 'https://picsum.photos/seed/renti305/800/600', sortOrder: 0 }],
      amenities: [],
      createdAt: hoursAgo(5),
      updatedAt: hoursAgo(3),
    },
    landlordId: '22',
    address: '200 Phạm Ngũ Lão',
    provinceCode: '79',
    wardCode: '26743',
    latitude: 10.7681,
    longitude: 106.6932,
  },
]

/** Thời điểm duyệt của từng tin (RoomResponse không có trường này, ListingSummary thì có) */
const reviewedAt: Record<string, string> = {}

const fromStore = (room: LandlordRoom, house: BoardingHouse): ListingDetail => ({
  room: { ...room, boardingHouseName: house.name },
  landlordId: '2',
  address: house.address,
  provinceCode: house.provinceCode,
  wardCode: house.wardCode,
  latitude: house.latitude,
  longitude: house.longitude,
})

function all(): ListingDetail[] {
  const mine = landlordStore.rooms.flatMap((r) => {
    const house = landlordStore.houses.find((h) => h.id === r.boardingHouseId)
    return house ? [fromStore(r, house)] : []
  })
  return [...others, ...mine].filter((d) => d.room.listingStatus !== 'DRAFT')
}

/** Giống ListingSummary.from(Room) */
const toSummary = ({ room, address, landlordId }: ListingDetail): ListingSummary => ({
  id: room.id,
  title: room.title,
  roomNumber: room.roomNumber,
  price: room.price,
  areaM2: room.areaM2,
  thumbnailUrl: room.images[0]?.url,
  boardingHouseName: room.boardingHouseName ?? '',
  address,
  landlordId,
  listingStatus: room.listingStatus,
  rejectReason: room.rejectReason,
  submittedAt: room.submittedAt,
  reviewedAt: reviewedAt[room.id] ?? (room.listingStatus === 'APPROVED' ? room.publishedAt : undefined),
})

/** Ghi kết quả duyệt vào đúng nơi lưu: tin chủ trọ demo hay tin giả lập khác */
function review(roomId: string, change: { status: 'APPROVED' | 'REJECTED'; reason?: string }) {
  const now = new Date().toISOString()
  reviewedAt[roomId] = now
  const apply = (r: LandlordRoom): LandlordRoom => ({
    ...r,
    listingStatus: change.status,
    rejectReason: change.reason,
    publishedAt: change.status === 'APPROVED' ? now : undefined,
    updatedAt: now,
  })
  const other = others.find((o) => o.room.id === roomId)
  if (other) other.room = apply(other.room)
  else landlordStore.rooms = landlordStore.rooms.map((r) => (r.id === roomId ? apply(r) : r))
}

const findDetail = (roomId: string) => all().find((d) => d.room.id === roomId)
const notFound = () => fail('Không tìm thấy tin', 'ROOM_NOT_FOUND')
const notPending = () => fail('Tin này không còn ở trạng thái chờ duyệt', 'LISTING_NOT_PENDING')

const mock: typeof real = {
  list: (status, page, size) => {
    const rows = all()
      .map(toSummary)
      .filter((l) => l.listingStatus === status)
      .sort((a, b) =>
        status === 'PENDING'
          ? (a.submittedAt ?? '').localeCompare(b.submittedAt ?? '')
          : (b.reviewedAt ?? '').localeCompare(a.reviewedAt ?? ''),
      )
    return delay({
      content: rows.slice(page * size, page * size + size),
      totalElements: rows.length,
      totalPages: Math.max(1, Math.ceil(rows.length / size)),
      number: page,
      size,
    })
  },
  get: (roomId) => {
    const detail = findDetail(roomId)
    return detail ? delay(detail) : notFound()
  },
  approve: (roomId) => {
    const detail = findDetail(roomId)
    if (!detail) return notFound()
    if (detail.room.listingStatus !== 'PENDING') return notPending()
    review(roomId, { status: 'APPROVED' })
    return delay(findDetail(roomId))
  },
  reject: (roomId, reason) => {
    const detail = findDetail(roomId)
    if (!detail) return notFound()
    if (detail.room.listingStatus !== 'PENDING') return notPending()
    const trimmed = reason.trim()
    if (trimmed.length < REJECT_REASON.min || trimmed.length > REJECT_REASON.max) {
      return fail(`Lý do từ chối cần ${REJECT_REASON.min} đến ${REJECT_REASON.max} ký tự`, 'VALIDATION_ERROR')
    }
    review(roomId, { status: 'REJECTED', reason: trimmed })
    return delay(findDetail(roomId))
  },
}

export const listingApi = env.isMocked('listing') ? mock : real