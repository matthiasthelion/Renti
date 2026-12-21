import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function LandlordInvoicesPage() {
  return (
    <PagePlaceholder
      title="Hóa đơn"
      codes={['FL-10', 'FL-11']}
      service="payment-service"
      description="Chọn kỳ rồi phát hành hóa đơn hàng loạt; xác nhận hóa đơn đã thu."
    />
  )
}
