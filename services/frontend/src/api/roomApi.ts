// house-service · FT-01 → FT-04
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail, haversineKm } from '@/mocks/utils'
import type { Page, PageQuery } from '@/types/api'
import type { RoomDetail, RoomSummary } from '@/types/domain'
import { get } from './http'

export interface RoomSearchQuery extends PageQuery {
  district?: string
  minPrice?: number
  maxPrice?: number
  amenities?: string[]
}

export interface NearbyQuery {
  lat: number
  lng: number
  radiusKm: number
  minPrice?: number
  maxPrice?: number
}

const real = {
  search: (params: RoomSearchQuery) =>
    get<Page<RoomSummary>>('/rooms', { params, paramsSerializer: { indexes: null } }),
  nearby: (params: NearbyQuery) => get<RoomSummary[]>('/rooms/nearby', { params }),
  getById: (id: string) => get<RoomDetail>(`/rooms/${id}`),
}

const inPriceRange = (r: RoomSummary, min?: number, max?: number) =>
  (min == null || r.price >= min) && (max == null || r.price <= max)

const mock: typeof real = {
  search: ({ minPrice, maxPrice, page = 0, size = 20 }) => {
    const all = db.rooms.filter((r) => inPriceRange(r, minPrice, maxPrice))
    return delay({
      content: all.slice(page * size, (page + 1) * size),
      totalElements: all.length,
      totalPages: Math.ceil(all.length / size),
      number: page,
      size,
    })
  },
  // Lọc theo bán kính bằng Haversine ngay trên trình duyệt, kết quả xếp theo khoảng cách tăng dần
  nearby: ({ lat, lng, radiusKm, minPrice, maxPrice }) =>
    delay(
      db.rooms
        .map((r) => ({ ...r, distanceKm: haversineKm(lat, lng, r.latitude, r.longitude) }))
        .filter((r) => r.distanceKm <= radiusKm && inPriceRange(r, minPrice, maxPrice))
        .sort((a, b) => a.distanceKm - b.distanceKm),
    ),
  getById: (id) => {
    const room = db.rooms.find((r) => r.id === id)
    return room ? delay(room) : fail('Không tìm thấy phòng.')
  },
}

export const roomApi = env.isMocked('room') ? mock : real
