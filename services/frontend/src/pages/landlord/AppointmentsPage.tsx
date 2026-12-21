import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function LandlordAppointmentsPage() {
  return (
    <PagePlaceholder
      title="Lịch hẹn"
      codes={['FL-04']}
      service="house-service"
      description="Danh sách lịch hẹn chờ duyệt, nút Xác nhận / Từ chối (appointmentApi.review)."
    />
  )
}
