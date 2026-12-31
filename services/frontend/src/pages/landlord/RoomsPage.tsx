import {
  DeleteOutlined,
  EditOutlined,
  PictureOutlined,
  PlusOutlined,
  RollbackOutlined,
  SendOutlined,
} from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Alert,
  App,
  Button,
  Card,
  Empty,
  Flex,
  Image,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Tooltip,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { boardingHouseApi } from '@/api/boardingHouseApi'
import { getErrorMessage } from '@/api/http'
import { landlordRoomApi } from '@/api/landlordRoomApi'
import type { LandlordRoom, RoomStatus } from '@/types/domain'
import { formatVnd } from '@/utils/format'
import { roomStatus } from '@/utils/labels'
import { ListingTag } from './ListingTag'
import { RoomDrawer, type RoomDrawerTab } from './RoomDrawer'
import { HOUSES_KEY, roomsKey, submitBlocker, useRoomActions } from './useRoomActions'

/** FL-02, FL-03 · house-service. Phòng theo khu trọ, ảnh, trạng thái, gửi tin chờ duyệt */
export default function LandlordRoomsPage() {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  const [params, setParams] = useSearchParams()
  // Drawer: null đóng; 'new' thêm phòng; còn lại là id phòng đang mở
  const [drawer, setDrawer] = useState<{ roomId: string | 'new'; tab: RoomDrawerTab } | null>(null)

  const houses = useQuery({ queryKey: HOUSES_KEY, queryFn: boardingHouseApi.list })
  // Khu trọ đang xem: theo ?house=, mặc định khu đầu tiên
  const houseId = params.get('house') ?? houses.data?.[0]?.id
  const house = houses.data?.find((h) => h.id === houseId)

  const rooms = useQuery({
    queryKey: roomsKey(houseId),
    queryFn: () => landlordRoomApi.list(houseId!),
    enabled: !!house,
  })

  const actions = useRoomActions(houseId)

  const remove = useMutation({
    mutationFn: (r: LandlordRoom) => landlordRoomApi.remove(r.id),
    onSuccess: (_, r) => {
      message.success(`Đã xóa phòng ${r.roomNumber}`)
      queryClient.invalidateQueries({ queryKey: roomsKey(houseId) })
      queryClient.invalidateQueries({ queryKey: HOUSES_KEY })
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const open = (roomId: string | 'new', tab: RoomDrawerTab = 'info') => setDrawer({ roomId, tab })

  const columns: ColumnsType<LandlordRoom> = [
    {
      title: '',
      key: 'cover',
      width: 84,
      render: (_, r) =>
        r.images[0] ? (
          <Image
            src={r.images[0].url}
            width={64}
            height={48}
            style={{ objectFit: 'cover', borderRadius: 6 }}
            alt={`Ảnh phòng ${r.roomNumber}`}
          />
        ) : (
          <Tooltip title="Chưa có ảnh">
            <Button
              aria-label={`Thêm ảnh phòng ${r.roomNumber}`}
              icon={<PictureOutlined />}
              style={{ width: 64, height: 48 }}
              onClick={() => open(r.id, 'images')}
            />
          </Tooltip>
        ),
    },
    {
      title: 'Phòng',
      key: 'room',
      render: (_, r) => (
        <Flex vertical>
          <Typography.Text strong>Phòng {r.roomNumber}</Typography.Text>
          <Typography.Text type="secondary" ellipsis style={{ maxWidth: 320 }}>
            {r.title}
          </Typography.Text>
        </Flex>
      ),
    },
    { title: 'Diện tích', dataIndex: 'areaM2', width: 100, render: (v: number) => `${v} m²` },
    { title: 'Giá thuê', dataIndex: 'price', width: 140, render: (v: number) => formatVnd(v) },
    {
      title: 'Trạng thái phòng',
      dataIndex: 'status',
      width: 170,
      render: (s: RoomStatus, r) =>
        s === 'RENTED' ? (
          <Tooltip title="Do hợp đồng quyết định, tự đổi khi thanh lý hợp đồng">
            <Tag color={roomStatus.RENTED.color}>{roomStatus.RENTED.label}</Tag>
          </Tooltip>
        ) : (
          <Select<RoomStatus>
            size="small"
            variant="borderless"
            aria-label={`Trạng thái phòng ${r.roomNumber}`}
            value={s}
            style={{ width: 150 }}
            loading={actions.changeStatus.isPending && actions.changeStatus.variables?.room.id === r.id}
            onChange={(status) => actions.changeStatus.mutate({ room: r, status })}
            options={(['VACANT', 'MAINTENANCE'] as const).map((v) => ({
              value: v,
              label: <Tag color={roomStatus[v].color}>{roomStatus[v].label}</Tag>,
            }))}
          />
        ),
    },
    {
      title: 'Tin đăng',
      key: 'listing',
      width: 160,
      render: (_, r) => <ListingTag room={r} />,
    },
    {
      title: '',
      key: 'actions',
      width: 170,
      align: 'right',
      render: (_, r) => (
        <Space size={4}>
          {(r.listingStatus === 'DRAFT' || r.listingStatus === 'REJECTED') && (
            <Tooltip title={submitBlocker(r) ?? (r.listingStatus === 'REJECTED' ? 'Gửi duyệt lại' : 'Gửi tin chờ duyệt')}>
              <Button
                type="text"
                icon={<SendOutlined />}
                aria-label={`Gửi tin phòng ${r.roomNumber}`}
                disabled={!!submitBlocker(r)}
                loading={actions.submit.isPending && actions.submit.variables?.id === r.id}
                onClick={() => actions.submit.mutate(r)}
              />
            </Tooltip>
          )}
          {(r.listingStatus === 'PENDING' || r.listingStatus === 'APPROVED') && (
            <Popconfirm
              title="Rút tin về?"
              description={r.listingStatus === 'APPROVED' ? 'Tin sẽ thôi hiển thị với người tìm phòng.' : 'Tin sẽ rời hàng chờ duyệt.'}
              okText="Rút tin"
              cancelText="Hủy"
              onConfirm={() => actions.withdraw.mutateAsync(r).catch(() => undefined)}
            >
              <Tooltip title="Rút tin">
                <Button type="text" icon={<RollbackOutlined />} aria-label={`Rút tin phòng ${r.roomNumber}`} />
              </Tooltip>
            </Popconfirm>
          )}
          <Tooltip title="Sửa thông tin, ảnh">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa phòng ${r.roomNumber}`} onClick={() => open(r.id)} />
          </Tooltip>
          {r.status === 'RENTED' ? (
            <Tooltip title="Phòng đang cho thuê, không thể xóa">
              <Button type="text" icon={<DeleteOutlined />} aria-label={`Xóa phòng ${r.roomNumber}`} disabled />
            </Tooltip>
          ) : (
            <Popconfirm
              title={`Xóa phòng ${r.roomNumber}?`}
              description="Ảnh của phòng cũng bị xóa. Không thể hoàn tác."
              okText="Xóa"
              okButtonProps={{ danger: true }}
              cancelText="Hủy"
              onConfirm={() => remove.mutateAsync(r).catch(() => undefined)}
            >
              <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa phòng ${r.roomNumber}`} />
            </Popconfirm>
          )}
        </Space>
      ),
    },
  ]

  if (houses.isError) {
    return (
      <Card title="Phòng & tin đăng">
        <Alert
          type="error"
          showIcon
          title={getErrorMessage(houses.error)}
          action={<Button onClick={() => houses.refetch()}>Thử lại</Button>}
        />
      </Card>
    )
  }

  if (houses.data && houses.data.length === 0) {
    return (
      <Card title="Phòng & tin đăng">
        <Empty description="Cần có khu trọ trước khi thêm phòng">
          <Link to="/landlord/boarding-houses">
            <Button type="primary">Thêm khu trọ</Button>
          </Link>
        </Empty>
      </Card>
    )
  }

  const rejectedCount = rooms.data?.filter((r) => r.listingStatus === 'REJECTED').length ?? 0

  return (
    <Card
      title="Phòng & tin đăng"
      loading={houses.isPending}
      extra={
        <Button type="primary" icon={<PlusOutlined />} disabled={!house} onClick={() => open('new')}>
          Thêm phòng
        </Button>
      }
    >
      <Flex vertical gap={16}>
        <Select
          aria-label="Khu trọ"
          style={{ maxWidth: 360 }}
          value={house?.id}
          placeholder="Chọn khu trọ"
          onChange={(id: string) => setParams({ house: id })}
          options={houses.data?.map((h) => ({ value: h.id, label: `${h.name} (${h.roomCount} phòng)` }))}
        />

        {rejectedCount > 0 && (
          <Alert
            type="warning"
            showIcon
            title={`${rejectedCount} tin bị từ chối. Bấm vào thẻ "Bị từ chối" để xem lý do, sửa lại rồi gửi duyệt lại.`}
          />
        )}

        {rooms.isError ? (
          <Alert
            type="error"
            showIcon
            title={getErrorMessage(rooms.error)}
            action={<Button onClick={() => rooms.refetch()}>Thử lại</Button>}
          />
        ) : (
          <Table
            rowKey="id"
            size="middle"
            loading={rooms.isPending && !!house}
            columns={columns}
            dataSource={rooms.data}
            pagination={false}
            scroll={{ x: 1000 }}
            locale={{ emptyText: 'Khu trọ này chưa có phòng' }}
          />
        )}
      </Flex>

      {drawer && house && (
        <RoomDrawer
          // Đổi phòng thì tạo lại Drawer để form nhận giá trị mới
          key={drawer.roomId}
          house={house}
          roomId={drawer.roomId === 'new' ? null : drawer.roomId}
          initialTab={drawer.tab}
          onCreated={(room) => setDrawer({ roomId: room.id, tab: 'images' })}
          onClose={() => setDrawer(null)}
        />
      )}
    </Card>
  )
}