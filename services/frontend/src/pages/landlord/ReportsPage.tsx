import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function ReportsPage() {
  return (
    <PagePlaceholder
      title="Thống kê"
      codes={['FL-13']}
      service="payment-service"
      description="Biểu đồ doanh thu theo tháng, tỉ lệ lấp đầy, danh sách công nợ, nút xuất Excel."
    />
  )
}
