import { useMutation } from '@tanstack/react-query'
import { Button, Form, Input, Result } from 'antd'
import { authApi } from '@/api/authApi'
import { getErrorMessage } from '@/api/http'
import { AuthCard } from './AuthCard'

/** FC-03 · identity-service */
export default function ForgotPasswordPage() {
  const send = useMutation({ mutationFn: (email: string) => authApi.forgotPassword(email) })

  if (send.isSuccess) {
    return <Result status="success" title="Đã gửi email" subTitle="Mở email và bấm vào đường dẫn trong 30 phút." />
  }

  return (
    <AuthCard title="Quên mật khẩu">
      <Form layout="vertical" onFinish={(v: { email: string }) => send.mutate(v.email)}>
        <Form.Item name="email" label="Email đã đăng ký" rules={[{ required: true, type: 'email' }]}>
          <Input />
        </Form.Item>
        {send.isError && <p style={{ color: '#ff4d4f' }}>{getErrorMessage(send.error)}</p>}
        <Button type="primary" htmlType="submit" block loading={send.isPending}>
          Gửi đường dẫn đặt lại mật khẩu
        </Button>
      </Form>
    </AuthCard>
  )
}
