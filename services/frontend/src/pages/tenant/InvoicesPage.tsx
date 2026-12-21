import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { App, Button, Descriptions, Flex, Image, Modal, Skeleton, Table, Tag, Typography } from 'antd'
import { QrcodeOutlined } from '@ant-design/icons'
import { useState } from 'react'
import { getErrorMessage } from '@/api/http'
import { invoiceApi } from '@/api/invoiceApi'
import type { Invoice } from '@/types/domain'
import { formatDate, formatPeriod, formatVnd } from '@/utils/format'
import { invoiceStatus } from '@/utils/labels'

/** FT-08, FT-09 · payment-service */
export default function TenantInvoicesPage() {
  const [payingId, setPayingId] = useState<number | null>(null)
  const { data = [], isLoading } = useQuery({ queryKey: ['me', 'invoices'], queryFn: invoiceApi.listMine })

  return (
    <>
      <Typography.Title level={3}>Hóa đơn & thanh toán</Typography.Title>
      <Table<Invoice>
        rowKey="id"
        loading={isLoading}
        dataSource={data}
        expandable={{
          // Bấm dấu + đầu dòng để xem chi tiết từng khoản
          expandedRowRender: (r) => (
            <Descriptions size="small" column={4}>
              <Descriptions.Item label="Tiền phòng">{formatVnd(r.roomFee)}</Descriptions.Item>
              <Descriptions.Item label="Điện">{formatVnd(r.electricFee)}</Descriptions.Item>
              <Descriptions.Item label="Nước">{formatVnd(r.waterFee)}</Descriptions.Item>
              <Descriptions.Item label="Dịch vụ">{formatVnd(r.serviceFee)}</Descriptions.Item>
            </Descriptions>
          ),
        }}
        columns={[
          { title: 'Kỳ', dataIndex: 'period', render: formatPeriod },
          { title: 'Phòng', dataIndex: 'roomTitle' },
          { title: 'Tổng', dataIndex: 'total', render: (v: number) => <b>{formatVnd(v)}</b>, align: 'right' },
          { title: 'Hạn', dataIndex: 'dueDate', render: formatDate },
          {
            title: 'Trạng thái',
            dataIndex: 'status',
            render: (s: Invoice['status']) => <Tag color={invoiceStatus[s].color}>{invoiceStatus[s].label}</Tag>,
          },
          {
            title: '',
            render: (_, r) =>
              (r.status === 'UNPAID' || r.status === 'OVERDUE') && (
                <Button type="primary" icon={<QrcodeOutlined />} onClick={() => setPayingId(r.id)}>
                  Thanh toán
                </Button>
              ),
          },
        ]}
      />
      {payingId != null && <PayModal invoiceId={payingId} onClose={() => setPayingId(null)} />}
    </>
  )
}

/** Hiện mã VietQR và nút "Tôi đã chuyển khoản" */
function PayModal({ invoiceId, onClose }: { invoiceId: number; onClose: () => void }) {
  const { message } = App.useApp()
  const queryClient = useQueryClient()
  const { data: qr, isLoading } = useQuery({
    queryKey: ['invoices', invoiceId, 'qr'],
    queryFn: () => invoiceApi.getQr(invoiceId),
  })

  const report = useMutation({
    mutationFn: () => invoiceApi.reportPaid(invoiceId),
    onSuccess: () => {
      message.success('Đã báo chuyển khoản, chờ chủ trọ xác nhận.')
      queryClient.invalidateQueries({ queryKey: ['me', 'invoices'] })
      onClose()
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  return (
    <Modal title="Quét mã VietQR để thanh toán" open onCancel={onClose} footer={null}>
      {isLoading || !qr ? (
        <Skeleton active />
      ) : (
        <Flex vertical align="center" gap={16}>
          {qr.qrImageUrl ? (
            <Image src={qr.qrImageUrl} width={260} preview={false} />
          ) : (
            <Flex
              vertical
              align="center"
              justify="center"
              style={{
                width: 260,
                height: 260,
                border: '1px dashed #d9d9d9',
                borderRadius: 8,
                color: '#8c8c8c',
                textAlign: 'center',
                padding: 16,
              }}
            >
              <QrcodeOutlined style={{ fontSize: 48 }} />
              Mã VietQR sẽ hiện ở đây khi nối với payment-service
            </Flex>
          )}
          <Descriptions column={1} size="small" bordered style={{ width: '100%' }}>
            <Descriptions.Item label="Ngân hàng">{qr.bankName}</Descriptions.Item>
            <Descriptions.Item label="Số tài khoản">{qr.accountNo}</Descriptions.Item>
            <Descriptions.Item label="Chủ tài khoản">{qr.accountName}</Descriptions.Item>
            <Descriptions.Item label="Số tiền">{formatVnd(qr.amount)}</Descriptions.Item>
            <Descriptions.Item label="Nội dung">{qr.transferContent}</Descriptions.Item>
          </Descriptions>
          <Button type="primary" block loading={report.isPending} onClick={() => report.mutate()}>
            Tôi đã chuyển khoản
          </Button>
        </Flex>
      )}
    </Modal>
  )
}
