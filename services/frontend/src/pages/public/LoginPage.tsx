import { Alert, App, Button, Divider, Flex, Form, Input } from 'antd'
import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { getErrorMessage } from '@/api/http'
import { useAuth } from '@/auth/AuthContext'
import { homePathByRole } from '@/auth/roles'
import { env } from '@/config/env'
import { demoPassword, users } from '@/mocks/db'
import { roleLabel } from '@/layouts/menus'
import { AuthCard } from './AuthCard'

/** FC-02 · identity-service */
export default function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from
  const { message } = App.useApp()
  const [loading, setLoading] = useState(false)

  // Đã đăng nhập (hoặc vừa đăng nhập xong): quay lại trang trước đó, không có thì về trang của vai trò
  if (user) return <Navigate to={from ?? homePathByRole[user.role]} replace />

  const onFinish = async (v: { email: string; password: string }) => {
    setLoading(true)
    try {
      const u = await login(v.email, v.password)
      navigate(from ?? homePathByRole[u.role], { replace: true })
    } catch (e) {
      message.error(getErrorMessage(e, 'Email hoặc mật khẩu không đúng.'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthCard title="Đăng nhập">
      <Form layout="vertical" onFinish={onFinish}>
        <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email', message: 'Nhập email hợp lệ' }]}>
          <Input autoComplete="email" />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, message: 'Nhập mật khẩu' }]}>
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={loading}>
          Đăng nhập
        </Button>
      </Form>
      {env.useMock && (
        <>
          <Divider plain>Đăng nhập nhanh bằng tài khoản mẫu</Divider>
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 12 }}
            title="Đang dùng dữ liệu giả lập"
            description={`Chưa gọi backend. Mật khẩu của mọi tài khoản mẫu: ${demoPassword}`}
          />
          <Flex gap={8} wrap>
            {users.map((u) => (
              <Button
                key={u.id}
                disabled={loading}
                onClick={() => onFinish({ email: u.email, password: demoPassword })}
              >
                {roleLabel[u.role]}
              </Button>
            ))}
          </Flex>
        </>
      )}
      <Flex justify="space-between" style={{ marginTop: 16 }}>
        <Link to="/forgot-password">Quên mật khẩu?</Link>
        <Link to="/register">Tạo tài khoản</Link>
      </Flex>
    </AuthCard>
  )
}
