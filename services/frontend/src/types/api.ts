// Định dạng phản hồi thống nhất của backend (tài liệu dự án, mục 7.1)
export interface ApiResponse<T> {
  success: boolean
  data: T
  message?: string
  /** Mã lỗi nghiệp vụ, ví dụ WRONG_PASSWORD, EMAIL_NOT_VERIFIED (chỉ có khi success = false) */
  code?: string
}

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface PageQuery {
  page?: number
  size?: number
  sort?: string
}
