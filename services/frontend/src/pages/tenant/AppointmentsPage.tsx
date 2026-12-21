import { useQuery } from '@tanstack/react-query'
import { Table, Tag, Typography } from 'antd'
import { Link } from 'react-router'
import { appointmentApi } from '@/api/appointmentApi'
import type { Appointment } from '@/types/domain'
import { formatDateTime } from '@/utils/format'
import { appointmentStatus } from '@/utils/labels'

/** FT-06 · house-service */
export default function TenantAppointmentsPage() {
  const { data = [], isLoading } = useQuery({ queryKey: ['me', 'appointments'], queryFn: appointmentApi.listMine })

  return (
    <>
      <Typography.Title level={3}>Lịch hẹn xem phòng</Typography.Title>
      <Table<Appointment>
        rowKey="id"
        scroll={{ x: 'max-content' }}
        loading={isLoading}
        dataSource={data}
        columns={[
          { title: 'Phòng', dataIndex: 'roomTitle', render: (v, r) => <Link to={`/rooms/${r.roomId}`}>{v}</Link> },
          { title: 'Thời gian', dataIndex: 'scheduledAt', render: formatDateTime },
          { title: 'Ghi chú', dataIndex: 'note' },
          {
            title: 'Trạng thái',
            dataIndex: 'status',
            render: (s: Appointment['status']) => (
              <Tag color={appointmentStatus[s].color}>{appointmentStatus[s].label}</Tag>
            ),
          },
        ]}
      />
    </>
  )
}
