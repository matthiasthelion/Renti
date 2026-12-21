import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function MeterReadingsPage() {
  return (
    <PagePlaceholder
      title="Chốt điện nước"
      codes={['FL-09']}
      service="payment-service"
      description="Bảng nhập nhanh chỉ số mới cho mọi phòng trong kỳ; chặn chỉ số mới nhỏ hơn chỉ số cũ."
    />
  )
}
