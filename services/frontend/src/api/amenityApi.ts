// house-service · FA-04 danh mục tiện ích
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail, nextId } from '@/mocks/utils'
import type { AdminAmenity, Amenity } from '@/types/domain'
import { del, get, post, put } from './http'

export interface AmenityRequest {
  name: string
  icon: string
}

const real = {
  /** Công khai: form phòng của chủ trọ, bộ lọc tìm kiếm */
  list: () => get<Amenity[]>('/amenities'),
  adminList: () => get<AdminAmenity[]>('/admin/amenities'),
  create: (body: AmenityRequest) => post<AdminAmenity>('/admin/amenities', body),
  update: (id: string, body: AmenityRequest) => put<AdminAmenity>(`/admin/amenities/${id}`, body),
  remove: (id: string) => del<void>(`/admin/amenities/${id}`),
}

// ---- Giả lập: danh mục giống dữ liệu seed V2 của house-service ----
const seedIcons: Record<string, string> = {
  'Máy lạnh': 'air-conditioner',
  'WC riêng': 'private-bathroom',
  'Chỗ để xe': 'parking',
  'Wi-Fi': 'wifi',
  'Máy nước nóng': 'water-heater',
  'Giờ giấc tự do': 'free-hours',
  'Tủ lạnh': 'fridge',
  'Máy giặt': 'washing-machine',
  'Ban công': 'balcony',
  'Bếp nấu ăn': 'kitchen',
  'Thang máy': 'elevator',
  'Camera an ninh': 'security-camera',
}

let catalog: AdminAmenity[] = Object.entries(seedIcons).map(([name, icon]) => ({
  id: nextId(),
  name,
  icon,
  roomCount: 0,
  createdAt: '2026-12-28T09:00:00Z',
}))

/** Số phòng giả lập đang dùng tiện ích (phòng mẫu lưu tiện ích theo tên) */
const usage = (name: string) => db.rooms.filter((r) => r.amenities.includes(name)).length
const sameName = (a: string, b: string) => a.trim().toLowerCase() === b.trim().toLowerCase()
const byName = (a: Amenity, b: Amenity) => a.name.localeCompare(b.name, 'vi')

const mock: typeof real = {
  list: () => delay(catalog.map(({ id, name, icon }) => ({ id, name, icon })).sort(byName)),
  adminList: () => delay(catalog.map((a) => ({ ...a, roomCount: usage(a.name) })).sort(byName)),
  create: ({ name, icon }) => {
    if (catalog.some((a) => sameName(a.name, name))) {
      return fail(`Đã có tiện ích "${name.trim()}"`, 'AMENITY_NAME_EXISTS')
    }
    const created = { id: nextId(), name: name.trim(), icon, roomCount: 0, createdAt: new Date().toISOString() }
    catalog = [...catalog, created]
    return delay(created)
  },
  update: (id, { name, icon }) => {
    if (catalog.some((a) => a.id !== id && sameName(a.name, name))) {
      return fail(`Đã có tiện ích "${name.trim()}"`, 'AMENITY_NAME_EXISTS')
    }
    const current = catalog.find((a) => a.id === id)
    if (!current) return fail('Không tìm thấy tiện ích', 'AMENITY_NOT_FOUND')
    const updated = { ...current, name: name.trim(), icon, roomCount: usage(current.name) }
    catalog = catalog.map((a) => (a.id === id ? updated : a))
    return delay(updated)
  },
  remove: (id) => {
    const current = catalog.find((a) => a.id === id)
    if (!current) return fail('Không tìm thấy tiện ích', 'AMENITY_NOT_FOUND')
    const inUse = usage(current.name)
    if (inUse > 0) {
      return fail(`Tiện ích đang được ${inUse} phòng sử dụng, hãy sửa tên thay vì xóa`, 'AMENITY_IN_USE')
    }
    catalog = catalog.filter((a) => a.id !== id)
    return delay(undefined)
  },
}

export const amenityApi = env.isMocked('amenity') ? mock : real