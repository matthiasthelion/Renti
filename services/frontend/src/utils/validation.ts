import type { Rule } from 'antd/es/form'

// Quy tắc nhập liệu dùng chung, khớp với ràng buộc ở identity-service

/** BCrypt chỉ dùng 72 byte đầu nên backend giới hạn 8 đến 72 ký tự */
export const passwordRules: Rule[] = [
  { required: true, message: 'Nhập mật khẩu' },
  { min: 8, max: 72, message: 'Mật khẩu phải từ 8 đến 72 ký tự' },
]

/** Số di động Việt Nam: 0 hoặc +84, rồi đầu số 3/5/7/8/9 và 8 chữ số */
export const phonePattern = /^(0|\+84)(3|5|7|8|9)\d{8}$/
export const phoneMessage = 'Số điện thoại di động không hợp lệ, ví dụ 0912345678'

export const emailRules: Rule[] = [
  { required: true, message: 'Nhập email' },
  { type: 'email', message: 'Email không hợp lệ' },
  { max: 255, message: 'Email tối đa 255 ký tự' },
]

/** Ô nhập lại mật khẩu, so với trường `field` trong cùng form */
export const confirmPasswordRules = (field: string): Rule[] => [
  { required: true, message: 'Nhập lại mật khẩu' },
  ({ getFieldValue }) => ({
    validator: (_, value) =>
      !value || getFieldValue(field) === value ? Promise.resolve() : Promise.reject(new Error('Mật khẩu nhập lại không khớp')),
  }),
]