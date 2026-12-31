// Mã BIN (NAPAS) của các ngân hàng phổ biến, dùng cho VietQR.
// Danh sách đầy đủ: https://api.vietqr.io/v2/banks (trường "bin")
export const banks = [
  { bin: '970436', shortName: 'Vietcombank' },
  { bin: '970415', shortName: 'VietinBank' },
  { bin: '970418', shortName: 'BIDV' },
  { bin: '970405', shortName: 'Agribank' },
  { bin: '970407', shortName: 'Techcombank' },
  { bin: '970422', shortName: 'MB Bank' },
  { bin: '970416', shortName: 'ACB' },
  { bin: '970432', shortName: 'VPBank' },
  { bin: '970423', shortName: 'TPBank' },
  { bin: '970403', shortName: 'Sacombank' },
  { bin: '970441', shortName: 'VIB' },
  { bin: '970443', shortName: 'SHB' },
  { bin: '970437', shortName: 'HDBank' },
  { bin: '970448', shortName: 'OCB' },
]

export const bankName = (bin?: string) => banks.find((b) => b.bin === bin)?.shortName ?? (bin ? `Ngân hàng ${bin}` : '')

/** Giống BankAccountNames ở house-service: "Nguyễn Văn Ánh" → "NGUYEN VAN ANH" (để xem trước) */
export const normalizeAccountName = (input: string) =>
  input
    .replace(/[Đđ]/g, (c) => (c === 'Đ' ? 'D' : 'd'))
    .normalize('NFD')
    .replace(/\p{M}+/gu, '')
    .trim()
    .replace(/\s+/g, ' ')
    .toUpperCase()