import axios, { AxiosError, type AxiosRequestConfig, type InternalAxiosRequestConfig } from 'axios'
import { tokenStorage } from '@/auth/tokenStorage'
import { env } from '@/config/env'
import { MockApiError } from '@/mocks/utils'
import type { ApiResponse } from '@/types/api'
import type { AuthTokens } from '@/types/domain'

/** Mọi request đều đi qua API Gateway: {VITE_API_BASE_URL}/... */
export const http = axios.create({
  baseURL: env.apiBaseUrl,
  timeout: 15000,
})

// Gắn access token vào mỗi request
http.interceptors.request.use((config) => {
  const token = tokenStorage.getAccessToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// ---- Tự làm mới access token khi gặp 401 (chỉ thử 1 lần cho mỗi request) ----
let refreshing: Promise<string> | null = null

async function refreshAccessToken(): Promise<string> {
  const refreshToken = tokenStorage.getRefreshToken()
  if (!refreshToken) throw new Error('NO_REFRESH_TOKEN')
  // Gọi bằng axios gốc để không đi lại vào interceptor của `http`
  const res = await axios.post<ApiResponse<AuthTokens>>(`${env.apiBaseUrl}/auth/refresh`, { refreshToken })
  tokenStorage.setTokens(res.data.data)
  return res.data.data.accessToken
}

/** Được AuthProvider gán để đăng xuất khi refresh thất bại */
export const authEvents = { onSessionExpired: () => {} }

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined
    const isAuthCall = original?.url?.startsWith('/auth/')
    if (error.response?.status !== 401 || !original || original._retry || isAuthCall) {
      return Promise.reject(error)
    }
    original._retry = true
    try {
      refreshing ??= refreshAccessToken().finally(() => (refreshing = null))
      const newToken = await refreshing
      original.headers.Authorization = `Bearer ${newToken}`
      return http(original)
    } catch (refreshError) {
      // Mất mạng hoặc Gateway chưa chạy: giữ nguyên phiên đăng nhập, chỉ báo lỗi request này
      if (axios.isAxiosError(refreshError) && !refreshError.response) return Promise.reject(error)

      // Refresh token hết hạn hoặc đã bị thu hồi (ví dụ sau khi đặt lại mật khẩu): đăng xuất
      tokenStorage.clear()
      authEvents.onSessionExpired()
      // Trang công khai (như GET /rooms) vẫn xem được: thử lại một lần không kèm token.
      // Trang cần đăng nhập sẽ nhận 401 lần nữa và bị từ chối (_retry đã bật nên không lặp).
      original.headers.delete('Authorization')
      return http(original)
    }
  },
)

// ---- Hàm tiện ích: trả thẳng phần `data` trong ApiResponse ----
export async function get<T>(url: string, config?: AxiosRequestConfig) {
  return (await http.get<ApiResponse<T>>(url, config)).data.data
}
export async function post<T>(url: string, body?: unknown, config?: AxiosRequestConfig) {
  return (await http.post<ApiResponse<T>>(url, body, config)).data.data
}
export async function put<T>(url: string, body?: unknown, config?: AxiosRequestConfig) {
  return (await http.put<ApiResponse<T>>(url, body, config)).data.data
}
export async function patch<T>(url: string, body?: unknown, config?: AxiosRequestConfig) {
  return (await http.patch<ApiResponse<T>>(url, body, config)).data.data
}
export async function del<T>(url: string, config?: AxiosRequestConfig) {
  return (await http.delete<ApiResponse<T>>(url, config)).data.data
}

/** Lấy thông báo lỗi thân thiện từ phản hồi lỗi của backend */
export function getErrorMessage(error: unknown, fallback = 'Đã có lỗi xảy ra, vui lòng thử lại.') {
  if (error instanceof MockApiError) return error.message
  if (axios.isAxiosError<ApiResponse<unknown>>(error)) {
    if (!error.response) return 'Không kết nối được máy chủ. Kiểm tra API Gateway đã chạy chưa.'
    const { status, data } = error.response
    // 502-504: Gateway không gọi được service phía sau (service chưa chạy hoặc quá chậm)
    if (status >= 502 && status <= 504) return 'Dịch vụ đang tạm thời gián đoạn, vui lòng thử lại sau.'
    return data?.success === false && data.message ? data.message : fallback
  }
  return fallback
}

/** Mã lỗi nghiệp vụ của backend (ví dụ EMAIL_NOT_VERIFIED), dùng để xử lý riêng từng trường hợp */
export function getErrorCode(error: unknown): string | undefined {
  if (error instanceof MockApiError) return error.code
  if (axios.isAxiosError<ApiResponse<unknown>>(error)) return error.response?.data?.code
  return undefined
}