import { useMutation } from '@tanstack/react-query'
import { Alert, Button, Form, Input, Radio, Result } from 'antd'
import { Link } from 'react-router'
import { authApi, type RegisterRequest } from '@/api/authApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { confirmPasswordRules, emailRules, passwordRules, phoneMessage, phonePattern } from '@/utils/validation'
import { AuthCard } from './AuthCard'

type RegisterForm = RegisterRequest & { confirmPassword: string }

/** FC-01 · identity-service */
export default function RegisterPage() {
  const [form] = Form.useForm<RegisterForm>()
  const register = useMutation({
    // Chỉ gửi các trường backend cần, bỏ confirmPassword
    mutationFn: ({ role, fullName, email, phone, password }: RegisterForm) =>
      authApi.register({ role, fullName: fullName.trim(), email: email.trim(), phone, password }),
    onError: (e) => {
      // Email đã có tài khoản: báo ngay dưới ô email thay vì một dòng lỗi chung
      if (getErrorCode(e) === 'EMAIL_ALREADY_EXISTS') {
        form.setFields([{ name: 'email', errors: [getErrorMessage(e)] }])
      }
    },
  })

  if (register.isSuccess) {
    return (
      <Result
        status="success"
        title="Đăng ký thành công"
        subTitle={`Đã gửi email xác thực tới ${register.variables.email}. Bấm vào đường dẫn trong email (hiệu lực 24 giờ) rồi đăng nhập.`}
        extra={<Link to="/login">Đến trang đăng nhập</Link>}
      />
    )
  }

  const showGeneralError = register.isError && getErrorCode(register.error) !== 'EMAIL_ALREADY_EXISTS'

  return (
    <AuthCard title="Tạo tài khoản">
      <Form form={form} layout="vertical" initialValues={{ role: 'TENANT' }} onFinish={register.mutate}>
        <Form.Item name="role" label="Bạn là">
          <Radio.Group optionType="button" buttonStyle="solid">
            <Radio.Button value="TENANT">Người thuê</Radio.Button>
            <Radio.Button value="LANDLORD">Chủ trọ</Radio.Button>
          </Radio.Group>
        </Form.Item>
        <Form.Item
          name="fullName"
          label="Họ tên"
          rules={[
            { required: true, whitespace: true, message: 'Nhập họ tên' },
            { max: 100, message: 'Họ tên tối đa 100 ký tự' },
          ]}
        >
          <Input autoComplete="name" />
        </Form.Item>
        <Form.Item name="email" label="Email" rules={emailRules}>
          <Input autoComplete="email" />
        </Form.Item>
        <Form.Item
          name="phone"
          label="Số điện thoại"
          rules={[{ required: true, message: 'Nhập số điện thoại' }, { pattern: phonePattern, message: phoneMessage }]}
        >
          <Input autoComplete="tel" />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={passwordRules}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirmPassword"
          label="Nhập lại mật khẩu"
          dependencies={['password']}
          rules={confirmPasswordRules('password')}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {showGeneralError && (
          <Alert type="error" showIcon style={{ marginBottom: 16 }} title={getErrorMessage(register.error)} />
        )}
        <Button type="primary" htmlType="submit" block loading={register.isPending}>
          Đăng ký
        </Button>
      </Form>
      <div style={{ marginTop: 16, textAlign: 'center' }}>
        Đã có tài khoản? <Link to="/login">Đăng nhập</Link>
      </div>
    </AuthCard>
  )
}