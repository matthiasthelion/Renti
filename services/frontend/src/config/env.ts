// Đọc biến môi trường Vite (khai báo trong .env, xem .env.example)

/** Tên các nhóm API, trùng với tên file trong src/api (bỏ đuôi Api) */
export type ApiModule = 'auth' | 'amenity' | 'boardingHouse' | 'landlordRoom' | 'listing' | 'room' | 'appointment' | 'contract' | 'invoice' | 'notification'

const useMock = (import.meta.env.VITE_USE_MOCK ?? 'true') === 'true'

/** Các nhóm đã có backend thật, ví dụ VITE_REAL_APIS=auth,room */
const realApis = new Set(
  (import.meta.env.VITE_REAL_APIS ?? '')
    .split(',')
    .map((s: string) => s.trim())
    .filter(Boolean),
)

export const env = {
  /**
   * true  → dùng dữ liệu giả lập trong src/mocks, trừ các nhóm liệt kê trong VITE_REAL_APIS
   * false → mọi nhóm đều gọi API thật qua API Gateway
   */
  useMock,
  /** Nhóm API này có đang dùng dữ liệu giả lập không */
  isMocked: (module: ApiModule) => useMock && !realApis.has(module),
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL ?? '/api/v1',
  mapDefaultCenter: [
    Number(import.meta.env.VITE_MAP_DEFAULT_LAT ?? 10.7769),
    Number(import.meta.env.VITE_MAP_DEFAULT_LNG ?? 106.7009),
  ] as [number, number],
  mapDefaultRadiusKm: Number(import.meta.env.VITE_MAP_DEFAULT_RADIUS_KM ?? 3),
}