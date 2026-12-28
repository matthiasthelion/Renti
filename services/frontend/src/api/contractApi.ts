// contract-service · FT-07, FL-05 → FL-08
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail } from '@/mocks/utils'
import type { Contract } from '@/types/domain'
import { formatDate, formatVnd } from '@/utils/format'
import { get, http, post } from './http'

const real = {
  listMine: () => get<Contract[]>('/me/contracts'),
  /** Tải PDF dạng Blob (có kèm JWT) rồi mở ở tab mới */
  downloadPdf: async (id: string) => (await http.get<Blob>(`/contracts/${id}/pdf`, { responseType: 'blob' })).data,
  // Chủ trọ
  create: (body: Record<string, unknown>) => post<Contract>('/landlord/contracts', body),
  renew: (id: string, body: { newEndDate: string }) => post<Contract>(`/landlord/contracts/${id}/renew`, body),
  terminate: (id: string, body: { terminateDate: string; reason?: string }) =>
    post<Contract>(`/landlord/contracts/${id}/terminate`, body),
}

const mock: typeof real = {
  listMine: () => delay([...db.contracts]),
  // Chưa có contract-service để sinh PDF: trả về bản tóm tắt dạng văn bản
  downloadPdf: (id) => {
    const c = db.contracts.find((x) => x.id === id)
    if (!c) return fail('Không tìm thấy hợp đồng.')
    const text = [
      `HỢP ĐỒNG THUÊ PHÒNG ${c.code} (bản xem thử, dữ liệu giả lập)`,
      `Phòng: ${c.roomTitle}`,
      `Thời hạn: ${formatDate(c.startDate)} – ${formatDate(c.endDate)}`,
      `Giá thuê: ${formatVnd(c.monthlyRent)} / tháng · Tiền cọc: ${formatVnd(c.deposit)}`,
    ].join('\n')
    return delay(new Blob([text], { type: 'text/plain;charset=utf-8' }))
  },
  create: () => fail('Chức năng tạo hợp đồng chưa có dữ liệu giả lập.'),
  renew: () => fail('Chức năng gia hạn chưa có dữ liệu giả lập.'),
  terminate: () => fail('Chức năng thanh lý chưa có dữ liệu giả lập.'),
}

export const contractApi = env.isMocked('contract') ? mock : real
