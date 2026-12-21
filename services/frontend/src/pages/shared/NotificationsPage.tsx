import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Badge, Button, Card, Empty, Flex, Skeleton, Typography } from 'antd'
import { notificationApi } from '@/api/notificationApi'
import { formatDateTime } from '@/utils/format'

/** FC-05 · notification-service (dùng chung cho mọi vai trò) */
export default function NotificationsPage() {
  const queryClient = useQueryClient()
  const { data = [], isLoading } = useQuery({ queryKey: ['me', 'notifications'], queryFn: notificationApi.listMine })
  const markRead = useMutation({
    mutationFn: notificationApi.markRead,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['me', 'notifications'] }),
  })

  return (
    <>
      <Typography.Title level={3}>Thông báo</Typography.Title>
      {isLoading && <Skeleton active />}
      {!isLoading && data.length === 0 && <Empty description="Chưa có thông báo" />}
      <Flex vertical gap={8}>
        {data.map((n) => (
          <Card key={n.id} size="small">
            <Flex justify="space-between" align="start" gap={16}>
              <div>
                <Badge status={n.isRead ? 'default' : 'processing'} />
                <Typography.Text strong={!n.isRead}>{n.title}</Typography.Text>
                <br />
                <Typography.Text type="secondary">{n.content}</Typography.Text>
                <br />
                <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                  {formatDateTime(n.createdAt)}
                </Typography.Text>
              </div>
              {!n.isRead && (
                <Button size="small" onClick={() => markRead.mutate(n.id)}>
                  Đã đọc
                </Button>
              )}
            </Flex>
          </Card>
        ))}
      </Flex>
    </>
  )
}
