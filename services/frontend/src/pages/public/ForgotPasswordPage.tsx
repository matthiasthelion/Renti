import { useMutation } from '@tanstack/react-query'
import { Alert, Button, Form, Input, Result } from 'antd'
import { Link } from 'react-router'
import { authApi } from '@/api/authApi'
import { getErrorMessage } from '@/api/http'
import { emailRules } from '@/utils/validation'
import { AuthCard } from './AuthCard'

/** FC-03 · identity-service */
export default function ForgotPasswordPage() {
  const send = useMutation({ mutationFn: (email: string) => authApi.forgotPassword(email.trim()) })

  if (send.isSuccess) {
    // Backend luôn trả thành công dù email có đăng ký hay không, nên câu chữ ở đây cũng không khẳng định
    return (
      <Result
        status="success"
        title="Kiểm tra email của bạn"
        subTitle={`Nếu ${send.variables} đã đăng ký, bạn sẽ nhận được đường dẫn đặt lại mật khẩu, có hiệu lực trong 30 phút.`}
        extra={<Link to="/login">Quay lại đăng nhập</Link>}
      />
    )
  }

  return (
    <AuthCard title="Quên mật khẩu">
      <Form layout="vertical" onFinish={(v: { email: string }) => send.mutate(v.email)}>
        <Form.Item name="email" label="Email đã đăng ký" rules={emailRules}>
          <Input autoComplete="email" />
        </Form.Item>
        {send.isError && <Alert type="error" showIcon style={{ marginBottom: 16 }} title={getErrorMessage(send.error)} />}
        <Button type="primary" htmlType="submit" block loading={send.isPending}>
          Gửi đường dẫn đặt lại mật khẩu
        </Button>
      </Form>
      <div style={{ marginTop: 16, textAlign: 'center' }}>
        <Link to="/login">Quay lại đăng nhập</Link>
      </div>
    </AuthCard>
  )
}