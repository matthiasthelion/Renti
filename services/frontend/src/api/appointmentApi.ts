// house-service · FT-06, FL-04
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay, fail, nextId } from '@/mocks/utils'
import type { Appointment, AppointmentStatus } from '@/types/domain'
import { get, patch, post } from './http'

const real = {
  create: (body: { roomId: string; scheduledAt: string; note?: string }) => post<Appointment>('/appointments', body),
  listMine: () => get<Appointment[]>('/me/appointments'),
  // Chủ trọ
  listForLandlord: (status?: AppointmentStatus) => get<Appointment[]>('/landlord/appointments', { params: { status } }),
  review: (id: string, body: { status: 'CONFIRMED' | 'REJECTED'; note?: string }) =>
    patch<Appointment>(`/landlord/appointments/${id}`, body),
}

const mock: typeof real = {
  create: ({ roomId, scheduledAt, note }) => {
    const room = db.rooms.find((r) => r.id === roomId)
    if (!room) return fail('Không tìm thấy phòng.')
    const created: Appointment = { id: nextId(), roomId, roomTitle: room.title, scheduledAt, note, status: 'PENDING' }
    db.appointments.unshift(created)
    return delay(created)
  },
  listMine: () => delay([...db.appointments]),
  listForLandlord: (status) => delay(db.appointments.filter((a) => !status || a.status === status)),
  review: (id, { status }) => {
    const a = db.appointments.find((x) => x.id === id)
    if (!a) return fail('Không tìm thấy lịch hẹn.')
    a.status = status
    return delay({ ...a })
  },
}

export const appointmentApi = env.isMocked('appointment') ? mock : real
