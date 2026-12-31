// Danh mục hành chính TẠM THỜI cho form khu trọ (mô hình 2 cấp từ 01/7/2025, QĐ 19/2025/QĐ-TTg, tên đơn vị cấp huyện cũ được ghi trong dấu ngoặc đơn tại field tên phường/xã).
// Chỉ ghi những mã đã đối chiếu với nguồn chính thức; mã khác chủ trọ chọn "Nhập mã khác".
// Sprint 3 thay file này bằng API danh mục đầy đủ của house-service (34 tỉnh, 3.321 phường/xã).

export interface Ward {
  code: string
  name: string
  postCode?: string
}

export interface Province {
  code: string
  name: string
  wards: Ward[]
}

export const provinces: Province[] = [
  { code: '01', name: 'Thành phố Hà Nội',
    wards: [
        { code: '00292', name: 'Phường Cửa Nam (Q. Hoàn Kiếm)', postCode: '11018' },
        { code: '00070', name: 'Phường Hoàn Kiếm', postCode: '11024' },
        { code: '00004', name: 'Phường Ba Đình', postCode: '11120' },
        { code: '00008', name: 'Phường Ngọc Hà (Q. Ba Đình)', postCode: '11119' },
        { code: '00025', name: 'Phường Giảng Võ (Q. Ba Đình)', postCode: '11110' }
    ]
  },
  { code: '48', name: 'Thành phố Đà Nẵng',
    wards: [
        { code: '20333', name: 'Đặc khu Hoàng Sa', postCode: '50906' },
        { code: '20242', name: 'Phường Hải Châu', postCode: '50206' },
        { code: '20257', name: 'Phường Hòa Cường (Q. Hải Châu)', postCode: '50219' }
    ]
  },
  {
    code: '79',
    name: 'Thành phố Hồ Chí Minh',
    wards: [
        { code: '26743', name: 'Phường Bến Thành (Quận 1)', postCode: '71009' },
        { code: '26740', name: 'Phường Sài Gòn (Quận 1)', postCode: '71016' },
        { code: '26758', name: 'Phường Cầu Ông Lãnh (Quận 1)', postCode: '71011' },
        { code: '27139', name: 'Phường Xuân Hòa (Quận 3)', postCode: '72421' },
        { code: '27142', name: 'Phường Nhiêu Lộc (Quận 3)', postCode: '72422' },
        { code: '27154', name: 'Phường Bàn Cờ (Quận 3)', postCode: '72420' }
    ],
  },
]

export const provinceName = (code?: string) => provinces.find((p) => p.code === code)?.name ?? (code ? `Tỉnh mã ${code}` : '')

export const wardName = (provinceCode?: string, wardCode?: string) =>
  provinces.find((p) => p.code === provinceCode)?.wards.find((w) => w.code === wardCode)?.name ??
  (wardCode ? `Phường/xã mã ${wardCode}` : '')

export const wardPostCode = (provinceCode?: string, wardCode?: string) =>
  provinces.find((p) => p.code === provinceCode)?.wards.find((w) => w.code === wardCode)?.postCode ?? ''