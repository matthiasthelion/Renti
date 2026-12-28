import { Alert, App, Button, Divider, Flex, Form, Input } from 'antd'
import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { authApi } from '@/api/authApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { useAuth } from '@/auth/AuthContext'
import { homePathByRole } from '@/auth/roles'
import { env } from '@/config/env'
import { roleLabel } from '@/layouts/menus'
import { demoPassword, users } from '@/mocks/db'
import { emailRules } from '@/utils/validation'
import { AuthCard } from './AuthCard'

interface LoginForm {
  email: string
  password: string
}

/** FC-02 · identity-service */
export default function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from
  const { message } = App.useApp()
  const [form] = Form.useForm<LoginForm>()
  const [loading, setLoading] = useState(false)
  // Email của lần đăng nhập bị từ chối vì chưa xác thực: hiện nút gửi lại email xác thực
  const [unverifiedEmail, setUnverifiedEmail] = useState<string | null>(null)
  const [resending, setResending] = useState(false)

  // Đã đăng nhập (hoặc vừa đăng nhập xong): quay lại trang trước đó, không có thì về trang của vai trò
  if (user) return <Navigate to={from ?? homePathByRole[user.role]} replace />

  const onFinish = async (v: LoginForm) => {
    setLoading(true)
    setUnverifiedEmail(null)
    try {
      const u = await login(v.email, v.password)
      navigate(from ?? homePathByRole[u.role], { replace: true })
    } catch (e) {
      // Backend trả hai mã lỗi khác nhau: gắn lỗi vào đúng ô để người dùng biết sửa chỗ nào
      switch (getErrorCode(e)) {
        case 'ACCOUNT_NOT_FOUND':
          form.setFields([{ name: 'email', errors: [getErrorMessage(e)] }])
          break
        case 'WRONG_PASSWORD':
          form.setFields([{ name: 'password', value: '', errors: [getErrorMessage(e)] }])
          break
        case 'EMAIL_NOT_VERIFIED':
          setUnverifiedEmail(v.email)
          break
        default:
          message.error(getErrorMessage(e, 'Đăng nhập không thành công, vui lòng thử lại.'))
      }
    } finally {
      setLoading(false)
    }
  }

  const resendVerification = async () => {
    if (!unverifiedEmail) return
    setResending(true)
    try {
      await authApi.resendVerification(unverifiedEmail)
      message.success('Đã gửi lại email xác thực. Kiểm tra cả thư mục Spam nếu chưa thấy.')
      setUnverifiedEmail(null)
    } catch (e) {
      message.error(getErrorMessage(e))
    } finally {
      setResending(false)
    }
  }

  return (
    <AuthCard title="Đăng nhập">
      {unverifiedEmail && (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          title="Tài khoản chưa xác thực email"
          description="Mở email đăng ký và bấm vào đường dẫn xác thực. Không thấy email thì gửi lại."
          action={
            <Button size="small" loading={resending} onClick={resendVerification}>
              Gửi lại
            </Button>
          }
        />
      )}
      <Form form={form} layout="vertical" onFinish={onFinish}>
        <Form.Item name="email" label="Email" rules={emailRules}>
          <Input autoComplete="email" />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, message: 'Nhập mật khẩu' }]}>
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={loading}>
          Đăng nhập
        </Button>
      </Form>
      {env.isMocked('auth') && (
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