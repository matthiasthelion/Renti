// house-service · FL-01 quản lý khu trọ của chủ trọ
import { env } from '@/config/env'
import { delay, fail, nextId } from '@/mocks/utils'
import { landlordStore } from '@/mocks/landlordStore'
import type { BoardingHouse, BoardingHouseRequest } from '@/types/domain'
import { normalizeAccountName } from '@/utils/banks'
import { del, get, post, put } from './http'

const real = {
  list: () => get<BoardingHouse[]>('/landlord/boarding-houses'),
  get: (id: string) => get<BoardingHouse>(`/landlord/boarding-houses/${id}`),
  create: (body: BoardingHouseRequest) => post<BoardingHouse>('/landlord/boarding-houses', body),
  update: (id: string, body: BoardingHouseRequest) => put<BoardingHouse>(`/landlord/boarding-houses/${id}`, body),
  remove: (id: string) => del<void>(`/landlord/boarding-houses/${id}`),
}

// ---- Giả lập: cùng quy tắc với BoardingHouseService ----
const withCount = (h: BoardingHouse): BoardingHouse => ({
  ...h,
  roomCount: landlordStore.rooms.filter((r) => r.boardingHouseId === h.id).length,
})

/** Ba trường ngân hàng: khai đủ cả ba hoặc bỏ trống cả ba */
function bankFields(body: BoardingHouseRequest) {
  const parts = [body.bankBin, body.bankAccountNo, body.bankAccountName].map((v) => v?.trim() || null)
  const filled = parts.filter(Boolean).length
  if (filled === 0) return { ok: true as const, bank: {} }
  if (filled < 3) return { ok: false as const }
  return {
    ok: true as const,
    bank: { bankBin: parts[0]!, bankAccountNo: parts[1]!, bankAccountName: normalizeAccountName(parts[2]!) },
  }
}

const notFound = () => fail('Không tìm thấy khu trọ', 'BOARDING_HOUSE_NOT_FOUND')

const mock: typeof real = {
  list: () =>
    delay([...landlordStore.houses].sort((a, b) => b.createdAt.localeCompare(a.createdAt)).map(withCount)),
  get: (id) => {
    const house = landlordStore.houses.find((h) => h.id === id)
    return house ? delay(withCount(house)) : notFound()
  },
  create: (body) => {
    const bank = bankFields(body)
    if (!bank.ok) return fail('Cần khai đủ ngân hàng, số tài khoản và tên chủ tài khoản', 'BANK_ACCOUNT_INCOMPLETE')
    const now = new Date().toISOString()
    const { bankBin: _b, bankAccountNo: _n, bankAccountName: _a, ...rest } = body
    const created: BoardingHouse = { ...rest, ...bank.bank, id: nextId(), roomCount: 0, createdAt: now, updatedAt: now }
    landlordStore.houses = [...landlordStore.houses, created]
    return delay(created)
  },
  update: (id, body) => {
    const current = landlordStore.houses.find((h) => h.id === id)
    if (!current) return notFound()
    const bank = bankFields(body)
    if (!bank.ok) return fail('Cần khai đủ ngân hàng, số tài khoản và tên chủ tài khoản', 'BANK_ACCOUNT_INCOMPLETE')
    const { bankBin: _b, bankAccountNo: _n, bankAccountName: _a, ...rest } = body
    const updated: BoardingHouse = {
      ...rest,
      ...bank.bank,
      id,
      roomCount: 0,
      createdAt: current.createdAt,
      updatedAt: new Date().toISOString(),
    }
    landlordStore.houses = landlordStore.houses.map((h) => (h.id === id ? updated : h))
    return delay(withCount(updated))
  },
  remove: (id) => {
    if (!landlordStore.houses.some((h) => h.id === id)) return notFound()
    if (landlordStore.rooms.some((r) => r.boardingHouseId === id && r.status === 'RENTED')) {
      return fail('Khu trọ còn phòng đang cho thuê, không thể xóa', 'BOARDING_HOUSE_HAS_RENTED_ROOMS')
    }
    landlordStore.houses = landlordStore.houses.filter((h) => h.id !== id)
    landlordStore.rooms = landlordStore.rooms.filter((r) => r.boardingHouseId !== id)
    return delay(undefined)
  },
}

export const boardingHouseApi = env.isMocked('boardingHouse') ? mock : real