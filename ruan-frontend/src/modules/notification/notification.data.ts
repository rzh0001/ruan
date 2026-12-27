'use client'

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'

import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import type { NotificationQuery, NotificationVO, NotificationReadStatus } from './notification.types'

export const NOTIFICATION_QUERY_KEY = 'notification'
export const NOTIFICATION_POLL_INTERVAL_MS = 60 * 1000

export const notificationApi = {
  getPage: (params: NotificationQuery) =>
    apiClient.get<Page<NotificationVO>>('/api/notification', {
      params: {
        pageNum: params.pageNum ?? 1,
        pageSize: params.pageSize ?? 10,
        ...(params.category ? { category: params.category } : {}),
        ...(params.readStatus !== undefined ? { readStatus: params.readStatus } : {}),
      },
    }),

  getUnreadCount: (category?: string) =>
    apiClient.get<number>('/api/notification/unread-count', {
      params: category ? { category } : {},
    }),

  markRead: (id: string, version: number) =>
    apiClient.put<void>(`/api/notification/${encodeURIComponent(id)}/read`, undefined, {
      params: { version },
    }),

  markAllRead: (category?: string) =>
    apiClient.put<number>('/api/notification/read-all', undefined, {
      params: category ? { category } : {},
    }),

  remove: (id: string, version: number) =>
    apiClient.delete<void>(`/api/notification/${encodeURIComponent(id)}`, {
      params: { version },
    }),
}

const pollOptions = {
  refetchInterval: NOTIFICATION_POLL_INTERVAL_MS,
  refetchOnWindowFocus: true,
  staleTime: 10 * 1000,
  gcTime: 5 * 60 * 1000,
  retry: 1,
}

export function useUnreadNotificationCount(category?: string, enabled = true) {
  return useQuery({
    queryKey: [NOTIFICATION_QUERY_KEY, 'unread-count', category || 'all'],
    queryFn: () => notificationApi.getUnreadCount(category),
    ...pollOptions,
    enabled,
  })
}

export function useRecentNotifications(
  category?: string,
  readStatus?: NotificationReadStatus,
  enabled = true,
) {
  return useQuery({
    queryKey: [NOTIFICATION_QUERY_KEY, 'recent', category || 'all', readStatus ?? 'all'],
    queryFn: () => notificationApi.getPage({ pageNum: 1, pageSize: 10, category, readStatus }),
    ...pollOptions,
    enabled,
  })
}

export function useNotificationMutations() {
  const qc = useQueryClient()
  const invalidate = () => qc.invalidateQueries({ queryKey: [NOTIFICATION_QUERY_KEY] })

  const markRead = useMutation({
    mutationFn: ({ id, version }: { id: string; version: number }) =>
      notificationApi.markRead(id, version),
    onSuccess: invalidate,
    onError: (error) => {
      toast.error(error instanceof Error && error.message ? error.message : '标记已读失败')
    },
  })

  const markAllRead = useMutation({
    mutationFn: (category?: string) => notificationApi.markAllRead(category),
    onSuccess: (_data, category) => {
      void invalidate()
      if (category) {
        toast.success('当前分类已全部标记为已读')
      } else {
        toast.success('已全部标记为已读')
      }
    },
    onError: (error) => {
      toast.error(error instanceof Error && error.message ? error.message : '全部标记已读失败')
    },
  })

  const remove = useMutation({
    mutationFn: ({ id, version }: { id: string; version: number }) =>
      notificationApi.remove(id, version),
    onSuccess: invalidate,
    onError: (error) => {
      toast.error(error instanceof Error && error.message ? error.message : '删除通知失败')
    },
  })

  return { markRead, markAllRead, remove }
}
