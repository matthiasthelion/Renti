import { CheckOutlined, CloseOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Alert,
  App,
  Button,
  Checkbox,
  Descriptions,
  Drawer,
  Empty,
  Flex,
  Form,
  Image,
  Input,
  Modal,
  Popconfirm,
  Skeleton,
  Space,
  Tag,
  Typography,
} from 'antd'
import { useState } from 'react'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { LISTINGS_KEY, REJECT_REASON, listingApi } from '@/api/listingApi'
import { AmenityIcon } from '@/components/AmenityIcon'
import { PinMap } from '@/components/map/PinMap'
import type { ListingDetail } from '@/types/domain'
import { formatDateTime, formatVnd } from '@/utils/format'
import { listingStatus, roomStatus } from '@/utils/labels'
import { provinceName, wardName, wardPostCode } from '@/utils/locations'

/** Lý do hay gặp, bấm để chèn vào ô lý do rồi sửa thêm */
const QUICK_REASONS = [
  'Ảnh mờ hoặc không phải ảnh thật của phòng.',
  'Tiêu đề hoặc mô tả có số điện thoại, Zalo, đường dẫn ngoài.',
  'Giá thuê hoặc diện tích không hợp lý.',
  'Vị trí trên bản đồ không khớp với địa chỉ.',
  'Mô tả quá sơ sài, chưa nêu rõ tình trạng phòng.',
]

/** Điểm Admin cần đối chiếu trước khi duyệt; chỉ để nhắc, không lưu */
const CHECKLIST = [
  'Ảnh là ảnh thật, rõ, đúng phòng',
  'Tiêu đề, mô tả không có thông tin liên hệ hay nội dung vi phạm',
  'Giá, cọc, diện tích hợp lý',
  'Ghim trên bản đồ khớp địa chỉ',
]

interface Props {
  roomId: string
  /** Tin kế tiếp trong danh sách: duyệt xong chuyển sang luôn */
  nextRoomId?: string
  onOpen: (roomId: string) => void
  onClose: () => void
}

/** FA-01: xem đầy đủ tin, Duyệt hoặc Từ chối kèm lý do */
export function ListingReviewDrawer({ roomId, nextRoomId, onOpen, onClose }: Props) {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  const [rejecting, setRejecting] = useState(false)

  const detail = useQuery({ queryKey: ['admin', 'listing', roomId], queryFn: () => listingApi.get(roomId) })

  /** Sau khi duyệt hoặc từ chối: làm mới danh sách, mở tin kế tiếp nếu còn */
  const afterReview = (done: string) => {
    message.success(done)
    queryClient.invalidateQueries({ queryKey: LISTINGS_KEY })
    queryClient.removeQueries({ queryKey: ['admin', 'listing', roomId] })
    if (nextRoomId) onOpen(nextRoomId)
    else onClose()
  }

  /** Tin đã được Admin khác xử lý hoặc chủ trọ đã rút: tải lại để thấy trạng thái mới */
  const onReviewError = (e: unknown) => {
    message.error(getErrorMessage(e))
    if (getErrorCode(e) === 'LISTING_NOT_PENDING') {
      detail.refetch()
      queryClient.invalidateQueries({ queryKey: LISTINGS_KEY })
    }
  }

  const room = detail.data?.room
  const pending = room?.listingStatus === 'PENDING'

  const approve = useMutation({
    mutationFn: () => listingApi.approve(roomId),
    onSuccess: () => afterReview(`Đã duyệt tin "${room?.title}"`),
    onError: onReviewError,
  })

  const reject = useMutation({
    mutationFn: (reason: string) => listingApi.reject(roomId, reason),
    onSuccess: () => {
      setRejecting(false)
      afterReview(`Đã từ chối tin "${room?.title}"`)
    },
    onError: (e) => {
      if (getErrorCode(e) === 'LISTING_NOT_PENDING') setRejecting(false)
      onReviewError(e)
    },
  })

  const busy = approve.isPending || reject.isPending

  return (
    <Drawer
      open
      size={760}
      title={room ? `Tin: ${room.title}` : 'Chi tiết tin'}
      onClose={onClose}
      destroyOnHidden
      extra={
        pending && (
          <Space>
            <Button danger icon={<CloseOutlined />} disabled={busy} onClick={() => setRejecting(true)}>
              Từ chối
            </Button>
            <Popconfirm
              title="Duyệt tin này?"
              description="Tin sẽ hiển thị ngay với người tìm phòng."
              okText="Duyệt"
              cancelText="Hủy"
              onConfirm={() => approve.mutateAsync().catch(() => undefined)}
            >
              <Button type="primary" icon={<CheckOutlined />} loading={approve.isPending} disabled={busy}>
                Duyệt
              </Button>
            </Popconfirm>
          </Space>
        )
      }
    >
      {detail.isPending ? (
        <Skeleton active />
      ) : detail.isError ? (
        <Alert
          type="error"
          showIcon
          title={getErrorMessage(detail.error)}
          action={<Button onClick={() => detail.refetch()}>Thử lại</Button>}
        />
      ) : (
        <ListingContent listing={detail.data} nextRoomId={nextRoomId} />
      )}

      {rejecting && room && (
        <RejectModal
          title={room.title}
          loading={reject.isPending}
          serverError={reject.isError && getErrorCode(reject.error) !== 'LISTING_NOT_PENDING' ? getErrorMessage(reject.error) : undefined}
          onSubmit={(reason) => reject.mutate(reason)}
          onCancel={() => {
            setRejecting(false)
            reject.reset()
          }}
        />
      )}
    </Drawer>
  )
}

function ListingContent({ listing, nextRoomId }: { listing: ListingDetail; nextRoomId?: string }) {
  const { room } = listing
  // Trạng thái lạ (backend thêm giá trị mới) vẫn hiện được, không làm sập trang
  const tag = listingStatus[room.listingStatus] ?? { label: String(room.listingStatus), color: 'default' }
  const roomTag = roomStatus[room.status] ?? { label: String(room.status), color: 'default' }

  return (
    <Flex vertical gap={20}>
      {room.listingStatus === 'PENDING' ? (
        <Alert
          type="info"
          showIcon
          title={`Gửi lúc ${formatDateTime(room.submittedAt)}${nextRoomId ? ' · duyệt xong sẽ chuyển sang tin kế tiếp' : ''}`}
          description={
            <Flex vertical gap={2}>
              {CHECKLIST.map((item) => (
                <Checkbox key={item}>{item}</Checkbox>
              ))}
            </Flex>
          }
        />
      ) : room.listingStatus === 'REJECTED' ? (
        <Alert
          type="error"
          showIcon
          title="Đã từ chối"
          description={<span style={{ whiteSpace: 'pre-wrap' }}>Lý do: {room.rejectReason}</span>}
        />
      ) : room.listingStatus === 'APPROVED' ? (
        <Alert type="success" showIcon title={`Đang hiển thị từ ${formatDateTime(room.publishedAt)}`} />
      ) : null}

      <section>
        <Typography.Title level={5}>Ảnh ({room.images.length})</Typography.Title>
        {room.images.length === 0 ? (
          <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Tin không có ảnh" />
        ) : (
          <Image.PreviewGroup>
            <Flex wrap gap={8}>
              {room.images.map((img, i) => (
                <Image
                  key={img.id}
                  src={img.url}
                  width={168}
                  height={120}
                  style={{ objectFit: 'cover', borderRadius: 6 }}
                  alt={`Ảnh ${i + 1} của tin ${room.title}`}
                />
              ))}
            </Flex>
          </Image.PreviewGroup>
        )}
      </section>

      <Descriptions
        size="small"
        bordered
        column={{ xs: 1, sm: 2 }}
        items={[
          { key: 'listing', label: 'Tin đăng', children: <Tag color={tag.color}>{tag.label}</Tag> },
          { key: 'status', label: 'Phòng', children: <Tag color={roomTag.color}>{roomTag.label}</Tag> },
          { key: 'room', label: 'Số phòng', children: room.roomNumber },
          { key: 'house', label: 'Khu trọ', children: room.boardingHouseName ?? '—' },
          { key: 'price', label: 'Giá thuê', children: `${formatVnd(room.price)} / tháng` },
          { key: 'deposit', label: 'Tiền cọc', children: formatVnd(room.deposit) },
          { key: 'area', label: 'Diện tích', children: `${room.areaM2} m²` },
          { key: 'occupants', label: 'Ở tối đa', children: `${room.maxOccupants} người` },
          { key: 'landlord', label: 'Mã chủ trọ', span: 'filled', children: listing.landlordId },
          {
            key: 'address',
            label: 'Địa chỉ',
            span: 'filled',
            children: [listing.address, wardName(listing.provinceCode, listing.wardCode), [provinceName(listing.provinceCode), wardPostCode(listing.provinceCode, listing.wardCode)].filter(Boolean).join(" ")].join(
              ', ',
            ),
          },
        ]}
      />

      <section>
        <Typography.Title level={5}>Tiện ích</Typography.Title>
        {room.amenities.length === 0 ? (
          <Typography.Text type="secondary">Không khai tiện ích nào</Typography.Text>
        ) : (
          <Flex wrap gap={8}>
            {room.amenities.map((a) => (
              <Tag key={a.id} style={{ paddingInline: 8 }}>
                <Space size={4}>
                  <AmenityIcon icon={a.icon} />
                  {a.name}
                </Space>
              </Tag>
            ))}
          </Flex>
        )}
      </section>

      <section>
        <Typography.Title level={5}>Mô tả</Typography.Title>
        <Typography.Paragraph style={{ whiteSpace: 'pre-wrap', marginBottom: 0 }} type={room.description ? undefined : 'secondary'}>
          {room.description || 'Không có mô tả'}
        </Typography.Paragraph>
      </section>

      <section>
        <Typography.Title level={5}>Vị trí</Typography.Title>
        <PinMap lat={listing.latitude} lng={listing.longitude} />
      </section>
    </Flex>
  )
}

function RejectModal({
  title,
  loading,
  serverError,
  onSubmit,
  onCancel,
}: {
  title: string
  loading: boolean
  serverError?: string
  onSubmit: (reason: string) => void
  onCancel: () => void
}) {
  const [form] = Form.useForm<{ reason: string }>()

  const addReason = (text: string) => {
    const current = (form.getFieldValue('reason') as string | undefined)?.trim()
    form.setFieldValue('reason', current ? `${current}\n${text}` : text)
    form.validateFields(['reason']).catch(() => undefined)
  }

  return (
    <Modal
      open
      title={`Từ chối tin "${title}"`}
      okText="Từ chối tin"
      okButtonProps={{ danger: true }}
      cancelText="Hủy"
      confirmLoading={loading}
      onOk={() => form.submit()}
      onCancel={onCancel}
      destroyOnHidden
    >
      <Form form={form} layout="vertical" onFinish={(v) => onSubmit(v.reason.trim())}>
        {serverError && <Alert type="error" showIcon title={serverError} style={{ marginBottom: 16 }} />}
        <Typography.Paragraph type="secondary">
          Chủ trọ sẽ thấy lý do này để sửa tin rồi gửi duyệt lại. Bấm lý do hay gặp để chèn nhanh.
        </Typography.Paragraph>
        <Flex wrap gap={6} style={{ marginBottom: 12 }}>
          {QUICK_REASONS.map((r) => (
            <Tag key={r} style={{ cursor: 'pointer' }} onClick={() => addReason(r)}>
              + {r}
            </Tag>
          ))}
        </Flex>
        <Form.Item
          name="reason"
          label="Lý do từ chối"
          rules={[
            { required: true, whitespace: true, message: 'Nhập lý do từ chối' },
            {
              validator: (_, v?: string) => {
                const n = v?.trim().length ?? 0
                return n > 0 && n < REJECT_REASON.min
                  ? Promise.reject(new Error(`Lý do cần ít nhất ${REJECT_REASON.min} ký tự`))
                  : Promise.resolve()
              },
            },
          ]}
        >
          <Input.TextArea rows={4} showCount maxLength={REJECT_REASON.max} placeholder="Ví dụ: Ảnh mờ, chưa thấy rõ phòng." />
        </Form.Item>
      </Form>
    </Modal>
  )
}