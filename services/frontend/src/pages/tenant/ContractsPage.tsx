import { useQuery } from '@tanstack/react-query'
import { App, Button, Table, Tag, Typography } from 'antd'
import { FilePdfOutlined } from '@ant-design/icons'
import { contractApi } from '@/api/contractApi'
import { getErrorMessage } from '@/api/http'
import type { Contract } from '@/types/domain'
import { formatDate, formatVnd } from '@/utils/format'
import { contractStatus } from '@/utils/labels'

/** FT-07 · contract-service */
export default function TenantContractsPage() {
  const { message } = App.useApp()
  const { data = [], isLoading } = useQuery({ queryKey: ['me', 'contracts'], queryFn: contractApi.listMine })

  const openPdf = async (id: number) => {
    try {
      const blob = await contractApi.downloadPdf(id)
      window.open(URL.createObjectURL(blob), '_blank')
    } catch (e) {
      message.error(getErrorMessage(e))
    }
  }

  return (
    <>
      <Typography.Title level={3}>Hợp đồng thuê phòng</Typography.Title>
      <Table<Contract>
        rowKey="id"
        scroll={{ x: 'max-content' }}
        loading={isLoading}
        dataSource={data}
        columns={[
          { title: 'Mã HĐ', dataIndex: 'code' },
          { title: 'Phòng', dataIndex: 'roomTitle' },
          { title: 'Từ ngày', dataIndex: 'startDate', render: formatDate },
          { title: 'Đến ngày', dataIndex: 'endDate', render: formatDate },
          { title: 'Giá thuê', dataIndex: 'monthlyRent', render: formatVnd, align: 'right' },
          {
            title: 'Trạng thái',
            dataIndex: 'status',
            render: (s: Contract['status']) => <Tag color={contractStatus[s].color}>{contractStatus[s].label}</Tag>,
          },
          {
            title: '',
            render: (_, r) => (
              <Button icon={<FilePdfOutlined />} onClick={() => openPdf(r.id)}>
                PDF
              </Button>
            ),
          },
        ]}
      />
    </>
  )
}
