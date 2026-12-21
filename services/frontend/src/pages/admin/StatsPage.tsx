import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function AdminStatsPage() {
  return (
    <PagePlaceholder
      title="Thống kê hệ thống"
      codes={['FA-05']}
      service="mọi service · /admin/stats"
      description="Gộp số liệu người dùng, tin đăng, hợp đồng, doanh thu từ endpoint /admin/stats của từng service."
    />
  )
}
