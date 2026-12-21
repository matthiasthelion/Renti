import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function AmenitiesPage() {
  return (
    <PagePlaceholder
      title="Danh mục tiện ích"
      codes={['FA-04']}
      service="house-service"
      description="Thêm, sửa, xóa tiện ích (máy lạnh, WC riêng, chỗ để xe…)."
    />
  )
}
