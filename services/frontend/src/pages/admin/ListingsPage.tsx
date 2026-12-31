import { EyeOutlined, PictureOutlined } from '@ant-design/icons'
import { useQuery } from '@tanstack/react-query'
import { Alert, Badge, Button, Card, Flex, Image, Segmented, Table, Tooltip, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import { useState } from 'react'
import { useSearchParams } from 'react-router'
import { getErrorMessage } from '@/api/http'
import { LISTINGS_KEY, listingApi, type ReviewStatus } from '@/api/listingApi'
import type { ListingSummary } from '@/types/domain'
import { formatDateTime, formatVnd } from '@/utils/format'
import { ListingReviewDrawer } from './ListingReviewDrawer'

dayjs.extend(relativeTime)

const PAGE_SIZE = 20
const STATUSES: ReviewStatus[] = ['PENDING', 'APPROVED', 'REJECTED']
const statusLabel: Record<ReviewStatus, string> = { PENDING: 'Chờ duyệt', APPROVED: 'Đã duyệt', REJECTED: 'Bị từ chối' }

/** Tin chờ quá 24 giờ được tô đỏ để Admin ưu tiên */
const OVERDUE_HOURS = 24

/** FA-01 · house-service. Hàng chờ kiểm duyệt, xem chi tiết, Duyệt / Từ chối kèm lý do */
export default function AdminListingsPage() {
  const [params, setParams] = useSearchParams()
  const status = STATUSES.find((s) => s === params.get('status')) ?? 'PENDING'
  const page = Math.max(0, Number(params.get('page') ?? 1) - 1)
  const [openId, setOpenId] = useState<string | null>(null)

  const listings = useQuery({
    queryKey: [...LISTINGS_KEY, status, page],
    queryFn: () => listingApi.list(status, page, PAGE_SIZE),
    placeholderData: (prev) => prev,
  })
  // Số tin chờ duyệt hiện trên nhãn, kể cả khi đang xem tab khác
  const pendingCount = useQuery({
    queryKey: [...LISTINGS_KEY, 'PENDING', 'count'],
    queryFn: () => listingApi.list('PENDING', 0, 1).then((p) => p.totalElements),
  })

  const rows = listings.data?.content ?? []
  /** Tin kế tiếp trong trang để duyệt liên tục, không phải đóng mở Drawer */
  const nextOf = (roomId: string) => {
    const i = rows.findIndex((r) => r.id === roomId)
    return i >= 0 ? rows[i + 1]?.id : undefined
  }

  const columns: ColumnsType<ListingSummary> = [
    {
      title: '',
      key: 'cover',
      width: 84,
      render: (_, l) =>
        l.thumbnailUrl ? (
          <Image
            src={l.thumbnailUrl}
            width={64}
            height={48}
            preview={false}
            style={{ objectFit: 'cover', borderRadius: 6 }}
            alt={`Ảnh bìa tin ${l.title}`}
          />
        ) : (
          <Flex align="center" justify="center" style={{ width: 64, height: 48, background: '#f0f0f0', borderRadius: 6 }}>
            <PictureOutlined />
          </Flex>
        ),
    },
    {
      title: 'Tin đăng',
      key: 'title',
      render: (_, l) => (
        <Flex vertical>
          <Typography.Link onClick={() => setOpenId(l.id)}>{l.title}</Typography.Link>
          <Typography.Text type="secondary">
            Phòng {l.roomNumber} · {l.boardingHouseName} · {l.address}
          </Typography.Text>
        </Flex>
      ),
    },
    {
      title: 'Giá thuê',
      dataIndex: 'price',
      width: 140,
      render: (v: number) => formatVnd(v),
    },
    { title: 'Diện tích', dataIndex: 'areaM2', width: 100, render: (v: number) => `${v} m²` },
    ...(status === 'REJECTED'
      ? [
          {
            title: 'Lý do từ chối',
            dataIndex: 'rejectReason',
            width: 260,
            render: (v?: string) => (
              <Typography.Paragraph ellipsis={{ rows: 2, tooltip: v }} style={{ marginBottom: 0 }}>
                {v}
              </Typography.Paragraph>
            ),
          },
        ]
      : []),
    status === 'PENDING'
      ? {
          title: 'Đã chờ',
          dataIndex: 'submittedAt',
          width: 150,
          render: (v?: string) => {
            if (!v) return '—'
            const overdue = dayjs().diff(v, 'hour') >= OVERDUE_HOURS
            return (
              <Tooltip title={`Gửi lúc ${formatDateTime(v)}`}>
                <Typography.Text type={overdue ? 'danger' : undefined}>{dayjs(v).fromNow(true)}</Typography.Text>
              </Tooltip>
            )
          },
        }
      : {
          title: 'Duyệt lúc',
          dataIndex: 'reviewedAt',
          width: 150,
          render: (v?: string) => formatDateTime(v),
        },
    {
      title: '',
      key: 'actions',
      width: 120,
      align: 'right',
      render: (_, l) => (
        <Button icon={<EyeOutlined />} aria-label={`Xem tin ${l.title}`} onClick={() => setOpenId(l.id)}>
          {status === 'PENDING' ? 'Duyệt' : 'Xem'}
        </Button>
      ),
    },
  ]

  return (
    <Card title="Kiểm duyệt tin đăng">
      <Flex vertical gap={16}>
        <Segmented<ReviewStatus>
          value={status}
          onChange={(s) => setParams({ status: s })}
          options={STATUSES.map((s) => ({
            value: s,
            label:
              s === 'PENDING' ? (
                <Flex gap={6} align="center">
                  {statusLabel[s]}
                  <Badge count={pendingCount.data ?? 0} showZero={false} size="small" />
                </Flex>
              ) : (
                statusLabel[s]
              ),
          }))}
        />

        {listings.isError ? (
          <Alert
            type="error"
            showIcon
            title={getErrorMessage(listings.error)}
            action={<Button onClick={() => listings.refetch()}>Thử lại</Button>}
          />
        ) : (
          <Table
            rowKey="id"
            size="middle"
            loading={listings.isFetching}
            columns={columns}
            dataSource={rows}
            scroll={{ x: 900 }}
            pagination={{
              current: page + 1,
              pageSize: PAGE_SIZE,
              total: listings.data?.totalElements ?? 0,
              hideOnSinglePage: true,
              showSizeChanger: false,
              onChange: (p) => setParams({ status, page: String(p) }),
            }}
            locale={{
              emptyText: status === 'PENDING' ? 'Không có tin nào chờ duyệt' : `Chưa có tin ${statusLabel[status].toLowerCase()}`,
            }}
          />
        )}
      </Flex>

      {openId && (
        <ListingReviewDrawer
          roomId={openId}
          nextRoomId={nextOf(openId)}
          onOpen={setOpenId}
          onClose={() => setOpenId(null)}
        />
      )}
    </Card>
  )
}