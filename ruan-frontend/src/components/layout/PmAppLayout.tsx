'use client'

import React, { useState } from 'react'
import dynamic from 'next/dynamic'
import { usePathname, useRouter } from 'next/navigation'
import { ChevronLeft, ChevronRight, Menu, X } from 'lucide-react'

import { useCurrentApp } from '@/app-registry/AppProvider'
import { Button } from '@/components/ui/button'
import { Breadcrumb } from '@/components/Breadcrumb'
import { ErrorBoundary } from '@/components/ErrorBoundary'
import { NotificationBell } from '@/modules/notification/NotificationBell'
import { useNavigationMenu, getMenuBreadcrumb } from '@/hooks/useNavigationMenu'
import { useAuthStore } from '@/stores/auth'
import { AppSwitcher } from './AppSwitcher'
import { ProfileFooter } from './ProfileFooter'
import { ProjectSwitcher } from './ProjectSwitcher'

const Sidebar = dynamic(() => import('@/components/Sidebar').then((mod) => mod.Sidebar), { ssr: false })

interface PmAppLayoutProps {
  children: React.ReactNode
}

/**
 * PM 独立 App Layout（Linear 风格）：更紧凑的侧栏与顶栏。
 * 复用登录态/权限/主题/apiClient/React Query/UI/通知铃铛；
 * 左上角应用切换器与顶栏项目切换器相互独立，不放部门切换器（PM 按项目维度组织）。
 */
export function PmAppLayout({ children }: PmAppLayoutProps) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false)
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false)
  const pathname = usePathname() ?? ''
  const router = useRouter()
  const { user, logout } = useAuthStore()
  const { currentApp } = useCurrentApp()
  const appCode = currentApp?.appCode
  const defaultPath = currentApp?.defaultPath

  const { data: menuTree } = useNavigationMenu(appCode)

  const handleLogout = () => {
    logout()
    router.replace('/login')
  }

  const breadcrumbItems = React.useMemo(() => {
    if (!menuTree || !Array.isArray(menuTree) || menuTree.length === 0) return []
    const breadcrumbPath = getMenuBreadcrumb(menuTree, pathname)
    if (!breadcrumbPath || breadcrumbPath.length === 0) return []
    return breadcrumbPath.map((menu, index) => ({
      label: menu.menuName,
      href: index === breadcrumbPath.length - 1 ? undefined : menu.path,
    }))
  }, [menuTree, pathname])

  return (
    <div className="h-screen flex bg-background">
      {mobileSidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={() => setMobileSidebarOpen(false)}
        />
      )}

      {/* 紧凑侧栏 */}
      <div
        className={`
          fixed inset-y-0 left-0 z-50 bg-muted/20 border-r border-border/80 transform transition-all duration-200 ease-out
          lg:translate-x-0 lg:static lg:inset-0
          ${mobileSidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}
          ${sidebarCollapsed ? 'lg:w-14' : 'lg:w-56'}
          w-56
        `}
      >
        <div className="flex flex-col h-full">
          <div className="flex items-center justify-between h-12 px-2.5 border-b border-border/70">
            <AppSwitcher collapsed={sidebarCollapsed} />

            <Button
              variant="ghost"
              size="sm"
              className="lg:hidden h-7 w-7 p-0"
              onClick={() => setMobileSidebarOpen(false)}
              aria-label="关闭侧边栏"
            >
              <X className="h-4 w-4" />
            </Button>

            <Button
              variant="ghost"
              size="sm"
              className="hidden lg:inline-flex shrink-0 h-7 w-7 p-0"
              onClick={() => setSidebarCollapsed(!sidebarCollapsed)}
              aria-label={sidebarCollapsed ? '展开侧边栏' : '收起侧边栏'}
            >
              {sidebarCollapsed ? (
                <ChevronRight className="h-4 w-4" />
              ) : (
                <ChevronLeft className="h-4 w-4" />
              )}
            </Button>
          </div>

          <div className="h-9 shrink-0 border-b border-border/70" />

          <div className="flex-1 min-h-0">
            <Sidebar
              key={appCode ?? 'pm-workspace'}
              currentPath={pathname}
              collapsed={sidebarCollapsed}
              appCode={appCode}
              defaultPath={defaultPath}
            />
          </div>

          <ProfileFooter
            user={user}
            collapsed={sidebarCollapsed}
            onOpenSettings={() => {
              setMobileSidebarOpen(false)
              router.push('/system/profile')
            }}
            onLogout={handleLogout}
          />
        </div>
      </div>

      <div className="flex-1 flex flex-col overflow-hidden w-full max-w-full">
        <header className="bg-background/95 border-b border-border/70">
          <div className="flex items-center justify-between h-12 px-3">
            <div className="flex items-center min-w-0">
              <Button
                variant="ghost"
                size="sm"
                className="lg:hidden mr-1 h-7 w-7 p-0"
                onClick={() => setMobileSidebarOpen(true)}
                aria-label="打开侧边栏"
              >
                <Menu className="h-4 w-4" />
              </Button>
              <Breadcrumb items={breadcrumbItems} homeHref={defaultPath ?? '/pm/project'} />
            </div>

            <div className="flex items-center gap-1.5">
              <ProjectSwitcher />
              <NotificationBell />
            </div>
          </div>
        </header>

        <main className="flex-1 min-h-0 overflow-hidden bg-background w-full">
          <ErrorBoundary>{children}</ErrorBoundary>
        </main>
      </div>
    </div>
  )
}
