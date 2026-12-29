'use client'

import { useMemo, useState } from 'react'
import { useRouter } from 'next/navigation'
import { useQuery } from '@tanstack/react-query'
import { CheckCheck } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmViewHead } from '@/modules/pm/PmViewHead'
import { pmTimeCompact } from '@/modules/pm/pm.shared'
import { isSafeInternalTargetUrl } from '@/modules/notification/NotificationBell'
import {
  NOTIFICATION_QUERY_KEY,
  NOTIFICATION_POLL_INTERVAL_MS,
  notificationApi,
  useNotificationMutations,
} from '@/modules/notification/notification.data'
import type { NotificationVO } from '@/modules/notification/notification.types'

const EVENT_LABELS: Record<string, string> = {
  'pm.task.assign': '指派',
  'pm.task.comment': '评论',
  'pm.task.status': '状态变更',
  'pm.task.edit': '编辑',
}

const selectClass =
  'h-6 rounded-(--radius-ui-input) border border-border bg-background px-2 text-[11.5px] text-foreground'

function eventLabel(eventType: string): string {
  return EVENT_LABELS[eventType] ?? eventType
}

/** 收件箱：PM 分类通知（category=pm），支持按事件类型筛选、标为已读与点击跳转 */
export function InboxPage() {
  const router = useRouter()
  const [eventFilter, setEventFilter] = useState('')
  const { markRead, markAllRead } = useNotificationMutations()

  const notificationsQuery = useQuery({
    queryKey: [NOTIFICATION_QUERY_KEY, 'inbox', 'pm'],
    queryFn: () => notificationApi.getPage({ pageNum: 1, pageSize: 100, category: 'pm' }),
    refetchInterval: NOTIFICATION_POLL_INTERVAL_MS,
    refetchOnWindowFocus: true,
    staleTime: 10 * 1000,
    retry: 1,
  })

  const items = useMemo(
    () => notificationsQuery.data?.data?.records ?? [],
    [notificationsQuery.data],
  )
  const filtered = useMemo(
    () => (eventFilter ? items.filter((item) => item.eventType === eventFilter) : items),
    [items, eventFilter],
  )
  const unreadCount = useMemo(
    () => items.filter((item) => item.readStatus === 0).length,
    [items],
  )

  const handleOpen = (item: NotificationVO) => {
    if (item.readStatus === 0) {
      void markRead.mutateAsync({ id: item.id, version: item.version })
    }
    if (isSafeInternalTargetUrl(item.targetUrl)) {
      router.push(item.targetUrl)
    }
  }

  return (
    <div className="flex h-full flex-col">
      <PmViewHead
        title="收件箱"
        subtitle={`${unreadCount} 条未读 · 按时间倒序`}
        actions={
          <Button
            size="sm"
            variant="outline"
            disabled={unreadCount === 0 || markAllRead.isPending}
            onClick={() => markAllRead.mutate('pm')}
          >
            <CheckCheck className="h-3.5 w-3.5" />
            全部标为已读
          </Button>
        }
      />

      <div className="flex flex-wrap items-center gap-1.5 px-5 pb-2.5">
        <select
          aria-label="通知分类筛选"
          className={selectClass}
          value={eventFilter}
          onChange={(event) => setEventFilter(event.target.value)}
        >
          <option value="">分类：全部</option>
          {Object.entries(EVENT_LABELS).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto">
        {notificationsQuery.isLoading && (
          <p className="px-5 text-sm text-muted-foreground">加载通知中...</p>
        )}
        {notificationsQuery.error && (
          <p className="px-5 text-sm text-destructive">
            {notificationsQuery.error instanceof Error
              ? notificationsQuery.error.message
              : '通知加载失败'}
          </p>
        )}
        {!notificationsQuery.isLoading && filtered.length === 0 && (
          <p className="px-5 text-sm text-muted-foreground">暂无通知</p>
        )}
        {filtered.map((item) => {
          const unread = item.readStatus === 0
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => handleOpen(item)}
              className={`flex w-full items-start gap-2.5 border-b border-border px-5 py-2.5 text-left transition-colors hover:bg-muted/40 ${
                unread ? 'bg-primary/5' : ''
              }`}
            >
              <span
                className={`mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full ${
                  unread ? 'bg-primary' : 'bg-transparent'
                }`}
                aria-hidden="true"
              />
              <PmAvatar name={item.title} seed={item.id} size={20} className="mt-0.5" />
              <span className="min-w-0 flex-1">
                <span className="block truncate text-[11.5px] font-semibold text-foreground">
                  {item.title}
                </span>
                <span className="mt-0.5 block text-[11.5px] text-muted-foreground">
                  {item.content}
                </span>
                <span className="mt-1 flex flex-wrap items-center gap-2 text-[10.5px] text-muted-foreground">
                  <span>{eventLabel(item.eventType)}</span>
                  <span>{pmTimeCompact(item.created)}</span>
                  {item.targetUrl && <span className="font-mono">{item.targetUrl}</span>}
                </span>
              </span>
            </button>
          )
        })}
      </div>
    </div>
  )
}
