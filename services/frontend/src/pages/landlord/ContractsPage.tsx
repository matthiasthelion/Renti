import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function LandlordContractsPage() {
  return (
    <PagePlaceholder
      title="Hợp đồng"
      codes={['FL-05', 'FL-06', 'FL-07']}
      service="contract-service"
      description="Tạo hợp đồng từ mẫu, xuất PDF, gia hạn, thanh lý."
    />
  )
}
