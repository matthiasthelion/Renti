import { DeleteOutlined, EditOutlined, HomeOutlined, PlusOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Alert,
  App,
  Button,
  Card,
  Col,
  Divider,
  Drawer,
  Flex,
  Form,
  Input,
  Popconfirm,
  Radio,
  Row,
  Select,
  Space,
  Table,
  Tag,
  Tooltip,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useState } from 'react'
import { Link } from 'react-router'
import { boardingHouseApi } from '@/api/boardingHouseApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { LocationPicker, type LatLng } from '@/components/map/LocationPicker'
import { MoneyInput } from '@/components/MoneyInput'
import type { BoardingHouse, BoardingHouseRequest, WaterPricing } from '@/types/domain'
import { bankName, banks, normalizeAccountName } from '@/utils/banks'
import { formatVnd } from '@/utils/format'
import { provinceName, provinces, wardName, wardPostCode } from '@/utils/locations'
import { HOUSES_KEY } from './useRoomActions'

const waterPricingLabel: Record<WaterPricing, string> = { PER_M3: '/ m³', PER_PERSON: '/ người / tháng' }

/** FL-01 · house-service. Chủ trọ thêm, sửa, xóa khu trọ của mình */
export default function BoardingHousesPage() {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  // null: đóng form; 'new': thêm mới; còn lại: khu trọ đang sửa
  const [editing, setEditing] = useState<BoardingHouse | 'new' | null>(null)

  const houses = useQuery({ queryKey: HOUSES_KEY, queryFn: boardingHouseApi.list })

  const remove = useMutation({
    mutationFn: (h: BoardingHouse) => boardingHouseApi.remove(h.id),
    onSuccess: (_, h) => {
      message.success(`Đã xóa "${h.name}"`)
      queryClient.invalidateQueries({ queryKey: HOUSES_KEY })
      queryClient.invalidateQueries({ queryKey: ['landlord', 'rooms'] })
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const columns: ColumnsType<BoardingHouse> = [
    {
      title: 'Khu trọ',
      key: 'name',
      render: (_, h) => (
        <Flex vertical>
          <Typography.Text strong>{h.name}</Typography.Text>
          <Typography.Text type="secondary">
            {[h.address, wardName(h.provinceCode, h.wardCode), [provinceName(h.provinceCode), wardPostCode(h.provinceCode, h.wardCode)].filter(Boolean).join(" ")].join(', ')}
          </Typography.Text>
        </Flex>
      ),
    },
    {
      title: 'Số phòng',
      dataIndex: 'roomCount',
      width: 110,
      align: 'center',
      render: (n: number, h) => <Link to={`/landlord/rooms?house=${h.id}`}>{n} phòng</Link>,
    },
    {
      title: 'Điện',
      dataIndex: 'electricPrice',
      width: 130,
      render: (v: number) => `${formatVnd(v)} / kWh`,
    },
    {
      title: 'Nước',
      key: 'water',
      width: 190,
      render: (_, h) => `${formatVnd(h.waterPrice)} ${waterPricingLabel[h.waterPricing]}`,
    },
    {
      title: 'Phí dịch vụ',
      dataIndex: 'serviceFee',
      width: 130,
      render: (v: number) => formatVnd(v),
    },
    {
      title: 'Tài khoản nhận tiền',
      key: 'bank',
      width: 200,
      render: (_, h) =>
        h.bankBin ? (
          <Flex vertical>
            <span>
              {bankName(h.bankBin)} · {h.bankAccountNo}
            </span>
            <Typography.Text type="secondary">{h.bankAccountName}</Typography.Text>
          </Flex>
        ) : (
          <Tooltip title="Hóa đơn sẽ không có mã VietQR cho đến khi khai tài khoản">
            <Tag color="warning">Chưa khai</Tag>
          </Tooltip>
        ),
    },
    {
      title: '',
      key: 'actions',
      width: 110,
      align: 'right',
      render: (_, h) => (
        <Space size={4}>
          <Tooltip title="Sửa">
            <Button type="text" icon={<EditOutlined />} aria-label={`Sửa ${h.name}`} onClick={() => setEditing(h)} />
          </Tooltip>
          <Popconfirm
            title={`Xóa "${h.name}"?`}
            description={
              h.roomCount > 0 ? `${h.roomCount} phòng và ảnh của chúng cũng bị xóa.` : 'Không thể hoàn tác.'
            }
            okText="Xóa"
            okButtonProps={{ danger: true }}
            cancelText="Hủy"
            onConfirm={() => remove.mutateAsync(h).catch(() => undefined)}
          >
            <Button type="text" danger icon={<DeleteOutlined />} aria-label={`Xóa ${h.name}`} />
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <Card
      title="Khu trọ"
      extra={
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing('new')}>
          Thêm khu trọ
        </Button>
      }
    >
      {houses.isError ? (
        <Alert
          type="error"
          showIcon
          title={getErrorMessage(houses.error)}
          action={<Button onClick={() => houses.refetch()}>Thử lại</Button>}
        />
      ) : (
        <Table
          rowKey="id"
          size="middle"
          loading={houses.isPending}
          columns={columns}
          dataSource={houses.data}
          pagination={false}
          scroll={{ x: 1000 }}
          locale={{
            emptyText: (
              <Flex vertical align="center" gap={8} style={{ padding: 24 }}>
                <HomeOutlined style={{ fontSize: 32 }} />
                <span>Chưa có khu trọ nào. Thêm khu trọ đầu tiên để bắt đầu đăng phòng.</span>
              </Flex>
            ),
          }}
        />
      )}

      {editing && (
        <BoardingHouseDrawer
          house={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(saved, isNew) => {
            message.success(isNew ? `Đã thêm "${saved.name}"` : `Đã cập nhật "${saved.name}"`)
            setEditing(null)
            queryClient.invalidateQueries({ queryKey: HOUSES_KEY })
          }}
        />
      )}
    </Card>
  )
}

interface FormValues {
  name: string
  address: string
  provinceCode: string
  wardCode: string
  location?: LatLng
  electricPrice: number
  waterPrice: number
  waterPricing: WaterPricing
  serviceFee: number
  bankBin?: string
  bankAccountNo?: string
  bankAccountName?: string
}

const toFormValues = (h: BoardingHouse): FormValues => ({
  name: h.name,
  address: h.address,
  provinceCode: h.provinceCode,
  wardCode: h.wardCode,
  location: { lat: h.latitude, lng: h.longitude },
  electricPrice: h.electricPrice,
  waterPrice: h.waterPrice,
  waterPricing: h.waterPricing,
  serviceFee: h.serviceFee,
  bankBin: h.bankBin,
  bankAccountNo: h.bankAccountNo,
  bankAccountName: h.bankAccountName,
})

const emptyToNull = (v?: string) => (v?.trim() ? v.trim() : null)

const toRequest = (v: FormValues): BoardingHouseRequest => ({
  name: v.name.trim(),
  address: v.address.trim(),
  provinceCode: v.provinceCode,
  wardCode: v.wardCode.trim(),
  latitude: v.location!.lat,
  longitude: v.location!.lng,
  electricPrice: v.electricPrice,
  waterPrice: v.waterPrice,
  waterPricing: v.waterPricing,
  serviceFee: v.serviceFee,
  bankBin: emptyToNull(v.bankBin),
  bankAccountNo: emptyToNull(v.bankAccountNo),
  bankAccountName: emptyToNull(v.bankAccountName),
})

const BANK_FIELDS = ['bankBin', 'bankAccountNo', 'bankAccountName'] as const
/** Lỗi gắn được vào một ô cụ thể; lỗi khác hiện ở đầu form */
const FIELD_ERRORS: Record<string, keyof FormValues> = {
  BANK_ACCOUNT_INCOMPLETE: 'bankBin',
  INVALID_BANK_ACCOUNT_NAME: 'bankAccountName',
}

function BoardingHouseDrawer({
  house,
  onClose,
  onSaved,
}: {
  house: BoardingHouse | null
  onClose: () => void
  onSaved: (saved: BoardingHouse, isNew: boolean) => void
}) {
  const [form] = Form.useForm<FormValues>()
  const isNew = house === null
  const provinceCode = Form.useWatch('provinceCode', form)
  const accountName = Form.useWatch('bankAccountName', form)

  const save = useMutation({
    mutationFn: (v: FormValues) =>
      isNew ? boardingHouseApi.create(toRequest(v)) : boardingHouseApi.update(house.id, toRequest(v)),
    onSuccess: (saved) => onSaved(saved, isNew),
    onError: (e) => {
      const field = FIELD_ERRORS[getErrorCode(e) ?? '']
      if (field) form.setFields([{ name: field, errors: [getErrorMessage(e)] }])
    },
  })

  const showGeneralError = save.isError && !FIELD_ERRORS[getErrorCode(save.error) ?? '']

  /** Ngân hàng: khai đủ cả ba ô hoặc để trống cả ba */
  const bankRule = ({ getFieldValue }: { getFieldValue: (n: string) => unknown }) => ({
    validator: (_: unknown, value?: string) => {
      const anyFilled = BANK_FIELDS.some((f) => `${getFieldValue(f) ?? ''}`.trim())
      return anyFilled && !value?.trim()
        ? Promise.reject(new Error('Khai đủ cả ba thông tin hoặc để trống cả ba'))
        : Promise.resolve()
    },
  })

  return (
    <Drawer
      open
      size={720}
      title={isNew ? 'Thêm khu trọ' : `Sửa "${house.name}"`}
      onClose={onClose}
      destroyOnHidden
      extra={
        <Space>
          <Button onClick={onClose}>Hủy</Button>
          <Button type="primary" loading={save.isPending} onClick={() => form.submit()}>
            {isNew ? 'Thêm' : 'Lưu'}
          </Button>
        </Space>
      }
    >
      <Form
        form={form}
        layout="vertical"
        initialValues={house ? toFormValues(house) : { waterPricing: 'PER_M3', serviceFee: 0 }}
        onFinish={save.mutate}
        scrollToFirstError
      >
        {showGeneralError && (
          <Alert type="error" showIcon title={getErrorMessage(save.error)} style={{ marginBottom: 16 }} />
        )}

        <Form.Item
          name="name"
          label="Tên khu trọ"
          rules={[{ required: true, whitespace: true, message: 'Nhập tên khu trọ' }, { max: 150 }]}
        >
          <Input placeholder="Ví dụ: Nhà trọ Bến Thành" />
        </Form.Item>

        <Row gutter={16}>
          <Col xs={24} sm={12}>
            <Form.Item name="provinceCode" label="Tỉnh / thành phố" rules={[{ required: true, message: 'Chọn tỉnh / thành phố' }]}>
              <Select
                showSearch={{ optionFilterProp: 'label' }}
                placeholder="Chọn tỉnh / thành phố"
                options={provinces.map((p) => ({ value: p.code, label: p.name }))}
                onChange={() => form.setFieldValue('wardCode', undefined)}
              />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item
              name="wardCode"
              label="Phường / xã"
              rules={[
                { required: true, message: 'Chọn phường / xã' },
                { pattern: /^\d{5}$/, message: 'Mã phường / xã gồm 5 chữ số' },
              ]}
            >
              <WardField provinceCode={provinceCode} />
            </Form.Item>
          </Col>
        </Row>

        <Form.Item
          name="address"
          label="Số nhà, tên đường"
          extra="Không cần ghi lại phường và tỉnh đã chọn ở trên."
          rules={[{ required: true, whitespace: true, message: 'Nhập địa chỉ' }, { max: 255 }]}
        >
          <Input placeholder="Ví dụ: 12 Lê Thánh Tôn" />
        </Form.Item>

        <Form.Item
          name="location"
          label="Vị trí trên bản đồ"
          rules={[
            {
              validator: (_, v?: LatLng) => {
                if (!v) return Promise.reject(new Error('Chọn vị trí khu trọ trên bản đồ'))
                if (v.lat < 6 || v.lat > 24 || v.lng < 102 || v.lng > 118) {
                  return Promise.reject(new Error('Vị trí phải nằm trong lãnh thổ Việt Nam'))
                }
                return Promise.resolve()
              },
            },
          ]}
        >
          <LocationPicker />
        </Form.Item>

        <Divider titlePlacement="start">Đơn giá</Divider>
        <Row gutter={16}>
          <Col xs={24} sm={12}>
            <Form.Item name="electricPrice" label="Giá điện (mỗi kWh)" rules={[{ required: true, message: 'Nhập giá điện' }]}>
              <MoneyInput placeholder="3.500" />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="serviceFee" label="Phí dịch vụ (mỗi phòng / tháng)" rules={[{ required: true, message: 'Nhập phí dịch vụ' }]}>
              <MoneyInput placeholder="0" />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="waterPricing" label="Cách tính tiền nước">
              <Radio.Group
                optionType="button"
                options={[
                  { value: 'PER_M3', label: 'Theo m³' },
                  { value: 'PER_PERSON', label: 'Theo người' },
                ]}
              />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item noStyle dependencies={['waterPricing']}>
              {({ getFieldValue }) => (
                <Form.Item
                  name="waterPrice"
                  label={getFieldValue('waterPricing') === 'PER_PERSON' ? 'Giá nước (mỗi người / tháng)' : 'Giá nước (mỗi m³)'}
                  rules={[{ required: true, message: 'Nhập giá nước' }]}
                >
                  <MoneyInput />
                </Form.Item>
              )}
            </Form.Item>
          </Col>
        </Row>

        <Divider titlePlacement="start">Tài khoản nhận tiền (không bắt buộc)</Divider>
        <Typography.Paragraph type="secondary">
          Dùng để tạo mã VietQR trên hóa đơn. Khai đủ cả ba thông tin hoặc để trống cả ba.
        </Typography.Paragraph>
        <Row gutter={16}>
          <Col xs={24} sm={12}>
            <Form.Item name="bankBin" label="Ngân hàng" dependencies={['bankAccountNo', 'bankAccountName']} rules={[bankRule]}>
              <Select
                allowClear
                showSearch={{ optionFilterProp: 'label' }}
                placeholder="Chọn ngân hàng"
                options={banks.map((b) => ({ value: b.bin, label: b.shortName }))}
              />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item
              name="bankAccountNo"
              label="Số tài khoản"
              dependencies={['bankBin', 'bankAccountName']}
              rules={[bankRule, { pattern: /^\d{6,19}$/, message: 'Số tài khoản gồm 6 đến 19 chữ số' }]}
            >
              <Input inputMode="numeric" placeholder="0123456789" />
            </Form.Item>
          </Col>
        </Row>
        <Form.Item
          name="bankAccountName"
          label="Tên chủ tài khoản"
          dependencies={['bankBin', 'bankAccountNo']}
          rules={[bankRule, { max: 100 }]}
          extra={
            accountName?.trim() ? `Sẽ lưu là: ${normalizeAccountName(accountName)}` : 'Ghi đúng như trên thẻ, có dấu cũng được'
          }
        >
          <Input placeholder="Trần Thị Bình" />
        </Form.Item>
      </Form>
    </Drawer>
  )
}

/**
 * Ô phường / xã: chọn trong danh mục tạm của tỉnh, hoặc gõ mã 5 số khi phường chưa có trong danh mục.
 * Sprint 3 thay bằng danh mục đầy đủ từ house-service.
 */
function WardField({
  id,
  provinceCode,
  value,
  onChange,
}: {
  /** Form.Item truyền id để nhãn "Phường / xã" gắn được vào ô */
  id?: string
  provinceCode?: string
  value?: string
  onChange?: (v?: string) => void
}) {
  const wards = provinces.find((p) => p.code === provinceCode)?.wards ?? []
  const inCatalog = !!value && wards.some((w) => w.code === value)
  const [manual, setManual] = useState(!!value && !inCatalog)

  if (!provinceCode) return <Select id={id} disabled placeholder="Chọn tỉnh / thành phố trước" />

  if (manual || wards.length === 0) {
    return (
      <Space.Compact style={{ width: '100%' }}>
        <Input
          id={id}
          inputMode="numeric"
          maxLength={5}
          placeholder="Mã phường / xã (5 số)"
          value={value}
          onChange={(e) => onChange?.(e.target.value.replace(/\D/g, ''))}
        />
        {wards.length > 0 && (
          <Button
            onClick={() => {
              setManual(false)
              onChange?.(undefined)
            }}
          >
            Chọn từ danh sách
          </Button>
        )}
      </Space.Compact>
    )
  }

  return (
    <Select
      id={id}
      showSearch={{ optionFilterProp: 'label' }}
      placeholder="Chọn phường / xã"
      value={inCatalog ? value : undefined}
      onChange={(v: string) => {
        if (v === '__manual') {
          setManual(true)
          onChange?.(undefined)
        } else onChange?.(v)
      }}
      options={[
        ...wards.map((w) => ({ value: w.code, label: w.name })),
        { value: '__manual', label: 'Phường khác, nhập mã…' },
      ]}
    />
  )
}