'use client'

import { createContext, useContext, useEffect, useMemo, type ReactNode } from 'react'
import { usePathname } from 'next/navigation'

import { useAuthStore } from '@/stores/auth'
import { useTabsStore } from '@/stores/tabs'
import { resolveAppByPathname, resolveFallbackApp, type SysApp } from './apps'
import { useApps } from './useApps'

interface AppContextValue {
  apps: SysApp[]
  currentApp: SysApp | null
  isLoading: boolean
}

const AppContext = createContext<AppContextValue>({
  apps: [],
  currentApp: null,
  isLoading: false,
})

/**
 * 当前应用上下文：按 pathname + base_path 最长前缀解析当前应用，
 * 并在应用切换时清空重建 TabBar（不按应用持久保留标签）。
 */
export function AppProvider({ children }: { children: ReactNode }) {
  const pathname = usePathname() ?? ''
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated)
  const { data: apps = [], isLoading } = useApps()

  const currentApp = useMemo(
    () => resolveAppByPathname(pathname, apps) ?? resolveFallbackApp(apps) ?? null,
    [pathname, apps],
  )

  const tabsAppCode = useTabsStore((state) => state.appCode)
  const resetForApp = useTabsStore((state) => state.resetForApp)

  useEffect(() => {
    if (!isAuthenticated || !currentApp) return
    if (tabsAppCode !== currentApp.appCode) {
      resetForApp(currentApp.appCode, {
        href: currentApp.defaultPath,
        title: currentApp.appName,
      })
    }
  }, [isAuthenticated, currentApp, tabsAppCode, resetForApp])

  const value = useMemo(
    () => ({ apps, currentApp, isLoading }),
    [apps, currentApp, isLoading],
  )

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>
}

export function useCurrentApp(): AppContextValue {
  return useContext(AppContext)
}
