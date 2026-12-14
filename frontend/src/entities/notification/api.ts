import { api } from '@/shared/api/client'
import type { NotificationPage, UnreadCount } from './types'

export const notificationApi = {
  getAll(unreadOnly = false, page = 0, size = 20) {
    const params = new URLSearchParams({
      unreadOnly: String(unreadOnly),
      page: String(page),
      size: String(size),
    })
    return api<NotificationPage>(`/notifications?${params}`)
  },

  getUnreadCount() {
    return api<UnreadCount>('/notifications/unread-count')
  },

  markAsRead(id: string) {
    return api<void>(`/notifications/${encodeURIComponent(id)}/read`, {
      method: 'PATCH',
    })
  },

  markAllAsRead() {
    return api<void>('/notifications/read-all', { method: 'POST' })
  },
}
