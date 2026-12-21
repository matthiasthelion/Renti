import { useMutation } from '@tanstack/react-query'
import { Button, Form, Input, Radio, Result } from 'antd'
import { Link } from 'react-router'
import { authApi, type RegisterRequest } from '@/api/authApi'
import { getErrorMessage } from '@/api/http'
import { AuthCard } from './AuthCard'

/** FC-01 · identity-service */
export default function RegisterPage() {
  const register = useMutation({ mutationFn: (v: RegisterRequest) => authApi.register(v) })

  if (register.isSuccess) {
    return (
      <Result
        status="success"
        title="Đăng ký thành công"
        subTitle="Kiểm tra email để xác thực tài khoản trước khi đăng nhập."
        extra={<Link to="/login">Đến trang đăng nhập</Link>}
      />
    )
  }

  return (
    <AuthCard title="Tạo tài khoản">
      <Form layout="vertical" initialValues={{ role: 'TENANT' }} onFinish={register.mutate}>
        <Form.Item name="role" label="Bạn là">
          <Radio.Group optionType="button" buttonStyle="solid">
            <Radio.Button value="TENANT">Người thuê</Radio.Button>
            <Radio.Button value="LANDLORD">Chủ trọ</Radio.Button>
          </Radio.Group>
        </Form.Item>
        <Form.Item name="fullName" label="Họ tên" rules={[{ required: true, message: 'Nhập họ tên' }]}>
          <Input />
        </Form.Item>
        <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email', message: 'Nhập email hợp lệ' }]}>
          <Input />
        </Form.Item>
        <Form.Item
          name="phone"
          label="Số điện thoại"
          rules={[{ required: true, pattern: /^0\d{9}$/, message: 'Số điện thoại gồm 10 chữ số, bắt đầu bằng 0' }]}
        >
          <Input />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, min: 8, message: 'Tối thiểu 8 ký tự' }]}>
          <Input.Password />
        </Form.Item>
        {register.isError && (
          <Form.Item>
            <span style={{ color: '#ff4d4f' }}>{getErrorMessage(register.error)}</span>
          </Form.Item>
        )}
        <Button type="primary" htmlType="submit" block loading={register.isPending}>
          Đăng ký
        </Button>
      </Form>
    </AuthCard>
  )
}
