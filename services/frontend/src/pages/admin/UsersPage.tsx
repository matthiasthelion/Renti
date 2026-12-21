import { PagePlaceholder } from '@/components/PagePlaceholder'

export default function AdminUsersPage() {
  return (
    <PagePlaceholder
      title="Tài khoản"
      codes={['FA-02', 'FA-03']}
      service="identity-service"
      description="Tìm kiếm tài khoản, đổi vai trò, khóa / mở khóa."
    />
  )
}
