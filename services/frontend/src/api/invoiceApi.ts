// payment-service · FT-08, FT-09, FL-09 → FL-13
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail } from '@/mocks/utils'
import type { Invoice } from '@/types/domain'
import { get, patch, post } from './http'

export interface InvoiceQr {
  /** URL ảnh QR do payment-service tạo. Rỗng khi đang dùng dữ liệu giả lập */
  qrImageUrl: string
  bankName: string
  accountNo: string
  accountName: string
  amount: number
  transferContent: string
}

const real = {
  listMine: () => get<Invoice[]>('/me/invoices'),
  getQr: (id: string) => get<InvoiceQr>(`/invoices/${id}/qr`),
  reportPaid: (id: string) => post<Invoice>(`/invoices/${id}/report-paid`),
  // Chủ trọ
  generate: (period: string) => post<Invoice[]>('/landlord/invoices/generate', undefined, { params: { period } }),
  confirmPaid: (id: string) => patch<Invoice>(`/landlord/invoices/${id}/confirm-paid`),
}

const findInvoice = (id: string) => db.invoices.find((x) => x.id === id)

const mock: typeof real = {
  listMine: () => delay([...db.invoices]),
  getQr: (id) => {
    const inv = findInvoice(id)
    if (!inv) return fail('Không tìm thấy hóa đơn.')
    return delay({
      qrImageUrl: '',
      bankName: 'Vietcombank',
      accountNo: '0123456789',
      accountName: 'TRAN THI BINH',
      amount: inv.total,
      transferContent: inv.code,
    })
  },
  reportPaid: (id) => {
    const inv = findInvoice(id)
    if (!inv) return fail('Không tìm thấy hóa đơn.')
    inv.status = 'PENDING_CONFIRM'
    return delay({ ...inv })
  },
  generate: () => fail('Chức năng phát hành hóa đơn chưa có dữ liệu giả lập.'),
  confirmPaid: (id) => {
    const inv = findInvoice(id)
    if (!inv) return fail('Không tìm thấy hóa đơn.')
    inv.status = 'PAID'
    return delay({ ...inv })
  },
}

export const invoiceApi = env.isMocked('invoice') ? mock : real
