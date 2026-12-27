export type NotificationReadStatus = 0 | 1

export interface NotificationVO {
  id: string
  channel: string
  category: string
  eventType: string
  title: string
  content: string
  targetType?: string | null
  targetId?: string | null
  targetUrl?: string | null
  actorId?: string | null
  payloadJson?: string | null
  readStatus: number
  readAt?: string | null
  version: number
  created?: string
}

export interface NotificationQuery {
  pageNum?: number
  pageSize?: number
  category?: string
  readStatus?: NotificationReadStatus
}
