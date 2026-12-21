import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function BoardingHousesPage() {
  return (
    <PagePlaceholder
      title="Khu trọ"
      codes={['FL-01']}
      service="house-service"
      description="Bảng khu trọ + form thêm/sửa: địa chỉ, chọn tọa độ trên bản đồ, đơn giá điện nước, tài khoản ngân hàng."
    />
  )
}
