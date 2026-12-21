import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function LandlordDashboardPage() {
  return (
    <PagePlaceholder
      title="Tổng quan"
      codes={['FL-13']}
      service="payment-service"
      description="Thẻ số liệu: phòng trống / đang thuê, doanh thu tháng, hóa đơn chưa thu, lịch hẹn chờ duyệt."
    />
  )
}
