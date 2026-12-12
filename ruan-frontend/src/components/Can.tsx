'use client'

import type { ReactNode } from 'react'
import { usePermission } from '@/hooks/usePermission'

interface CanProps {
  /** 单个权限码（三段式，如 system:account:create） */
  code?: string
  /** 多个权限码，配合 mode 使用 */
  codes?: string[]
  /** 'any'：满足任一；'all'：全部满足。默认 'any' */
  mode?: 'any' | 'all'
  /** 角色码 */
  role?: string
  /** 条件不满足时的替代内容，默认 null（不渲染） */
  fallback?: ReactNode
  children: ReactNode
}

/**
 * 声明式权限门禁：仅在满足条件时渲染 children。
 *
 * 用法：
 *   <Can code="system:account:create">
 *     <Button>新增</Button>
 *   </Can>
 *   <Can codes={['system:account:update', 'system:account:delete']} mode="any">...</Can>
 */
export function Can({
  code,
  codes,
  mode = 'any',
  role,
  fallback = null,
  children,
}: CanProps) {
  const { hasPermission, hasAnyPermission, hasAllPermissions, hasRole } =
    usePermission()

  // 失败关闭：未声明任何门禁条件，或条件全部未满足时，一律不渲染。
  // 不再用 allowed=true 兜底，避免权限数据未加载/未授权时短暂或长期泄漏操作入口。
  const checks: boolean[] = []
  if (code) {
    checks.push(hasPermission(code))
  }
  if (codes && codes.length > 0) {
    checks.push(mode === 'all' ? hasAllPermissions(codes) : hasAnyPermission(codes))
  }
  if (role) {
    checks.push(hasRole(role))
  }
  const allowed = checks.length > 0 && checks.every(Boolean)

  return <>{allowed ? children : fallback}</>
}
