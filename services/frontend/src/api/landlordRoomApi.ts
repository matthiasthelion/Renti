// house-service · FL-02 quản lý phòng, ảnh (Cloudinary) · FL-03 gửi tin chờ duyệt
import { env } from '@/config/env'
import { landlordStore } from '@/mocks/landlordStore'
import { delay, fail, nextId } from '@/mocks/utils'
import type { LandlordRoom, RoomRequest, RoomStatus } from '@/types/domain'
import { amenityApi } from './amenityApi'
import { del, get, patch, post, put } from './http'

/** Giới hạn giống RoomService ở house-service */
export const ROOM_IMAGE_LIMITS = {
  maxCount: 10,
  maxBytes: 5 * 1024 * 1024,
  types: ['image/jpeg', 'image/png', 'image/webp'],
}

const base = '/landlord/rooms'

const real = {
  list: (boardingHouseId: string) => get<LandlordRoom[]>(base, { params: { boardingHouseId } }),
  get: (id: string) => get<LandlordRoom>(`${base}/${id}`),
  create: (body: RoomRequest) => post<LandlordRoom>(base, body),
  update: (id: string, body: RoomRequest) => put<LandlordRoom>(`${base}/${id}`, body),
  changeStatus: (id: string, status: RoomStatus) => patch<LandlordRoom>(`${base}/${id}/status`, { status }),
  remove: (id: string) => del<void>(`${base}/${id}`),
  /** Multipart, field "files"; ảnh lớn đi lên Cloudinary nên cho thời gian chờ dài hơn mặc định */
  uploadImages: (id: string, files: File[]) => {
    const form = new FormData()
    files.forEach((f) => form.append('files', f))
    return post<LandlordRoom>(`${base}/${id}/images`, form, { timeout: 120_000 })
  },
  deleteImage: (id: string, imageId: string) => del<LandlordRoom>(`${base}/${id}/images/${imageId}`),
  reorderImages: (id: string, imageIds: string[]) => put<LandlordRoom>(`${base}/${id}/images/order`, { imageIds }),
  submit: (id: string) => post<LandlordRoom>(`${base}/${id}/submit`),
  withdraw: (id: string) => post<LandlordRoom>(`${base}/${id}/withdraw`),
}

// ---- Giả lập: cùng quy tắc và mã lỗi với RoomService ----
const find = (id: string) => landlordStore.rooms.find((r) => r.id === id)
const notFound = () => fail('Không tìm thấy phòng', 'ROOM_NOT_FOUND')

function save(room: LandlordRoom) {
  const updated = { ...room, updatedAt: new Date().toISOString() }
  landlordStore.rooms = landlordStore.rooms.map((r) => (r.id === room.id ? updated : r))
  return updated
}

/** Sửa nội dung tin đang chờ duyệt hoặc đang hiển thị → tin quay về Chưa đăng (Room.contentChanged) */
const contentChanged = (room: LandlordRoom): LandlordRoom =>
  room.listingStatus === 'PENDING' || room.listingStatus === 'APPROVED'
    ? { ...room, listingStatus: 'DRAFT', submittedAt: undefined, publishedAt: undefined }
    : room

/** Tiện ích của phòng mẫu được đối chiếu theo tên với danh mục, để id khớp với ô chọn trong form */
async function withCatalogIds(room: LandlordRoom): Promise<LandlordRoom> {
  const catalog = await amenityApi.list()
  return {
    ...room,
    amenities: room.amenities.map((a) => catalog.find((c) => c.name === a.name) ?? a),
  }
}

async function validate(body: RoomRequest, roomId?: string) {
  const sameNumber = landlordStore.rooms.some(
    (r) =>
      r.id !== roomId &&
      r.boardingHouseId === body.boardingHouseId &&
      r.roomNumber.toLowerCase() === body.roomNumber.trim().toLowerCase(),
  )
  if (sameNumber) return { error: ['Khu trọ đã có phòng số này', 'ROOM_NUMBER_EXISTS'] as [string, string] }
  const catalog = await amenityApi.list()
  const amenities = body.amenityIds.map((id) => catalog.find((c) => c.id === id))
  if (amenities.some((a) => !a)) return { error: ['Có tiện ích không còn trong danh mục', 'UNKNOWN_AMENITY'] as [string, string] }
  return { error: null, amenities: amenities.filter((a) => a !== undefined) }
}

const mock: typeof real = {
  list: async (boardingHouseId) => {
    const rooms = landlordStore.rooms
      .filter((r) => r.boardingHouseId === boardingHouseId)
      .sort((a, b) => a.roomNumber.localeCompare(b.roomNumber, 'vi', { numeric: true }))
    return delay(await Promise.all(rooms.map(withCatalogIds)))
  },
  get: async (id) => {
    const room = find(id)
    return room ? delay(await withCatalogIds(room)) : notFound()
  },
  create: async (body) => {
    if (!landlordStore.houses.some((h) => h.id === body.boardingHouseId)) {
      return fail('Không tìm thấy khu trọ', 'BOARDING_HOUSE_NOT_FOUND')
    }
    const checked = await validate(body)
    if (checked.error) return fail(...checked.error)
    const now = new Date().toISOString()
    const { amenityIds: _ids, boardingHouseId, ...rest } = body
    const created: LandlordRoom = {
      ...rest,
      id: nextId(),
      roomNumber: rest.roomNumber.trim(),
      description: rest.description ?? undefined,
      boardingHouseId: boardingHouseId!,
      status: 'VACANT',
      listingStatus: 'DRAFT',
      images: [],
      amenities: checked.amenities,
      createdAt: now,
      updatedAt: now,
    }
    landlordStore.rooms = [...landlordStore.rooms, created]
    return delay(created)
  },
  update: async (id, body) => {
    const room = find(id)
    if (!room) return notFound()
    if (body.boardingHouseId && body.boardingHouseId !== room.boardingHouseId) {
      return fail('Không thể chuyển phòng sang khu trọ khác', 'CANNOT_MOVE_ROOM')
    }
    const checked = await validate({ ...body, boardingHouseId: room.boardingHouseId }, id)
    if (checked.error) return fail(...checked.error)
    const { amenityIds: _ids, boardingHouseId: _h, ...rest } = body
    return delay(
      save(
        contentChanged({
          ...room,
          ...rest,
          roomNumber: rest.roomNumber.trim(),
          description: rest.description ?? undefined,
          amenities: checked.amenities,
        }),
      ),
    )
  },
  changeStatus: (id, status) => {
    const room = find(id)
    if (!room) return notFound()
    if (status === 'RENTED' || room.status === 'RENTED') {
      return fail('Trạng thái Đang cho thuê do hợp đồng quyết định', 'STATUS_SET_BY_CONTRACT')
    }
    return delay(save({ ...room, status }))
  },
  remove: (id) => {
    const room = find(id)
    if (!room) return notFound()
    if (room.status === 'RENTED') return fail('Phòng đang cho thuê, không thể xóa', 'ROOM_IS_RENTED')
    landlordStore.rooms = landlordStore.rooms.filter((r) => r.id !== id)
    return delay(undefined)
  },
  uploadImages: (id, files) => {
    const room = find(id)
    if (!room) return notFound()
    if (room.images.length + files.length > ROOM_IMAGE_LIMITS.maxCount) {
      return fail(`Mỗi phòng tối đa ${ROOM_IMAGE_LIMITS.maxCount} ảnh`, 'TOO_MANY_IMAGES')
    }
    if (files.some((f) => !ROOM_IMAGE_LIMITS.types.includes(f.type))) {
      return fail('Chỉ nhận ảnh JPEG, PNG hoặc WEBP', 'UNSUPPORTED_IMAGE_TYPE')
    }
    if (files.some((f) => f.size > ROOM_IMAGE_LIMITS.maxBytes)) {
      return fail('Mỗi ảnh tối đa 5 MB', 'IMAGE_TOO_LARGE')
    }
    const added = files.map((f, i) => ({
      id: nextId(),
      url: URL.createObjectURL(f),
      sortOrder: room.images.length + i,
    }))
    return delay(save(contentChanged({ ...room, images: [...room.images, ...added] })), 800)
  },
  deleteImage: (id, imageId) => {
    const room = find(id)
    if (!room) return notFound()
    const images = room.images.filter((img) => img.id !== imageId).map((img, i) => ({ ...img, sortOrder: i }))
    return delay(save(contentChanged({ ...room, images })))
  },
  reorderImages: (id, imageIds) => {
    const room = find(id)
    if (!room) return notFound()
    const sameSet =
      imageIds.length === room.images.length &&
      new Set(imageIds).size === imageIds.length &&
      imageIds.every((imageId) => room.images.some((img) => img.id === imageId))
    if (!sameSet) return fail('Danh sách ảnh không khớp với ảnh của phòng', 'INVALID_IMAGE_ORDER')
    const images = imageIds.map((imageId, i) => ({ ...room.images.find((img) => img.id === imageId)!, sortOrder: i }))
    return delay(save({ ...room, images }))
  },
  submit: (id) => {
    const room = find(id)
    if (!room) return notFound()
    if (room.listingStatus !== 'DRAFT' && room.listingStatus !== 'REJECTED') {
      return fail('Tin này đang chờ duyệt hoặc đang hiển thị', 'LISTING_NOT_SUBMITTABLE')
    }
    if (room.status !== 'VACANT') return fail('Chỉ đăng tin cho phòng đang trống', 'ROOM_NOT_VACANT')
    if (room.images.length === 0) return fail('Cần ít nhất 1 ảnh trước khi gửi tin', 'LISTING_NEEDS_IMAGE')
    return delay(
      save({ ...room, listingStatus: 'PENDING', rejectReason: undefined, submittedAt: new Date().toISOString() }),
    )
  },
  withdraw: (id) => {
    const room = find(id)
    if (!room) return notFound()
    if (room.listingStatus !== 'PENDING' && room.listingStatus !== 'APPROVED') {
      return fail('Tin chưa được gửi hoặc chưa hiển thị', 'LISTING_NOT_PUBLISHED')
    }
    return delay(save({ ...room, listingStatus: 'DRAFT', submittedAt: undefined, publishedAt: undefined }))
  },
}

export const landlordRoomApi = env.isMocked('landlordRoom') ? mock : real