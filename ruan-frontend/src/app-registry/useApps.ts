'use client'

import { useQuery } from '@tanstack/react-query'

import { apiClient } from '@/lib/client'
import { isRouteAllowed } from '@/lib/route-permissions'
import { sysMenuApi } from '@/modules/system/sysMenu/sysMenu.data'
import { useAuthStore } from '@/stores/auth'
import type { LoginAccount } from '@/types/auth'
import {
  resolveAccessibleMenuPath,
  resolveLandingPath,
  type MenuPathNode,
  type SysApp,
} from './apps'

export const APPS_QUERY_KEY = ['apps'] as const

export const appsApi = {
  /** 当前用户可见的启用应用（统一权限模型过滤） */
  listVisible: () => apiClient.get<SysApp[]>('/api/system/apps'),
}

export function useApps() {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated)
  return useQuery({
    queryKey: APPS_QUERY_KEY,
    queryFn: async () => {
      const response = await appsApi.listVisible()
      return Array.isArray(response.data) ? response.data : []
    },
    enabled: isAuthenticated,
    staleTime: 5 * 60 * 1000,
    gcTime: 10 * 60 * 1000,
    refetchOnWindowFocus: false,
    refetchOnMount: false,
    refetchOnReconnect: true,
    retry: 1,
  })
}

function sortVisibleApps(apps: SysApp[]): SysApp[] {
  return apps
    .filter((app) => app.status === undefined || app.status === 1)
    .slice()
    .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
}

/**
 * 按已加载的可见应用与用户路由权限计算落地页：
 * 优先首个可访问的 defaultPath；若都不可访问，则拉取对应应用菜单树取首个可访问菜单路径。
 */
export async function resolveLandingPathForApps(
  apps: SysApp[],
  user: LoginAccount | null,
): Promise<string> {
  const ordered = sortVisibleApps(Array.isArray(apps) ? apps : [])
  for (const app of ordered) {
    if (app.defaultPath && isRouteAllowed(app.defaultPath, user)) {
      return app.defaultPath
    }
  }
  for (const app of ordered) {
    try {
      const response = await sysMenuApi.getNavigationTree(app.appCode)
      const menuPath = resolveAccessibleMenuPath(
        response.data as unknown as readonly MenuPathNode[],
        app.basePath,
        user,
      )
      if (menuPath) return menuPath
    } catch {
      // 单个应用菜单拉取失败时继续尝试下一个应用
    }
  }
  return resolveLandingPath(apps, user)
}

/** 登录后按可见应用计算默认落地页；接口不可用时回退 /dashboard */
export async function fetchLandingPath(user: LoginAccount | null): Promise<string> {
  try {
    const response = await appsApi.listVisible()
    const apps = Array.isArray(response.data) ? response.data : []
    return await resolveLandingPathForApps(apps, user)
  } catch {
    return '/dashboard'
  }
}
