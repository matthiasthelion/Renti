import { LogoutOutlined, UserOutlined } from '@ant-design/icons'
import { Avatar, Button, Dropdown, Flex, Tag, Typography } from 'antd'
import { Link, useNavigate } from 'react-router'
import { homePathByRole } from '@/auth/roles'
import { useAuth } from '@/auth/AuthContext'
import { env } from '@/config/env'
import { roleLabel } from './menus'

const MockTag = () =>
  env.useMock ? (
    <Tag color="orange" style={{ marginInlineEnd: 0 }}>
      Dữ liệu giả lập
    </Tag>
  ) : null

export function UserMenu() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  if (!user) {
    return (
      <Flex gap={8} align="center">
        <MockTag />
        <Link to="/login">
          <Button>Đăng nhập</Button>
        </Link>
        <Link to="/register">
          <Button type="primary">Đăng ký</Button>
        </Link>
      </Flex>
    )
  }

  return (
    <Flex gap={16} align="center">
      <MockTag />
      <Dropdown
        menu={{
          items: [
            { key: 'home', label: 'Trang quản lý', icon: <UserOutlined /> },
            { type: 'divider' },
            { key: 'logout', label: 'Đăng xuất', icon: <LogoutOutlined />, danger: true },
          ],
          onClick: ({ key }) => {
            if (key === 'home') navigate(homePathByRole[user.role])
            if (key === 'logout') {
              logout()
              navigate('/')
            }
          },
        }}
      >
        <Flex align="center" gap={8} style={{ cursor: 'pointer' }}>
          <Avatar src={user.avatarUrl} icon={<UserOutlined />} />
          <Flex vertical style={{ lineHeight: 1.2 }}>
            <Typography.Text strong>{user.fullName}</Typography.Text>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>
              {roleLabel[user.role]}
            </Typography.Text>
          </Flex>
        </Flex>
      </Dropdown>
    </Flex>
  )
}
