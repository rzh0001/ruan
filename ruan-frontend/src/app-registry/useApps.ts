'use client'

import { useQuery } from '@tanstack/react-query'

import { apiClient } from '@/lib/client'
import { useAuthStore } from '@/stores/auth'
import { resolveLandingPath, type SysApp } from './apps'

export const APPS_QUERY_KEY = ['apps'] as const

export const appsApi = {
  /** 全部启用应用（后端不做权限过滤；无权限进入由路由守卫处理） */
  listEnabled: () => apiClient.get<SysApp[]>('/api/system/apps'),
}

export function useApps() {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated)
  return useQuery({
    queryKey: APPS_QUERY_KEY,
    queryFn: async () => {
      const response = await appsApi.listEnabled()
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

/**
 * 按已加载的启用应用计算登录落地页：sortOrder 最小应用的 defaultPath。
 * 不做权限筛选、不做菜单兜底；无权访问时由 RoutePermissionGuard 显示未授权页面。
 */
export function resolveLandingPathForApps(apps: SysApp[]): string {
  return resolveLandingPath(Array.isArray(apps) ? apps : [])
}

/** 登录后按启用应用计算默认落地页；接口不可用时回退 /dashboard */
export async function fetchLandingPath(): Promise<string> {
  try {
    const response = await appsApi.listEnabled()
    const apps = Array.isArray(response.data) ? response.data : []
    return resolveLandingPathForApps(apps)
  } catch {
    return '/dashboard'
  }
}
