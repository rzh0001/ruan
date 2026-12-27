'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { Bell, CheckCheck, ExternalLink, Inbox } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useAuthStore } from '@/stores/auth'
import { cn } from '@/lib/utils'
import {
  useNotificationMutations,
  useRecentNotifications,
  useUnreadNotificationCount,
} from './notification.data'
import type { NotificationVO } from './notification.types'

// 平台支持任意自定义 category；顶栏面板提供常用快捷分类，其他分类仍可通过查询 API 消费
const CATEGORY_FILTERS = [
  { value: '', label: '全部' },
  { value: 'system', label: '系统' },
  { value: 'pm', label: '项目' },
  { value: 'security', label: '安全' },
  { value: 'file', label: '文件' },
  { value: 'job', label: '任务' },
] as const

export function isSafeInternalTargetUrl(url?: string | null): url is string {
  return typeof url === 'string' && url.startsWith('/') && !url.startsWith('//') && !url.includes('\\')
}

export function formatNotificationTime(value?: string): string {
  if (!value) {
    return ''
  }
  const time = new Date(value.replace(' ', 'T')).getTime()
  if (Number.isNaN(time)) {
    return ''
  }
  const diffMinutes = Math.max(0, Math.floor((Date.now() - time) / 60000))
  if (diffMinutes < 1) {
    return '刚刚'
  }
  if (diffMinutes < 60) {
    return `${diffMinutes} 分钟前`
  }
  const diffHours = Math.floor(diffMinutes / 60)
  if (diffHours < 24) {
    return `${diffHours} 小时前`
  }
  const diffDays = Math.floor(diffHours / 24)
  if (diffDays < 7) {
    return `${diffDays} 天前`
  }
  return value.slice(0, 10)
}

export function NotificationBell() {
  const [open, setOpen] = useState(false)
  const [category, setCategory] = useState('')
  const router = useRouter()
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated)

  const { data: unreadData } = useUnreadNotificationCount(undefined, isAuthenticated)
  const { data: pageData, isLoading, isFetching } = useRecentNotifications(
    category || undefined,
    undefined,
    open,
  )
  const { markRead, markAllRead } = useNotificationMutations()

  const unreadCount = typeof unreadData?.data === 'number' ? unreadData.data : 0
  const items = pageData?.data?.records ?? []
  const filteredUnread = items.filter((item) => item.readStatus === 0).length

  const handleClickItem = (item: NotificationVO) => {
    if (item.readStatus === 0) {
      markRead.mutate({ id: item.id, version: item.version })
    }
    if (isSafeInternalTargetUrl(item.targetUrl)) {
      setOpen(false)
      router.push(item.targetUrl)
    }
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <button
          type="button"
          aria-label={unreadCount > 0 ? `通知中心，${unreadCount} 条未读` : '通知中心'}
          className="relative flex h-8 w-8 items-center justify-center rounded-(--radius-ui-btn) text-foreground transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          <Bell className="h-4 w-4" />
          {unreadCount > 0 && (
            <span
              data-testid="notification-badge"
              className="absolute -top-0.5 -right-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-primary px-1 text-[10px] font-semibold leading-none text-primary-foreground"
            >
              {unreadCount > 99 ? '99+' : unreadCount}
            </span>
          )}
        </button>
      </PopoverTrigger>
      <PopoverContent align="end" className="w-96 p-0" data-testid="notification-panel">
        <div className="flex items-center justify-between border-b border-border px-3.5 py-2.5">
          <div className="flex items-center gap-2">
            <span className="text-sm font-semibold">通知</span>
            {unreadCount > 0 && (
              <span className="rounded-full bg-primary/10 px-2 py-0.5 text-xs text-primary">
                {unreadCount} 未读
              </span>
            )}
          </div>
          <Button
            type="button"
            variant="ghost"
            size="sm"
            className="h-7 px-2 text-xs text-foreground"
            disabled={(category ? filteredUnread === 0 : unreadCount === 0) || markAllRead.isPending}
            onClick={() => markAllRead.mutate(category || undefined)}
          >
            <CheckCheck className="h-3.5 w-3.5" />
            全部已读
          </Button>
        </div>

        <div className="flex items-center gap-1 overflow-x-auto border-b border-border px-3 py-2">
          {CATEGORY_FILTERS.map((item) => (
            <button
              key={item.value || 'all'}
              type="button"
              onClick={() => setCategory(item.value)}
              className={cn(
                'shrink-0 rounded-(--radius-ui-btn) px-2 py-1 text-xs transition-colors',
                category === item.value
                  ? 'bg-primary/10 font-medium text-primary'
                  : 'text-foreground hover:bg-muted',
              )}
            >
              {item.label}
            </button>
          ))}
        </div>

        <div className="max-h-96 overflow-y-auto">
          {isLoading ? (
            <div className="space-y-2 px-3.5 py-3" data-testid="notification-loading">
              <div className="h-12 animate-pulse rounded-(--radius-ui-btn) bg-muted" />
              <div className="h-12 animate-pulse rounded-(--radius-ui-btn) bg-muted" />
            </div>
          ) : items.length === 0 ? (
            <div className="flex flex-col items-center justify-center gap-2 px-4 py-10 text-center text-muted-foreground">
              <Inbox className="h-8 w-8 opacity-60" />
              <p className="text-xs">暂无通知</p>
            </div>
          ) : (
            <ul className="divide-y divide-border/60" aria-busy={isFetching}>
              {items.slice(0, 10).map((item) => (
                <li key={item.id}>
                  <button
                    type="button"
                    onClick={() => handleClickItem(item)}
                    className={cn(
                      'flex w-full items-start gap-2.5 px-3.5 py-2.5 text-left transition-colors hover:bg-muted/60',
                      item.readStatus === 0 ? 'bg-primary/[0.03]' : '',
                    )}
                  >
                    <span
                      aria-hidden="true"
                      className={cn(
                        'mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full',
                        item.readStatus === 0 ? 'bg-primary' : 'bg-transparent',
                      )}
                    />
                    <span className="min-w-0 flex-1">
                      <span className="flex items-center justify-between gap-2">
                        <span className="truncate text-xs font-medium text-foreground">
                          {item.title}
                        </span>
                        <span className="shrink-0 text-[11px] text-muted-foreground">
                          {formatNotificationTime(item.created)}
                        </span>
                      </span>
                      {item.content && (
                        <span className="mt-0.5 line-clamp-2 block text-xs text-muted-foreground">
                          {item.content}
                        </span>
                      )}
                      <span className="mt-1 flex items-center justify-between text-[11px] text-muted-foreground">
                        <span>{item.category}</span>
                        {isSafeInternalTargetUrl(item.targetUrl) && (
                          <ExternalLink className="h-3 w-3" />
                        )}
                      </span>
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      </PopoverContent>
    </Popover>
  )
}
