'use client'

import { useId, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'
import { useRouter } from 'next/navigation'
import { Bell, CheckCheck, ExternalLink, Sparkles, X } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { useAuthStore } from '@/stores/auth'
import { cn } from '@/lib/utils'
import {
  useNotificationMutations,
  useRecentNotifications,
  useUnreadNotificationCount,
} from './notification.data'
import type { NotificationVO } from './notification.types'

// 平台支持任意自定义 category；面板提供常用快捷分类，其他分类仍可通过查询 API 消费
const CATEGORY_FILTERS = [
  {
    value: '',
    label: '全部',
    emptyTitle: '暂无通知',
    emptyDesc: '新的通知会在这里显示',
  },
  {
    value: 'system',
    label: '系统',
    emptyTitle: '暂无系统通知',
    emptyDesc: '系统相关的通知会在这里显示',
  },
  {
    value: 'pm',
    label: '项目',
    emptyTitle: '暂无项目通知',
    emptyDesc: '项目相关的通知会在这里显示',
  },
  {
    value: 'security',
    label: '安全',
    emptyTitle: '暂无安全通知',
    emptyDesc: '安全相关的通知会在这里显示',
  },
  {
    value: 'file',
    label: '文件',
    emptyTitle: '暂无文件通知',
    emptyDesc: '文件相关的通知会在这里显示',
  },
  {
    value: 'job',
    label: '任务',
    emptyTitle: '暂无任务通知',
    emptyDesc: '任务相关的通知会在这里显示',
  },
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
  const idPrefix = useId()
  const tabRefs = useRef<Array<HTMLButtonElement | null>>([])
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
  const activeIndex = Math.max(
    0,
    CATEGORY_FILTERS.findIndex((item) => item.value === category),
  )
  const activeFilter = CATEGORY_FILTERS[activeIndex]
  const panelId = `${idPrefix}-notification-tabpanel`
  const tabIdOf = (index: number) => `${idPrefix}-notification-tab-${index}`

  const handleTabKeyDown = (event: KeyboardEvent<HTMLButtonElement>, index: number) => {
    let nextIndex: number
    if (event.key === 'ArrowRight') {
      nextIndex = (index + 1) % CATEGORY_FILTERS.length
    } else if (event.key === 'ArrowLeft') {
      nextIndex = (index - 1 + CATEGORY_FILTERS.length) % CATEGORY_FILTERS.length
    } else if (event.key === 'Home') {
      nextIndex = 0
    } else if (event.key === 'End') {
      nextIndex = CATEGORY_FILTERS.length - 1
    } else {
      return
    }
    event.preventDefault()
    setCategory(CATEGORY_FILTERS[nextIndex].value)
    tabRefs.current[nextIndex]?.focus()
  }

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
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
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
      </DialogTrigger>
      <DialogContent
        showCloseButton={false}
        width="80%"
        contentClassName="flex min-h-0 flex-1 flex-col"
        className="h-[min(80vh,840px)] p-0"
        data-testid="notification-panel"
      >
        <DialogDescription className="sr-only">查看和管理站内通知</DialogDescription>

        <div className="flex h-20 shrink-0 items-center justify-between border-b border-border px-7">
          <div className="flex items-center gap-3.5">
            <span className="flex h-10 w-10 items-center justify-center rounded-(--radius-ui-card) bg-primary/10 text-primary">
              <Bell className="h-5 w-5" />
            </span>
            <DialogTitle className="text-xl font-semibold">消息通知</DialogTitle>
          </div>
          <div className="flex items-center gap-6">
            <Button
              type="button"
              variant="ghost"
              size="sm"
              className="h-8 px-2 text-sm text-foreground"
              disabled={(category ? filteredUnread === 0 : unreadCount === 0) || markAllRead.isPending}
              onClick={() => markAllRead.mutate(category || undefined)}
            >
              <CheckCheck className="h-4 w-4" />
              全部标记为已读
            </Button>
            <DialogClose asChild>
              <button
                type="button"
                aria-label="关闭消息通知"
                className="flex h-7 w-7 items-center justify-center rounded-(--radius-ui-icon-button) text-foreground transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              >
                <X className="h-5 w-5" />
              </button>
            </DialogClose>
          </div>
        </div>

        <div
          className="flex h-16 shrink-0 items-center gap-10 overflow-x-auto border-b border-border px-7"
          role="tablist"
          aria-label="通知分类"
        >
          {CATEGORY_FILTERS.map((item, index) => {
            const active = index === activeIndex
            return (
              <button
                key={item.value || 'all'}
                ref={(node) => {
                  tabRefs.current[index] = node
                }}
                id={tabIdOf(index)}
                type="button"
                role="tab"
                aria-selected={active}
                aria-controls={panelId}
                tabIndex={active ? 0 : -1}
                onClick={() => setCategory(item.value)}
                onKeyDown={(event) => handleTabKeyDown(event, index)}
                className={cn(
                  'relative flex h-full shrink-0 items-center text-base transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                  active
                    ? 'font-semibold text-foreground after:absolute after:inset-x-0 after:bottom-0 after:h-0.5 after:bg-primary'
                    : 'text-foreground hover:text-primary',
                )}
              >
                {item.label}
              </button>
            )
          })}
        </div>

        <div
          id={panelId}
          role="tabpanel"
          aria-labelledby={tabIdOf(activeIndex)}
          tabIndex={0}
          className="min-h-0 flex-1 overflow-y-auto focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          {isLoading ? (
            <div className="space-y-2 px-7 py-4" data-testid="notification-loading">
              <div className="h-12 animate-pulse rounded-(--radius-ui-btn) bg-muted" />
              <div className="h-12 animate-pulse rounded-(--radius-ui-btn) bg-muted" />
            </div>
          ) : items.length === 0 ? (
            <div
              className="flex h-full flex-col items-center justify-center px-4"
              data-testid="notification-empty"
            >
              <div className="relative mb-6 h-28 w-28">
                <div className="flex h-28 w-28 items-center justify-center rounded-full bg-muted text-muted-foreground/60">
                  <Bell className="h-11 w-11" strokeWidth={1.5} />
                </div>
                <span
                  aria-hidden="true"
                  className="absolute -top-0.5 -right-0.5 flex h-8 w-8 items-center justify-center rounded-full bg-primary/10 text-primary"
                >
                  <Sparkles className="h-4 w-4" />
                </span>
              </div>
              <p className="mb-2.5 text-base text-muted-foreground">{activeFilter.emptyTitle}</p>
              <p className="text-sm text-muted-foreground/80">{activeFilter.emptyDesc}</p>
            </div>
          ) : (
            <ul className="divide-y divide-border/60 px-7" aria-busy={isFetching}>
              {items.slice(0, 10).map((item) => (
                <li key={item.id}>
                  <button
                    type="button"
                    onClick={() => handleClickItem(item)}
                    className={cn(
                      'flex w-full items-start gap-3.5 px-3 py-4 text-left transition-colors hover:bg-muted/60',
                      item.readStatus === 0 ? 'bg-primary/[0.03]' : '',
                    )}
                  >
                    <span
                      aria-hidden="true"
                      className={cn(
                        'mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-(--radius-ui-btn)',
                        item.readStatus === 0
                          ? 'bg-primary/10 text-primary'
                          : 'bg-muted text-muted-foreground',
                      )}
                    >
                      <Bell className="h-4 w-4" />
                    </span>
                    <span className="min-w-0 flex-1">
                      <span className="flex items-center justify-between gap-3">
                        <span className="flex min-w-0 items-center gap-2">
                          {item.readStatus === 0 && (
                            <span
                              aria-hidden="true"
                              className="h-1.5 w-1.5 shrink-0 rounded-full bg-primary"
                            />
                          )}
                          <span className="truncate text-sm font-medium text-foreground">
                            {item.title}
                          </span>
                        </span>
                        <span className="shrink-0 text-xs text-muted-foreground">
                          {formatNotificationTime(item.created)}
                        </span>
                      </span>
                      {item.content && (
                        <span className="mt-1.5 line-clamp-2 block text-sm text-muted-foreground">
                          {item.content}
                        </span>
                      )}
                      <span className="mt-2 flex items-center justify-between text-xs text-muted-foreground">
                        <span>{item.category}</span>
                        {isSafeInternalTargetUrl(item.targetUrl) && (
                          <ExternalLink className="h-3.5 w-3.5" />
                        )}
                      </span>
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      </DialogContent>
    </Dialog>
  )
}
