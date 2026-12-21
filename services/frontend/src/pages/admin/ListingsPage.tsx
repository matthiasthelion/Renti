import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function AdminListingsPage() {
  return (
    <PagePlaceholder
      title="Kiểm duyệt tin đăng"
      codes={['FA-01']}
      service="house-service"
      description="Danh sách tin PENDING, xem chi tiết, Duyệt / Từ chối kèm lý do."
    />
  )
}
