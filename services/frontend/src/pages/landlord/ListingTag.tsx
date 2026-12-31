import { ExclamationCircleFilled } from '@ant-design/icons'
import { Popover, Tag, Tooltip } from 'antd'
import type { LandlordRoom } from '@/types/domain'
import { formatDateTime } from '@/utils/format'
import { listingStatus } from '@/utils/labels'

/** Thẻ trạng thái tin đăng; tin bị từ chối bấm vào để xem lý do (FL-03) */
export function ListingTag({ room }: { room: LandlordRoom }) {
  const { label, color } = listingStatus[room.listingStatus]
  if (room.listingStatus === 'REJECTED') {
    return (
      <Popover
        title="Lý do từ chối"
        trigger="click"
        content={<div style={{ maxWidth: 320, whiteSpace: 'pre-wrap' }}>{room.rejectReason}</div>}
      >
        <Tag color={color} icon={<ExclamationCircleFilled />} style={{ cursor: 'pointer' }}>
          {label}
        </Tag>
      </Popover>
    )
  }
  const hint =
    room.listingStatus === 'PENDING'
      ? `Gửi lúc ${formatDateTime(room.submittedAt)}`
      : room.listingStatus === 'APPROVED'
        ? `Hiển thị từ ${formatDateTime(room.publishedAt)}`
        : undefined
  return (
    <Tooltip title={hint}>
      <Tag color={color}>{label}</Tag>
    </Tooltip>
  )
}