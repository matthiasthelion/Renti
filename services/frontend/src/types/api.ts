// Định dạng phản hồi thống nhất của backend (tài liệu dự án, mục 7.1)
export interface ApiResponse<T> {
  success: boolean
  data: T
  message?: string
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
