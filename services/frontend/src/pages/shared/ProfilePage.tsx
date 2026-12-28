import { UserOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Alert, App, Avatar, Button, Card, Descriptions, Divider, Flex, Form, Input, Select, Skeleton, Tag } from 'antd'
import dayjs from 'dayjs'
import { authApi } from '@/api/authApi'
import { getErrorCode, getErrorMessage } from '@/api/http'
import { useAuth } from '@/auth/AuthContext'
import { roleLabel } from '@/layouts/menus'
import type { IdDocumentType, Profile, UpdateProfileRequest, UserStatus } from '@/types/domain'
import {
  countryOptions,
  idDocumentRules,
  idDocumentTypeOptions,
  normalizeIdDocumentNumber,
} from '@/utils/idDocuments'
import { phoneMessage, phonePattern } from '@/utils/validation'

interface ProfileForm {
  fullName: string
  phone?: string
  avatarUrl?: string
  idDocumentType?: IdDocumentType
  idDocumentNumber?: string
  idDocumentCountry?: string
}

const statusTag: Record<UserStatus, { label: string; color: string }> = {
  UNVERIFIED: { label: 'Chưa xác thực email', color: 'gold' },
  ACTIVE: { label: 'Đang hoạt động', color: 'green' },
  LOCKED: { label: 'Đã khóa', color: 'red' },
}

const blankToNull = (value?: string) => (value && value.trim() ? value.trim() : null)

/** Đổi dữ liệu form sang body của PUT /me/profile (PUT nên gửi đủ trường, null là xóa) */
function toRequest(v: ProfileForm): UpdateProfileRequest {
  const type = v.idDocumentType ?? null
  return {
    fullName: v.fullName.trim(),
    phone: blankToNull(v.phone),
    avatarUrl: blankToNull(v.avatarUrl),
    idDocumentType: type,
    idDocumentNumber: type ? normalizeIdDocumentNumber(v.idDocumentNumber ?? '') : null,
    // Giấy tờ Việt Nam: backend tự gán VN, không gửi quốc gia
    idDocumentCountry: type && idDocumentRules[type].needsCountry ? (v.idDocumentCountry ?? null) : null,
  }
}

const toForm = (p: Profile): ProfileForm => ({
  fullName: p.fullName,
  phone: p.phone,
  avatarUrl: p.avatarUrl,
  idDocumentType: p.idDocumentType,
  idDocumentNumber: p.idDocumentNumber,
  idDocumentCountry: p.idDocumentType && idDocumentRules[p.idDocumentType].needsCountry ? p.idDocumentCountry : undefined,
})

/** FC-04 · identity-service. Dùng chung cho người thuê và chủ trọ */
export default function ProfilePage() {
  const profile = useQuery({ queryKey: ['profile'], queryFn: authApi.getProfile })

  if (profile.isPending) {
    return (
      <Card title="Hồ sơ cá nhân">
        <Skeleton active paragraph={{ rows: 8 }} />
      </Card>
    )
  }
  if (profile.isError) {
    return (
      <Card title="Hồ sơ cá nhân">
        <Alert
          type="error"
          showIcon
          title={getErrorMessage(profile.error)}
          action={<Button onClick={() => profile.refetch()}>Thử lại</Button>}
        />
      </Card>
    )
  }
  // key: dựng lại form khi dữ liệu đổi, để initialValues luôn khớp với bản đã lưu
  return <ProfileEditor key={profile.dataUpdatedAt} profile={profile.data} />
}

function ProfileEditor({ profile }: { profile: Profile }) {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  const { updateUser } = useAuth()
  const [form] = Form.useForm<ProfileForm>()
  const docType = Form.useWatch('idDocumentType', form)
  const avatarUrl = Form.useWatch('avatarUrl', form)
  const rule = docType ? idDocumentRules[docType] : undefined

  const save = useMutation({
    mutationFn: (v: ProfileForm) => authApi.updateProfile(toRequest(v)),
    onSuccess: (saved) => {
      queryClient.setQueryData(['profile'], saved)
      updateUser({ fullName: saved.fullName, avatarUrl: saved.avatarUrl })
      message.success('Đã lưu hồ sơ')
    },
    onError: (e) => {
      // Lỗi về giấy tờ: hiện ngay dưới ô số giấy tờ
      const code = getErrorCode(e)
      if (code === 'INVALID_ID_DOCUMENT' || code === 'ID_DOCUMENT_ALREADY_USED') {
        form.setFields([{ name: 'idDocumentNumber', errors: [getErrorMessage(e)] }])
      } else {
        message.error(getErrorMessage(e))
      }
    },
  })

  const onDocTypeChange = (type?: IdDocumentType) => {
    // Đổi loại giấy tờ thì số cũ gần như chắc chắn sai định dạng: xóa đi cho người dùng nhập lại
    form.setFieldsValue({ idDocumentNumber: undefined, idDocumentCountry: undefined })
    if (!type) form.setFields([{ name: 'idDocumentNumber', errors: [] }])
  }

  return (
    <Card title="Hồ sơ cá nhân">
      <Flex gap={24} wrap>
        <Flex vertical align="center" gap={8} style={{ width: 160 }}>
          <Avatar size={96} src={avatarUrl || undefined} icon={<UserOutlined />} />
          <Tag color="blue">{roleLabel[profile.role]}</Tag>
          <Tag color={statusTag[profile.status].color}>{statusTag[profile.status].label}</Tag>
        </Flex>

        <div style={{ flex: 1, minWidth: 280, maxWidth: 560 }}>
          <Descriptions column={1} size="small" style={{ marginBottom: 16 }}>
            <Descriptions.Item label="Email">{profile.email}</Descriptions.Item>
            <Descriptions.Item label="Ngày tạo tài khoản">{dayjs(profile.createdAt).format('DD/MM/YYYY')}</Descriptions.Item>
          </Descriptions>

          <Form form={form} layout="vertical" initialValues={toForm(profile)} onFinish={save.mutate}>
            <Form.Item
              name="fullName"
              label="Họ tên"
              rules={[
                { required: true, whitespace: true, message: 'Nhập họ tên' },
                { max: 100, message: 'Họ tên tối đa 100 ký tự' },
              ]}
            >
              <Input autoComplete="name" />
            </Form.Item>
            <Form.Item name="phone" label="Số điện thoại" rules={[{ pattern: phonePattern, message: phoneMessage }]}>
              <Input autoComplete="tel" allowClear />
            </Form.Item>
            <Form.Item
              name="avatarUrl"
              label="Ảnh đại diện (đường dẫn)"
              extra="Tạm thời dán đường dẫn ảnh. Chức năng tải ảnh lên sẽ có sau."
              rules={[
                { pattern: /^https?:\/\/\S+$/, message: 'Đường dẫn phải bắt đầu bằng http:// hoặc https://' },
                { max: 500, message: 'Đường dẫn tối đa 500 ký tự' },
              ]}
            >
              <Input allowClear placeholder="https://..." />
            </Form.Item>

            <Divider titlePlacement="start" plain>
              Giấy tờ tùy thân
            </Divider>
            <Form.Item name="idDocumentType" label="Loại giấy tờ">
              <Select
                allowClear
                placeholder="Chưa khai báo"
                options={idDocumentTypeOptions}
                onChange={onDocTypeChange}
              />
            </Form.Item>
            {rule && (
              <>
                <Form.Item
                  name="idDocumentNumber"
                  label="Số giấy tờ"
                  normalize={(v?: string) => v?.toUpperCase()}
                  rules={[
                    { required: true, message: 'Nhập số giấy tờ' },
                    {
                      validator: (_, value?: string) =>
                        !value || rule.pattern.test(normalizeIdDocumentNumber(value))
                          ? Promise.resolve()
                          : Promise.reject(new Error(rule.message)),
                    },
                  ]}
                >
                  <Input placeholder={rule.placeholder} />
                </Form.Item>
                {rule.needsCountry && (
                  <Form.Item
                    name="idDocumentCountry"
                    label="Quốc gia cấp"
                    rules={[{ required: true, message: 'Chọn quốc gia cấp' }]}
                  >
                    <Select
                      showSearch={{ optionFilterProp: 'label' }}
                      placeholder="Gõ để tìm, ví dụ Hàn Quốc"
                      options={
                        docType === 'FOREIGN_PASSPORT'
                          ? countryOptions.filter((c) => c.value !== 'VN') // Hộ chiếu VN có loại riêng
                          : countryOptions
                      }
                    />
                  </Form.Item>
                )}
              </>
            )}

            <Button type="primary" htmlType="submit" loading={save.isPending}>
              Lưu thay đổi
            </Button>
          </Form>
        </div>
      </Flex>
    </Card>
  )
}