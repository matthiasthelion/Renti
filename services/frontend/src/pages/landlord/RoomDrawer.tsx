import { ArrowLeftOutlined, ArrowRightOutlined, DeleteOutlined, InboxOutlined, SendOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Alert,
  App,
  Button,
  Checkbox,
  Col,
  Drawer,
  Flex,
  Form,
  Image,
  Input,
  InputNumber,
  Popconfirm,
  Row,
  Skeleton,
  Space,
  Tabs,
  Tag,
  Typography,
  Upload,
} from 'antd'
import { useState } from 'react'
import { amenityApi } from '@/api/amenityApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { ROOM_IMAGE_LIMITS, landlordRoomApi } from '@/api/landlordRoomApi'
import { AmenityIcon } from '@/components/AmenityIcon'
import { MoneyInput } from '@/components/MoneyInput'
import type { BoardingHouse, LandlordRoom, RoomRequest } from '@/types/domain'
import { formatDateTime } from '@/utils/format'
import { ListingTag } from './ListingTag'
import { HOUSES_KEY, roomsKey, submitBlocker, useApplyRoom, useRoomActions } from './useRoomActions'

export type RoomDrawerTab = 'info' | 'images'

interface Props {
  house: BoardingHouse
  /** null: thêm phòng mới */
  roomId: string | null
  initialTab: RoomDrawerTab
  onCreated: (room: LandlordRoom) => void
  onClose: () => void
}

/** Drawer phòng: tab Thông tin (FL-02), tab Ảnh (Cloudinary), khung trạng thái tin đăng (FL-03) */
export function RoomDrawer({ house, roomId, initialTab, onCreated, onClose }: Props) {
  const [tab, setTab] = useState<RoomDrawerTab>(initialTab)
  // Đọc phòng từ cache của bảng để mọi thay đổi (ảnh, gửi tin) hiện ngay ở cả hai nơi
  const rooms = useQuery({ queryKey: roomsKey(house.id), queryFn: () => landlordRoomApi.list(house.id) })
  const room = roomId ? rooms.data?.find((r) => r.id === roomId) : null

  return (
    <Drawer
      open
      size={720}
      title={room ? `Phòng ${room.roomNumber} · ${house.name}` : `Thêm phòng · ${house.name}`}
      onClose={onClose}
      destroyOnHidden
    >
      {roomId && !room ? (
        <Skeleton active />
      ) : (
        <Flex vertical gap={16}>
          {room && <ListingPanel room={room} />}
          <Tabs
            activeKey={room ? tab : 'info'}
            onChange={(k) => setTab(k as RoomDrawerTab)}
            items={[
              {
                key: 'info',
                label: 'Thông tin',
                children: <RoomInfoForm house={house} room={room ?? null} onCreated={onCreated} />,
              },
              {
                key: 'images',
                label: room ? `Ảnh (${room.images.length}/${ROOM_IMAGE_LIMITS.maxCount})` : 'Ảnh',
                disabled: !room,
                children: room && <RoomImages room={room} />,
              },
            ]}
          />
        </Flex>
      )}
    </Drawer>
  )
}

/** Khung trạng thái tin: lý do từ chối, nút gửi duyệt, cảnh báo sửa tin đang hiển thị */
function ListingPanel({ room }: { room: LandlordRoom }) {
  const { submit, withdraw } = useRoomActions(room.boardingHouseId)
  const blocker = submitBlocker(room)

  const submitButton = (
    <Button
      type="primary"
      icon={<SendOutlined />}
      disabled={!!blocker}
      loading={submit.isPending}
      onClick={() => submit.mutate(room)}
    >
      {room.listingStatus === 'REJECTED' ? 'Gửi duyệt lại' : 'Gửi tin'}
    </Button>
  )

  switch (room.listingStatus) {
    case 'DRAFT':
      return (
        <Alert
          type="info"
          showIcon
          title="Tin chưa đăng"
          description={blocker ?? 'Gửi tin để Admin duyệt. Tin được duyệt sẽ hiện với người tìm phòng.'}
          action={submitButton}
        />
      )
    case 'REJECTED':
      return (
        <Alert
          type="error"
          showIcon
          title="Tin bị từ chối"
          description={
            <Flex vertical gap={4}>
              <Typography.Text style={{ whiteSpace: 'pre-wrap' }}>
                <strong>Lý do:</strong> {room.rejectReason}
              </Typography.Text>
              <Typography.Text type="secondary">{blocker ?? 'Sửa lại theo lý do trên rồi gửi duyệt lại.'}</Typography.Text>
            </Flex>
          }
          action={submitButton}
        />
      )
    default:
      return (
        <Alert
          type={room.listingStatus === 'APPROVED' ? 'success' : 'warning'}
          showIcon
          title={
            <Space>
              <ListingTag room={room} />
              {room.listingStatus === 'APPROVED'
                ? `Đang hiển thị từ ${formatDateTime(room.publishedAt)}`
                : `Đã gửi lúc ${formatDateTime(room.submittedAt)}`}
            </Space>
          }
          description="Sửa thông tin hoặc thêm, xóa ảnh sẽ đưa tin về trạng thái Chưa đăng, cần gửi duyệt lại."
          action={
            <Button loading={withdraw.isPending} onClick={() => withdraw.mutate(room)}>
              Rút tin
            </Button>
          }
        />
      )
  }
}

interface InfoValues {
  roomNumber: string
  title: string
  areaM2: number
  price: number
  deposit: number
  maxOccupants: number
  description?: string
  amenityIds: string[]
}

const FIELD_ERRORS: Record<string, keyof InfoValues> = {
  ROOM_NUMBER_EXISTS: 'roomNumber',
  UNKNOWN_AMENITY: 'amenityIds',
}

function RoomInfoForm({
  house,
  room,
  onCreated,
}: {
  house: BoardingHouse
  room: LandlordRoom | null
  onCreated: (room: LandlordRoom) => void
}) {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  const apply = useApplyRoom(house.id)
  const [form] = Form.useForm<InfoValues>()
  const amenities = useQuery({ queryKey: ['amenities'], queryFn: amenityApi.list, staleTime: 5 * 60_000 })

  const save = useMutation({
    mutationFn: (v: InfoValues) => {
      const body: RoomRequest = {
        boardingHouseId: house.id,
        roomNumber: v.roomNumber.trim(),
        title: v.title.trim(),
        areaM2: v.areaM2,
        price: v.price,
        deposit: v.deposit,
        maxOccupants: v.maxOccupants,
        description: v.description?.trim() || null,
        amenityIds: v.amenityIds ?? [],
      }
      return room ? landlordRoomApi.update(room.id, body) : landlordRoomApi.create(body)
    },
    onSuccess: (saved) => {
      if (room) {
        apply(saved)
        message.success(`Đã lưu phòng ${saved.roomNumber}`)
      } else {
        queryClient.setQueryData<LandlordRoom[]>(roomsKey(house.id), (list) => [...(list ?? []), saved])
        queryClient.invalidateQueries({ queryKey: HOUSES_KEY })
        message.success(`Đã thêm phòng ${saved.roomNumber}. Thêm ảnh để có thể gửi tin.`)
        onCreated(saved)
      }
    },
    onError: (e) => {
      const field = FIELD_ERRORS[getErrorCode(e) ?? '']
      if (field) form.setFields([{ name: field, errors: [getErrorMessage(e)] }])
    },
  })

  const showGeneralError = save.isError && !FIELD_ERRORS[getErrorCode(save.error) ?? '']

  return (
    <Form
      form={form}
      layout="vertical"
      onFinish={save.mutate}
      scrollToFirstError
      initialValues={
        room
          ? {
              roomNumber: room.roomNumber,
              title: room.title,
              areaM2: room.areaM2,
              price: room.price,
              deposit: room.deposit,
              maxOccupants: room.maxOccupants,
              description: room.description,
              amenityIds: room.amenities.map((a) => a.id),
            }
          : { maxOccupants: 2, amenityIds: [] }
      }
    >
      {showGeneralError && (
        <Alert type="error" showIcon title={getErrorMessage(save.error)} style={{ marginBottom: 16 }} />
      )}
      <Row gutter={16}>
        <Col xs={24} sm={8}>
          <Form.Item
            name="roomNumber"
            label="Số phòng"
            rules={[{ required: true, whitespace: true, message: 'Nhập số phòng' }, { max: 20 }]}
          >
            <Input placeholder="101" />
          </Form.Item>
        </Col>
        <Col xs={24} sm={16}>
          <Form.Item
            name="title"
            label="Tiêu đề tin"
            rules={[{ required: true, whitespace: true, message: 'Nhập tiêu đề tin' }, { max: 150 }]}
          >
            <Input placeholder="Phòng có ban công, gần chợ Bến Thành" />
          </Form.Item>
        </Col>
        <Col xs={12} sm={8}>
          <Form.Item name="areaM2" label="Diện tích" rules={[{ required: true, message: 'Nhập diện tích' }]}>
            <InputNumber<number> min={1} max={9999.9} step={0.5} precision={1} suffix="m²" style={{ width: '100%' }} />
          </Form.Item>
        </Col>
        <Col xs={12} sm={8}>
          <Form.Item name="maxOccupants" label="Ở tối đa" rules={[{ required: true, message: 'Nhập số người' }]}>
            <InputNumber<number> min={1} max={20} precision={0} suffix="người" style={{ width: '100%' }} />
          </Form.Item>
        </Col>
        <Col xs={24} sm={8} />
        <Col xs={12} sm={8}>
          <Form.Item name="price" label="Giá thuê / tháng" rules={[{ required: true, message: 'Nhập giá thuê' }]}>
            <MoneyInput min={1000} step={100000} />
          </Form.Item>
        </Col>
        <Col xs={12} sm={8}>
          <Form.Item name="deposit" label="Tiền cọc" rules={[{ required: true, message: 'Nhập tiền cọc' }]}>
            <MoneyInput step={100000} />
          </Form.Item>
        </Col>
      </Row>

      <Form.Item name="amenityIds" label="Tiện ích">
        {amenities.isPending ? (
          <Skeleton.Input active block />
        ) : amenities.isError ? (
          <Alert type="error" showIcon title="Không tải được danh mục tiện ích" />
        ) : (
          <Checkbox.Group style={{ width: '100%' }}>
            <Row gutter={[8, 8]}>
              {amenities.data.map((a) => (
                <Col xs={12} sm={8} key={a.id}>
                  <Checkbox value={a.id}>
                    <Space size={6}>
                      <AmenityIcon icon={a.icon} />
                      {a.name}
                    </Space>
                  </Checkbox>
                </Col>
              ))}
            </Row>
          </Checkbox.Group>
        )}
      </Form.Item>

      <Form.Item name="description" label="Mô tả" rules={[{ max: 5000 }]}>
        <Input.TextArea rows={5} showCount maxLength={5000} placeholder="Nội thất, giờ giấc, quy định, đường đi…" />
      </Form.Item>

      <Flex justify="end">
        <Button type="primary" htmlType="submit" loading={save.isPending}>
          {room ? 'Lưu thông tin' : 'Thêm phòng'}
        </Button>
      </Flex>
    </Form>
  )
}

/** Tab Ảnh: tải nhiều ảnh một lần, xóa, sắp thứ tự (ảnh đầu là ảnh bìa) */
function RoomImages({ room }: { room: LandlordRoom }) {
  const { message } = App.useApp()
  const apply = useApplyRoom(room.boardingHouseId)
  const remaining = ROOM_IMAGE_LIMITS.maxCount - room.images.length

  const upload = useMutation({
    mutationFn: (files: File[]) => landlordRoomApi.uploadImages(room.id, files),
    onSuccess: (saved, files) => {
      apply(saved)
      message.success(`Đã tải lên ${files.length} ảnh`)
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const remove = useMutation({
    mutationFn: (imageId: string) => landlordRoomApi.deleteImage(room.id, imageId),
    onSuccess: (saved) => {
      apply(saved)
      message.success('Đã xóa ảnh')
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const reorder = useMutation({
    mutationFn: (imageIds: string[]) => landlordRoomApi.reorderImages(room.id, imageIds),
    onSuccess: apply,
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const move = (index: number, delta: number) => {
    const ids = room.images.map((img) => img.id)
    const [moved] = ids.splice(index, 1)
    ids.splice(index + delta, 0, moved)
    reorder.mutate(ids)
  }

  /** Kiểm tra trước ở trình duyệt; backend vẫn kiểm tra lại bằng magic bytes */
  const pickFiles = (files: File[]) => {
    if (files.length > remaining) {
      message.error(`Chỉ còn chỗ cho ${remaining} ảnh (tối đa ${ROOM_IMAGE_LIMITS.maxCount} ảnh mỗi phòng)`)
      return
    }
    const wrongType = files.find((f) => !ROOM_IMAGE_LIMITS.types.includes(f.type))
    if (wrongType) {
      message.error(`"${wrongType.name}" không phải ảnh JPEG, PNG hoặc WEBP`)
      return
    }
    const tooBig = files.find((f) => f.size > ROOM_IMAGE_LIMITS.maxBytes)
    if (tooBig) {
      message.error(`"${tooBig.name}" lớn hơn 5 MB`)
      return
    }
    upload.mutate(files)
  }

  const busy = upload.isPending || remove.isPending || reorder.isPending

  return (
    <Flex vertical gap={16}>
      {remaining > 0 && (
        <Upload.Dragger
          multiple
          accept={ROOM_IMAGE_LIMITS.types.join(',')}
          showUploadList={false}
          disabled={busy}
          // Chặn Upload tự gửi từng ảnh; gom cả lượt chọn thành một request multipart
          beforeUpload={(file, fileList) => {
            if (file === fileList[0]) pickFiles(fileList as File[])
            return false
          }}
        >
          <p className="ant-upload-drag-icon">
            <InboxOutlined />
          </p>
          <p className="ant-upload-text">{upload.isPending ? 'Đang tải ảnh lên…' : 'Kéo thả hoặc bấm để chọn ảnh'}</p>
          <p className="ant-upload-hint">
            JPEG, PNG, WEBP · tối đa 5 MB mỗi ảnh · còn {remaining} chỗ
          </p>
        </Upload.Dragger>
      )}

      {room.images.length === 0 ? (
        <Typography.Text type="secondary">Phòng chưa có ảnh. Cần ít nhất 1 ảnh để gửi tin.</Typography.Text>
      ) : (
        <Image.PreviewGroup>
          <Row gutter={[12, 12]}>
            {room.images.map((img, i) => (
              <Col xs={12} sm={8} key={img.id}>
                <Flex vertical gap={6}>
                  <div style={{ position: 'relative' }}>
                    <Image
                      src={img.url}
                      alt={`Ảnh ${i + 1} của phòng ${room.roomNumber}`}
                      width="100%"
                      height={130}
                      style={{ objectFit: 'cover', borderRadius: 6 }}
                    />
                    {i === 0 && (
                      <Tag color="blue" style={{ position: 'absolute', top: 6, left: 6 }}>
                        Ảnh bìa
                      </Tag>
                    )}
                  </div>
                  <Flex justify="space-between">
                    <Space size={0}>
                      <Button
                        size="small"
                        type="text"
                        icon={<ArrowLeftOutlined />}
                        aria-label={`Đưa ảnh ${i + 1} lên trước`}
                        disabled={i === 0 || busy}
                        onClick={() => move(i, -1)}
                      />
                      <Button
                        size="small"
                        type="text"
                        icon={<ArrowRightOutlined />}
                        aria-label={`Đưa ảnh ${i + 1} ra sau`}
                        disabled={i === room.images.length - 1 || busy}
                        onClick={() => move(i, 1)}
                      />
                    </Space>
                    <Popconfirm
                      title="Xóa ảnh này?"
                      okText="Xóa"
                      okButtonProps={{ danger: true }}
                      cancelText="Hủy"
                      onConfirm={() => remove.mutateAsync(img.id).catch(() => undefined)}
                    >
                      <Button
                        size="small"
                        type="text"
                        danger
                        icon={<DeleteOutlined />}
                        aria-label={`Xóa ảnh ${i + 1}`}
                        disabled={busy}
                      />
                    </Popconfirm>
                  </Flex>
                </Flex>
              </Col>
            ))}
          </Row>
        </Image.PreviewGroup>
      )}
    </Flex>
  )
}