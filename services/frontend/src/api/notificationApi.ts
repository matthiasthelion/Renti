// notification-service · FC-05
import { env } from '@/config/env'
import * as db from '@/mocks/db'
import { delay } from '@/mocks/utils'
import type { AppNotification } from '@/types/domain'
import { get, patch } from './http'

const real = {
  listMine: () => get<AppNotification[]>('/me/notifications'),
  markRead: (id: string) => patch<void>(`/me/notifications/${id}/read`),
}

const mock: typeof real = {
  listMine: () => delay(db.notifications.map((n) => ({ ...n }))),
  markRead: (id) => {
    const n = db.notifications.find((x) => x.id === id)
    if (n) n.isRead = true
    return delay(undefined)
  },
}

export const notificationApi = env.isMocked('notification') ? mock : real
