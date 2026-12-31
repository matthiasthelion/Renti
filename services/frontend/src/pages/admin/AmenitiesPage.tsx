import { DeleteOutlined, EditOutlined, PlusOutlined, SearchOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Alert, App, Button, Card, Flex, Form, Input, Modal, Popconfirm, Select, Space, Table, Tag, Tooltip } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useMemo, useState } from 'react'
import { amenityApi, type AmenityRequest } from '@/api/amenityApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { AmenityIcon } from '@/components/AmenityIcon'
import { amenityIconOptions } from '@/utils/amenityIcons'
import type { AdminAmenity } from '@/types/domain'

const ADMIN_KEY = ['admin', 'amenities']

/** FA-04 · house-service. Admin thêm, sửa, xóa tiện ích */
export default function AmenitiesPage() {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  const [keyword, setKeyword] = useState('')
  // null: đóng form; 'new': thêm mới; còn lại: tiện ích đang sửa
  const [editing, setEditing] = useState<AdminAmenity | 'new' | null>(null)

  const amenities = useQuery({ queryKey: ADMIN_KEY, queryFn: amenityApi.adminList })

  // Danh mục công khai (form phòng, bộ lọc tìm kiếm) cũng phải làm mới theo
  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: ADMIN_KEY })
    queryClient.invalidateQueries({ queryKey: ['amenities'] })
  }

  const remove = useMutation({
    mutationFn: (a: AdminAmenity) => amenityApi.remove(a.id),
    onSuccess: (_, a) => {
      message.success(`Đã xóa "${a.name}"`)
      refresh()
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const rows = useMemo(() => {
    const q = keyword.trim().toLowerCase()
    return (amenities.data ?? []).filter((a) => !q || a.name.toLowerCase().includes(q))
  }, [amenities.data, keyword])

  const columns: ColumnsType<AdminAmenity> = [
    { title: '', dataIndex: 'icon', width: 56, align: 'center', render: (icon: string) => <AmenityIcon icon={icon} /> },
    {
      title: 'Tên tiện ích',
      dataIndex: 'name',
      sorter: (a, b) => a.name.localeCompare(b.name, 'vi'),
      defaultSortOrder: 'ascend',
    },
    {
      title: 'Số phòng đang dùng',
      dataIndex: 'roomCount',
      width: 180,
      align: 'center',
      sorter: (a, b) => a.roomCount - b.roomCount,
      render: (n: number) => (n > 0 ? <Tag color="blue">{n} phòng</Tag> : <Tag>Chưa dùng</Tag>),
    },
    {
      title: 'Ngày thêm',
      dataIndex: 'createdAt',
      width: 140,
      render: (v: string) => dayjs(v).format('DD/MM/YYYY'),
    },
    {
      title: '',
      key: 'actions',
      width: 110,
      align: 'right',
      render: (_, a) => (
        <Space size={4}>
          <Tooltip title="Sửa">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${a.name}`} onClick={() => setEditing(a)} />
          </Tooltip>
          {a.roomCount > 0 ? (
            // Backend cũng chặn (AMENITY_IN_USE); khóa nút để Admin biết trước lý do
            <Tooltip title={`Đang có ${a.roomCount} phòng dùng, hãy sửa tên thay vì xóa`}>
              <Button type="text" icon={<DeleteOutlined />} aria-label={`Xóa ${a.name}`} disabled />
            </Tooltip>
          ) : (
            <Popconfirm
              title={`Xóa tiện ích "${a.name}"?`}
              okText="Xóa"
              okButtonProps={{ danger: true }}
              cancelText="Hủy"
              onConfirm={() => remove.mutateAsync(a)}
            >
              <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa ${a.name}`} />
            </Popconfirm>
          )}
        </Space>
      ),
    },
  ]

  return (
    <Card
      title="Danh mục tiện ích"
      extra={
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing('new')}>
          Thêm tiện ích
        </Button>
      }
    >
      <Flex vertical gap={16}>
        <Input
          allowClear
          prefix={<SearchOutlined />}
          placeholder="Tìm theo tên"
          style={{ maxWidth: 320 }}
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
        />
        {amenities.isError ? (
          <Alert
            type="error"
            showIcon
            title={getErrorMessage(amenities.error)}
            action={<Button onClick={() => amenities.refetch()}>Thử lại</Button>}
          />
        ) : (
          <Table
            rowKey="id"
            size="middle"
            loading={amenities.isPending}
            columns={columns}
            dataSource={rows}
            pagination={false}
            locale={{ emptyText: keyword ? 'Không có tiện ích nào khớp' : 'Chưa có tiện ích' }}
          />
        )}
      </Flex>

      {editing && (
        <AmenityFormModal
          amenity={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(saved, isNew) => {
            message.success(isNew ? `Đã thêm "${saved.name}"` : `Đã cập nhật "${saved.name}"`)
            setEditing(null)
            refresh()
          }}
        />
      )}
    </Card>
  )
}

function AmenityFormModal({
  amenity,
  onClose,
  onSaved,
}: {
  amenity: AdminAmenity | null
  onClose: () => void
  onSaved: (saved: AdminAmenity, isNew: boolean) => void
}) {
  const [form] = Form.useForm<AmenityRequest>()
  const isNew = amenity === null

  const save = useMutation({
    mutationFn: (v: AmenityRequest) => {
      const body = { name: v.name.trim(), icon: v.icon }
      return isNew ? amenityApi.create(body) : amenityApi.update(amenity.id, body)
    },
    onSuccess: (saved) => onSaved(saved, isNew),
    onError: (e) => {
      // Trùng tên: báo ngay dưới ô tên
      if (getErrorCode(e) === 'AMENITY_NAME_EXISTS') {
        form.setFields([{ name: 'name', errors: [getErrorMessage(e)] }])
      }
    },
  })

  const showGeneralError = save.isError && getErrorCode(save.error) !== 'AMENITY_NAME_EXISTS'

  return (
    <Modal
      open
      title={isNew ? 'Thêm tiện ích' : `Sửa "${amenity.name}"`}
      okText={isNew ? 'Thêm' : 'Lưu'}
      cancelText="Hủy"
      confirmLoading={save.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden
    >
      <Form
        form={form}
        layout="vertical"
        initialValues={amenity ? { name: amenity.name, icon: amenity.icon } : undefined}
        onFinish={save.mutate}
      >
        <Form.Item
          name="name"
          label="Tên tiện ích"
          rules={[
            { required: true, whitespace: true, message: 'Nhập tên tiện ích' },
            { max: 50, message: 'Tên tiện ích tối đa 50 ký tự' },
          ]}
        >
          <Input autoFocus placeholder="Ví dụ: Gác lửng" />
        </Form.Item>
        <Form.Item
          name="icon"
          label="Biểu tượng"
          rules={[{ required: true, message: 'Chọn biểu tượng' }]}
          extra={
            amenity && !amenityIconOptions.some((o) => o.value === amenity.icon)
              ? `Biểu tượng hiện tại "${amenity.icon}" chưa có hình riêng`
              : undefined
          }
        >
          <Select showSearch={{ optionFilterProp: 'label' }} placeholder="Chọn biểu tượng" options={amenityIconOptions} />
        </Form.Item>
        {!isNew && amenity.roomCount > 0 && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            title={`Đổi tên sẽ áp dụng cho cả ${amenity.roomCount} phòng đang dùng tiện ích này`}
          />
        )}
        {showGeneralError && <Alert type="error" showIcon title={getErrorMessage(save.error)} />}
      </Form>
    </Modal>
  )
}