'use client'

import type { ReactNode } from 'react'
import { usePathname } from 'next/navigation'
import { ShieldAlert } from 'lucide-react'

import { usePermission } from '@/hooks/usePermission'
import { isRouteAllowed } from '@/lib/route-permissions'

export { ROUTE_PERMISSIONS, type RoutePermissionRule } from '@/lib/route-permissions'

/**
 * 路由级前端门禁：按 pathname 映射查看权限码，无权限时只渲染提示，
 * 不渲染页面组件（页面内的查询不会发出），也不依赖后端 403 兜底。超管放行。
 * 未匹配任何规则的路径默认拒绝。
 */
export function RoutePermissionGuard({ children }: { children: ReactNode }) {
  const pathname = usePathname() ?? ''
  const { user } = usePermission()
  const allowed = isRouteAllowed(pathname, user)

  if (!allowed) {
    return (
      <div
        role="alert"
        className="flex min-h-64 flex-col items-center justify-center gap-2 text-muted-foreground"
      >
        <ShieldAlert className="size-8" aria-hidden="true" />
        <p className="text-sm font-medium">未授权访问</p>
        <p className="text-xs">你没有访问当前页面的权限，请联系管理员。</p>
      </div>
    )
  }

  return <>{children}</>
}
