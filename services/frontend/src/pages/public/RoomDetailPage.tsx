import { useMutation, useQuery } from '@tanstack/react-query'
import {
  App,
  Button,
  Card,
  Col,
  DatePicker,
  Descriptions,
  Empty,
  Form,
  Image,
  Input,
  Modal,
  Result,
  Row,
  Skeleton,
  Tag,
  Typography,
} from 'antd'
import type { Dayjs } from 'dayjs'
import { useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { appointmentApi } from '@/api/appointmentApi'
import { getErrorMessage } from '@/api/http'
import { roomApi } from '@/api/roomApi'
import { useAuth } from '@/auth/AuthContext'
import { RoomMap } from '@/components/map/RoomMap'
import { formatVnd } from '@/utils/format'

/** Chi tiết phòng + đặt lịch hẹn xem phòng (FT-04, FT-06) */
export default function RoomDetailPage() {
  const id = Number(useParams().id)
  const { user } = useAuth()
  const navigate = useNavigate()
  const { message } = App.useApp()
  const [open, setOpen] = useState(false)

  const { data: room, isLoading, error } = useQuery({ queryKey: ['rooms', id], queryFn: () => roomApi.getById(id) })

  const book = useMutation({
    mutationFn: (v: { scheduledAt: Dayjs; note?: string }) =>
      appointmentApi.create({ roomId: id, scheduledAt: v.scheduledAt.toISOString(), note: v.note }),
    onSuccess: () => {
      message.success('Đã gửi lịch hẹn, chờ chủ trọ xác nhận.')
      setOpen(false)
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  if (isLoading) return <Skeleton active />
  if (error || !room) return <Result status="404" title="Không tìm thấy phòng" subTitle={getErrorMessage(error)} />

  const onBookClick = () => {
    if (!user) return navigate('/login', { state: { from: `/rooms/${id}` } })
    setOpen(true)
  }

  return (
    <Row gutter={[24, 24]}>
      <Col xs={24} lg={14}>
        {room.images.length === 0 && (
          <Card>
            <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Phòng chưa có ảnh" />
          </Card>
        )}
        <Image.PreviewGroup>
          <Row gutter={[8, 8]}>
            {room.images.map((src) => (
              <Col span={12} key={src}>
                <Image src={src} style={{ objectFit: 'cover', height: 200, width: '100%' }} />
              </Col>
            ))}
          </Row>
        </Image.PreviewGroup>
        <Card title="Mô tả" style={{ marginTop: 16 }}>
          <Typography.Paragraph>{room.description}</Typography.Paragraph>
          {room.amenities.map((a) => (
            <Tag key={a}>{a}</Tag>
          ))}
        </Card>
      </Col>
      <Col xs={24} lg={10}>
        <Card>
          <Typography.Title level={4}>{room.title}</Typography.Title>
          <Typography.Title level={3} type="danger" style={{ marginTop: 0 }}>
            {formatVnd(room.price)} <Typography.Text type="secondary">/ tháng</Typography.Text>
          </Typography.Title>
          <Descriptions column={1} size="small">
            <Descriptions.Item label="Địa chỉ">{room.address}</Descriptions.Item>
            <Descriptions.Item label="Diện tích">{room.areaM2} m²</Descriptions.Item>
            <Descriptions.Item label="Tiền cọc">{formatVnd(room.deposit)}</Descriptions.Item>
            <Descriptions.Item label="Số người tối đa">{room.maxOccupants}</Descriptions.Item>
            <Descriptions.Item label="Điện">{formatVnd(room.electricPrice)} / kWh</Descriptions.Item>
            <Descriptions.Item label="Nước">{formatVnd(room.waterPrice)} / m³</Descriptions.Item>
            <Descriptions.Item label="Dịch vụ">{formatVnd(room.serviceFee)} / tháng</Descriptions.Item>
            <Descriptions.Item label="Chủ trọ">{room.landlord.fullName}</Descriptions.Item>
          </Descriptions>
          {(!user || user.role === 'TENANT') && (
            <Button type="primary" block size="large" onClick={onBookClick}>
              Đặt lịch xem phòng
            </Button>
          )}
        </Card>
        <div style={{ marginTop: 16 }}>
          <RoomMap center={[room.latitude, room.longitude]} rooms={[room]} className="room-map" />
        </div>
      </Col>

      <Modal title="Đặt lịch xem phòng" open={open} onCancel={() => setOpen(false)} footer={null} destroyOnHidden>
        <Form layout="vertical" onFinish={book.mutate}>
          <Form.Item
            name="scheduledAt"
            label="Thời gian"
            rules={[{ required: true, message: 'Chọn thời gian xem phòng' }]}
          >
            <DatePicker showTime format="DD/MM/YYYY HH:mm" style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú">
            <Input.TextArea rows={3} />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={book.isPending}>
            Gửi lịch hẹn
          </Button>
        </Form>
      </Modal>
    </Row>
  )
}
