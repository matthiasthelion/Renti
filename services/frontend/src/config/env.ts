// Đọc biến môi trường Vite (khai báo trong .env, xem .env.example)
export const env = {
  /**
   * true  → dùng dữ liệu giả lập trong src/mocks, KHÔNG gọi backend (mặc định khi chưa có backend)
   * false → gọi API thật qua API Gateway
   */
  useMock: (import.meta.env.VITE_USE_MOCK ?? 'true') === 'true',
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL ?? '/api/v1',
  mapDefaultCenter: [
    Number(import.meta.env.VITE_MAP_DEFAULT_LAT ?? 10.7769),
    Number(import.meta.env.VITE_MAP_DEFAULT_LNG ?? 106.7009),
  ] as [number, number],
  mapDefaultRadiusKm: Number(import.meta.env.VITE_MAP_DEFAULT_RADIUS_KM ?? 3),
}
