'use client'

import { useCallback, useMemo } from 'react'
import { useAuthStore } from '@/stores/auth'
import {
  hasAllPermissions,
  hasAnyPermission,
  hasPermission as checkPermission,
  hasRole as checkRole,
  isSuperAdmin as checkSuperAdmin,
} from '@/lib/permission'

export interface UsePermissionReturn {
  /** 当前登录账户（可能为 null） */
  user: ReturnType<typeof useAuthStore.getState>['user']
  /** 是否超级管理员 */
  isSuperAdmin: boolean
  /** 是否拥有某一权限码（三段式，如 system:account:create） */
  hasPermission: (code: string) => boolean
  /** 是否拥有 codes 中任意一个权限码 */
  hasAnyPermission: (codes: string[]) => boolean
  /** 是否拥有 codes 中全部权限码 */
  hasAllPermissions: (codes: string[]) => boolean
  /** 是否拥有某一角色 */
  hasRole: (role: string) => boolean
}

/**
 * 权限判断 Hook。
 * 消费登录时后端下发的 user.permissions / user.roles / user.superAdmin，
 * 供按钮级、操作级访问控制使用。
 */
export function usePermission(): UsePermissionReturn {
  const user = useAuthStore((state) => state.user)

  const isSuperAdmin = useMemo(() => checkSuperAdmin(user), [user])

  const hasPermission = useCallback(
    (code: string) => checkPermission(user, code),
    [user]
  )
  const hasAny = useCallback(
    (codes: string[]) => hasAnyPermission(user, codes),
    [user]
  )
  const hasAll = useCallback(
    (codes: string[]) => hasAllPermissions(user, codes),
    [user]
  )
  const hasRole = useCallback((role: string) => checkRole(user, role), [user])

  return {
    user,
    isSuperAdmin,
    hasPermission,
    hasAnyPermission: hasAny,
    hasAllPermissions: hasAll,
    hasRole,
  }
}
