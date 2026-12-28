'use client'

import { useRouter } from 'next/navigation'
import { Check, ChevronsUpDown } from 'lucide-react'

import { useCurrentApp } from '@/app-registry/AppProvider'
import type { SysApp } from '@/app-registry/apps'
import { Icon } from '@/components/ui/Icon'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { cn } from '@/lib/utils'

interface AppSwitcherProps {
  collapsed?: boolean
}

/** App Layout 品牌/应用标识区：展示当前应用并提供应用切换入口 */
export function AppSwitcher({ collapsed = false }: AppSwitcherProps) {
  const router = useRouter()
  const { apps, currentApp } = useCurrentApp()

  if (!currentApp) {
    return <div className="h-8 w-8 shrink-0 animate-pulse rounded-(--radius-ui-btn) bg-muted" />
  }

  const appIcon = currentApp.icon?.trim()
  const brand = (
    <>
      {appIcon ? (
        <Icon name={appIcon} size={18} className="shrink-0 text-primary" />
      ) : (
        <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-(--radius-ui-btn) bg-primary text-xs font-bold text-primary-foreground">
          {currentApp.appName.slice(0, 1)}
        </span>
      )}
      <span
        className={cn(
          'min-w-0 flex-1 truncate text-sm font-semibold text-foreground',
          collapsed && 'lg:hidden',
        )}
      >
        {currentApp.appName}
      </span>
    </>
  )

  if (apps.length <= 1) {
    return (
      <div
        className={cn(
          'flex min-w-0 items-center gap-2',
          collapsed && 'lg:w-full lg:justify-center lg:gap-0',
        )}
      >
        {brand}
      </div>
    )
  }

  /** 切换应用：一律跳转该应用 default_path；无权限时由 RoutePermissionGuard 显示未授权页面 */
  const handleSwitch = (app: SysApp) => {
    if (app.appCode === currentApp.appCode) return
    router.push(app.defaultPath)
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <button
          type="button"
          aria-label={`切换应用，当前 ${currentApp.appName}`}
          className={cn(
            'flex min-w-0 items-center gap-2 rounded-(--radius-ui-btn) px-1 py-1 text-left transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
            collapsed && 'lg:w-full lg:justify-center lg:gap-0',
          )}
        >
          {brand}
          <ChevronsUpDown
            className={cn('h-3.5 w-3.5 shrink-0 text-muted-foreground', collapsed && 'lg:hidden')}
            aria-hidden="true"
          />
        </button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start" className="w-60">
        <DropdownMenuLabel>切换应用</DropdownMenuLabel>
        {apps.map((app) => {
          const isCurrent = app.appCode === currentApp.appCode
          return (
            <DropdownMenuItem
              key={app.appCode}
              onClick={() => handleSwitch(app)}
            >
              {app.icon?.trim() ? (
                <Icon name={app.icon.trim()} size={16} />
              ) : (
                <span className="flex h-4 w-4 items-center justify-center rounded bg-primary/10 text-[10px] font-semibold text-primary">
                  {app.appName.slice(0, 1)}
                </span>
              )}
              <span className="min-w-0 flex-1 truncate">{app.appName}</span>
              {isCurrent && <Check className="h-4 w-4 shrink-0 text-primary" aria-hidden="true" />}
            </DropdownMenuItem>
          )
        })}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
