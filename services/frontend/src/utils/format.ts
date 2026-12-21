import dayjs from 'dayjs'

const vnd = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 })

/** 3500000 → "3.500.000 ₫" */
export const formatVnd = (value: number | null | undefined) => (value == null ? '—' : vnd.format(value))

/** ISO → "dd/MM/yyyy" */
export const formatDate = (value: string | null | undefined) => (value ? dayjs(value).format('DD/MM/YYYY') : '—')

/** ISO → "dd/MM/yyyy HH:mm" */
export const formatDateTime = (value: string | null | undefined) =>
  value ? dayjs(value).format('DD/MM/YYYY HH:mm') : '—'

/** "2026-12" → "Tháng 12/2026" */
export const formatPeriod = (period: string) => {
  const [year, month] = period.split('-')
  return `Tháng ${Number(month)}/${year}`
}
