import { Card, Empty, Flex, Tag, Typography } from 'antd'
import type { ReactNode } from 'react'

interface PagePlaceholderProps {
  title: string
  /** Mã chức năng trong tài liệu dự án, ví dụ ['FL-09'] */
  codes: string[]
  service: string
  description: string
  children?: ReactNode
}

/** Khung tạm cho các trang chưa làm: hiện tên trang, mã chức năng và service phụ trách */
export function PagePlaceholder({ title, codes, service, description, children }: PagePlaceholderProps) {
  return (
    <Flex vertical gap={16}>
      <Flex align="center" gap={8} wrap>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {title}
        </Typography.Title>
        {codes.map((c) => (
          <Tag key={c} color="blue">
            {c}
          </Tag>
        ))}
        <Tag>{service}</Tag>
      </Flex>
      <Card>{children ?? <Empty description={description} />}</Card>
    </Flex>
  )
}
