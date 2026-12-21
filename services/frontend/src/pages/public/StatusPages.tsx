import { Button, Result } from 'antd'
import { Link } from 'react-router'

export function ForbiddenPage() {
  return (
    <Result
      status="403"
      title="403"
      subTitle="Bạn không có quyền truy cập trang này."
      extra={
        <Link to="/">
          <Button type="primary">Về trang chủ</Button>
        </Link>
      }
    />
  )
}

export function NotFoundPage() {
  return (
    <Result
      status="404"
      title="404"
      subTitle="Không tìm thấy trang."
      extra={
        <Link to="/">
          <Button type="primary">Về trang chủ</Button>
        </Link>
      }
    />
  )
}
