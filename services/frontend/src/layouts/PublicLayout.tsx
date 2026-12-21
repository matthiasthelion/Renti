import { Layout } from 'antd'
import { Link, Outlet } from 'react-router'
import { UserMenu } from './UserMenu'

/** Layout cho khách: trang tìm phòng, chi tiết phòng, đăng nhập, đăng ký */
export function PublicLayout() {
  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Layout.Header
        style={{
          background: '#fff',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          paddingInline: 24,
        }}
      >
        <Link to="/" className="brand">
          Nhà trọ thông minh
        </Link>
        <UserMenu />
      </Layout.Header>
      <Layout.Content style={{ padding: 24, maxWidth: 1280, width: '100%', margin: '0 auto' }}>
        <Outlet />
      </Layout.Content>
      <Layout.Footer style={{ textAlign: 'center' }}>
        Hệ thống tìm kiếm và quản lý vận hành nhà trọ thông minh
      </Layout.Footer>
    </Layout>
  )
}
