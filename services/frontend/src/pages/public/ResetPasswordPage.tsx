import { useMutation } from '@tanstack/react-query'
import { Alert, Button, Form, Input, Result } from 'antd'
import { Link, useSearchParams } from 'react-router'
import { authApi } from '@/api/authApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { confirmPasswordRules, passwordRules } from '@/utils/validation'
import { AuthCard } from './AuthCard'

/** Mở từ đường dẫn trong email: /reset-password?token=... (FC-03) */
export default function ResetPasswordPage() {
  const token = useSearchParams()[0].get('token') ?? ''
  const reset = useMutation({
    mutationFn: (newPassword: string) => authApi.resetPassword({ token, newPassword }),
  })

  if (!token) {
    return (
      <Result
        status="warning"
        title="Đường dẫn không hợp lệ"
        subTitle="Đường dẫn thiếu mã đặt lại mật khẩu. Hãy mở lại đúng đường dẫn trong email."
        extra={<Link to="/forgot-password">Yêu cầu đường dẫn mới</Link>}
      />
    )
  }

  if (reset.isSuccess) {
    return (
      <Result
        status="success"
        title="Đã đặt lại mật khẩu"
        subTitle="Mọi thiết bị đang đăng nhập đã bị đăng xuất. Hãy đăng nhập lại bằng mật khẩu mới."
        extra={<Link to="/login">Đăng nhập</Link>}
      />
    )
  }

  // Token sai, đã dùng hoặc hết hạn: nhập lại cũng vô ích, phải xin đường dẫn mới
  const code = reset.isError ? getErrorCode(reset.error) : undefined
  const tokenUnusable = code === 'INVALID_RESET_TOKEN' || code === 'RESET_TOKEN_EXPIRED'

  return (
    <AuthCard title="Đặt lại mật khẩu">
      {reset.isError && (
        <Alert
          type="error"
          showIcon
          style={{ marginBottom: 16 }}
          title={getErrorMessage(reset.error)}
          action={tokenUnusable ? <Link to="/forgot-password">Gửi lại</Link> : undefined}
        />
      )}
      <Form
        layout="vertical"
        disabled={tokenUnusable}
        onFinish={(v: { newPassword: string }) => reset.mutate(v.newPassword)}
      >
        <Form.Item name="newPassword" label="Mật khẩu mới" rules={passwordRules}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirmPassword"
          label="Nhập lại mật khẩu mới"
          dependencies={['newPassword']}
          rules={confirmPasswordRules('newPassword')}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={reset.isPending}>
          Đặt lại mật khẩu
        </Button>
      </Form>
    </AuthCard>
  )
}