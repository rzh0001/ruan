'use client'

import Image from 'next/image'
import { ChevronUp, LogOut, Settings } from 'lucide-react'

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import type { LoginAccount } from '@/types/auth'

export interface ProfileFooterProps {
  user: LoginAccount | null
  collapsed: boolean
  onOpenSettings: () => void
  onLogout: () => void
}

/** 侧边栏底部个人入口：紧凑单行，点击头像/昵称可进入个人设置或退出登录 */
export function ProfileFooter({ user, collapsed, onOpenSettings, onLogout }: ProfileFooterProps) {
  const displayName = user?.nickname || user?.loginName || '用户'

  return (
    <div className="border-t border-border px-2 py-1.5">
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <button
            type="button"
            aria-label="个人设置与退出登录"
            className={`group flex w-full items-center rounded-(--radius-ui-btn) text-left transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring ${
              collapsed ? 'lg:justify-center lg:p-1.5' : 'gap-2 px-1.5 py-1'
            }`}
          >
            {user?.avatar ? (
              <Image
                src={user.avatar}
                alt=""
                width={24}
                height={24}
                unoptimized
                className="h-6 w-6 shrink-0 rounded-full object-cover ring-1 ring-border"
              />
            ) : (
              <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-primary text-[11px] font-semibold text-primary-foreground">
                {displayName.slice(0, 1)}
              </span>
            )}
            {!collapsed && (
              <>
                <span className="min-w-0 flex-1 truncate text-xs font-medium text-foreground">
                  {displayName}
                </span>
                <ChevronUp className="h-3.5 w-3.5 shrink-0 text-muted-foreground opacity-0 transition-opacity group-hover:opacity-100" />
              </>
            )}
          </button>
        </DropdownMenuTrigger>
        <DropdownMenuContent side="top" align="start" className="w-56">
          <div className="px-2 py-1.5">
            <p className="truncate text-sm font-medium">{displayName}</p>
            {user?.loginName && (
              <p className="truncate text-xs text-muted-foreground">{user.loginName}</p>
            )}
          </div>
          <DropdownMenuSeparator />
          <DropdownMenuItem onClick={onOpenSettings}>
            <Settings className="h-4 w-4" />
            <span>个人设置</span>
          </DropdownMenuItem>
          <DropdownMenuSeparator />
          <DropdownMenuItem onClick={onLogout}>
            <LogOut className="h-4 w-4" />
            <span>退出登录</span>
          </DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
    </div>
  )
}
