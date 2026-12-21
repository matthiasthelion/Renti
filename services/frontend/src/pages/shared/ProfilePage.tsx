import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function ProfilePage() {
  return (
    <PagePlaceholder
      title="Hồ sơ cá nhân"
      codes={['FC-04']}
      service="identity-service"
      description="Form sửa họ tên, số điện thoại, ảnh đại diện (Cloudinary), CCCD."
    />
  )
}
