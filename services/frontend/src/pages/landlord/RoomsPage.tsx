import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function LandlordRoomsPage() {
  return (
    <PagePlaceholder
      title="Phòng & tin đăng"
      codes={['FL-02', 'FL-03']}
      service="house-service"
      description="Bảng phòng theo khu trọ, tải nhiều ảnh, trạng thái phòng, gửi tin chờ duyệt và xem lý do bị từ chối."
    />
  )
}
