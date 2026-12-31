import { useMutation, useQueryClient } from '@tanstack/react-query'
import { App } from 'antd'
import { getErrorMessage } from '@/api/http'
import { landlordRoomApi } from '@/api/landlordRoomApi'
import type { LandlordRoom, RoomStatus } from '@/types/domain'
import { roomStatus } from '@/utils/labels'

export const HOUSES_KEY = ['landlord', 'boarding-houses']
export const roomsKey = (houseId?: string) => ['landlord', 'rooms', houseId]

/** Lý do chưa gửi tin được; khớp các mã lỗi ROOM_NOT_VACANT, LISTING_NEEDS_IMAGE ở backend */
export function submitBlocker(r: LandlordRoom): string | null {
  if (r.status !== 'VACANT') return 'Chỉ đăng tin cho phòng đang trống'
  if (r.images.length === 0) return 'Cần ít nhất 1 ảnh trước khi gửi tin'
  return null
}

/** Cập nhật phòng vừa trả về vào bảng (không cần tải lại cả danh sách) */
export function useApplyRoom(houseId?: string) {
  const queryClient = useQueryClient()
  return (room: LandlordRoom) => {
    queryClient.setQueryData<LandlordRoom[]>(roomsKey(houseId), (list) =>
      list?.map((r) => (r.id === room.id ? room : r)),
    )
  }
}

/** Gửi tin, rút tin, đổi trạng thái: dùng chung cho bảng phòng và Drawer phòng */
export function useRoomActions(houseId?: string) {
  const { message } = App.useApp()
  const apply = useApplyRoom(houseId)

  const submit = useMutation({
    mutationFn: (r: LandlordRoom) => landlordRoomApi.submit(r.id),
    onSuccess: (room) => {
      apply(room)
      message.success(`Đã gửi tin phòng ${room.roomNumber}, chờ Admin duyệt`)
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const withdraw = useMutation({
    mutationFn: (r: LandlordRoom) => landlordRoomApi.withdraw(r.id),
    onSuccess: (room) => {
      apply(room)
      message.success(`Đã rút tin phòng ${room.roomNumber}`)
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  const changeStatus = useMutation({
    mutationFn: ({ room, status }: { room: LandlordRoom; status: RoomStatus }) =>
      landlordRoomApi.changeStatus(room.id, status),
    onSuccess: (room) => {
      apply(room)
      message.success(`Phòng ${room.roomNumber}: ${roomStatus[room.status].label}`)
    },
    onError: (e) => message.error(getErrorMessage(e)),
  })

  return { submit, withdraw, changeStatus }
}