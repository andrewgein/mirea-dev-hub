export interface Notification {
  id: string
  text: string
  occurredAt: string
  createdAt: string
  readAt: string | null
}

export interface NotificationPage {
  content: Notification[]
  page: {
    number: number
    size: number
    totalElements: number
    totalPages: number
  }
}

export interface UnreadCount {
  count: number
}
