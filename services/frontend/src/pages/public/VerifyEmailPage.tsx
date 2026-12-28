import { useMutation, useQuery } from '@tanstack/react-query'
import { Alert, Button, Form, Input, Result, Spin } from 'antd'
import { Link, useSearchParams } from 'react-router'
import { authApi } from '@/api/authApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { emailRules } from '@/utils/validation'
import { AuthCard } from './AuthCard'

/** Mở từ đường dẫn trong email: /verify-email?token=... (FC-01) */
export default function VerifyEmailPage() {
  const token = useSearchParams()[0].get('token') ?? ''

  // Dùng useQuery thay cho useEffect: React StrictMode chạy effect hai lần ở môi trường dev,
  // còn useQuery gộp hai lần đó thành một request nên token không bị gửi hai lần
  const verify = useQuery({
    queryKey: ['verify-email', token],
    queryFn: () => authApi.verifyEmail(token).then(() => true),
    enabled: !!token,
    retry: false,
    staleTime: Infinity,
    gcTime: Infinity,
  })

  if (!token) {
    return (
      <Result
        status="warning"
        title="Đường dẫn không hợp lệ"
        subTitle="Đường dẫn thiếu mã xác thực. Hãy mở lại đúng đường dẫn trong email."
        extra={<Link to="/login">Đến trang đăng nhập</Link>}
      />
    )
  }

  if (verify.isPending) {
    return <Spin size="large" tip="Đang xác thực email..." fullscreen />
  }

  if (verify.isSuccess) {
    return (
      <Result
        status="success"
        title="Xác thực email thành công"
        subTitle="Tài khoản đã được kích hoạt, bạn có thể đăng nhập."
        extra={
          <Link to="/login">
            <Button type="primary">Đăng nhập</Button>
          </Link>
        }
      />
    )
  }

  return <VerifyFailed error={verify.error} />
}

function VerifyFailed({ error }: { error: unknown }) {
  const resend = useMutation({ mutationFn: (email: string) => authApi.resendVerification(email.trim()) })
  const canResend = getErrorCode(error) !== 'ACCOUNT_LOCKED'

  if (resend.isSuccess) {
    return (
      <Result
        status="success"
        title="Đã gửi lại email xác thực"
        subTitle={`Nếu ${resend.variables} đang chờ xác thực, email mới sẽ đến trong ít phút. Kiểm tra cả thư mục Spam.`}
      />
    )
  }

  return (
    <AuthCard title="Không xác thực được email">
      <Alert type="error" showIcon style={{ marginBottom: 16 }} title={getErrorMessage(error)} />
      {canResend && (
        <Form layout="vertical" onFinish={(v: { email: string }) => resend.mutate(v.email)}>
          <Form.Item name="email" label="Nhập email đã đăng ký để nhận đường dẫn mới" rules={emailRules}>
            <Input autoComplete="email" />
          </Form.Item>
          {resend.isError && <Alert type="error" style={{ marginBottom: 16 }} title={getErrorMessage(resend.error)} />}
          <Button type="primary" htmlType="submit" block loading={resend.isPending}>
            Gửi lại email xác thực
          </Button>
        </Form>
      )}
    </AuthCard>
  )
}