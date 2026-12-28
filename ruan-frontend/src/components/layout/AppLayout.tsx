'use client'

import React, { useState } from 'react'
import dynamic from 'next/dynamic'
import { usePathname, useRouter } from 'next/navigation'
import { Building2, ChevronLeft, ChevronRight, Menu, X } from 'lucide-react'

import { useCurrentApp } from '@/app-registry/AppProvider'
import { Button } from '@/components/ui/button'
import { DeptSwitcher } from '@/components/DeptSwitcher'
import { useTabSync } from '@/hooks/useTabSync'
import { useNavigationMenu, getMenuBreadcrumb } from '@/hooks/useNavigationMenu'
import { ErrorBoundary } from '@/components/ErrorBoundary'
import { Breadcrumb } from '@/components/Breadcrumb'
import { NotificationBell } from '@/modules/notification/NotificationBell'
import { useAuthStore } from '@/stores/auth'
import { AppSwitcher } from './AppSwitcher'
import { ProfileFooter } from './ProfileFooter'

// 动态导入 Sidebar 和 TabBar，减少首屏 JS 体积
const Sidebar = dynamic(() => import('@/components/Sidebar').then((mod) => mod.Sidebar), { ssr: false })
const TabBar = dynamic(() => import('@/components/TabBar').then((mod) => mod.TabBar), { ssr: false })

interface AppLayoutProps {
  children: React.ReactNode
}

/**
 * 后台 App Layout（应用布局）：品牌/应用切换、侧边导航、顶栏上下文、TabBar、内容插槽、用户区。
 * 内容随当前应用数据变化；布局外框固定。
 */
export function AppLayout({ children }: AppLayoutProps) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false)
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false)
  const pathname = usePathname() ?? ''
  const router = useRouter()
  const { user, logout } = useAuthStore()
  const { currentApp } = useCurrentApp()
  const appCode = currentApp?.appCode
  const defaultPath = currentApp?.defaultPath

  // 获取当前应用导航菜单
  const { data: menuTree } = useNavigationMenu(appCode)

  // 同步当前路径与标签状态（含动态路径与查询参数）
  useTabSync({ menuTree, defaultPath })

  const handleLogout = () => {
    logout()
    router.replace('/login')
  }

  const getBreadcrumbItems = () => {
    if (!menuTree || !Array.isArray(menuTree) || menuTree.length === 0) {
      return []
    }
    const breadcrumbPath = getMenuBreadcrumb(menuTree, pathname)
    if (!breadcrumbPath || breadcrumbPath.length === 0) {
      return []
    }
    return breadcrumbPath.map((menu, index) => ({
      label: menu.menuName,
      href: index === breadcrumbPath.length - 1 ? undefined : menu.path,
    }))
  }

  return (
    <div className="h-screen flex bg-background">
      {/* 移动端侧边栏遮罩 */}
      {mobileSidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={() => setMobileSidebarOpen(false)}
        />
      )}

      {/* 侧边栏 - 固定宽度 */}
      <div
        className={`
        fixed inset-y-0 left-0 z-50 bg-card border-r border-border transform transition-all duration-300 ease-in-out
        lg:translate-x-0 lg:static lg:inset-0
        ${mobileSidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}
        ${sidebarCollapsed ? 'lg:w-16' : 'lg:w-64'}
        w-64
      `}
      >
        <div className="flex flex-col h-full">
          {/* 品牌/应用标识区：与右侧 header(h-14) 等高对齐 */}
          <div className="flex items-center justify-between h-14 px-3 border-b border-border">
            <AppSwitcher collapsed={sidebarCollapsed} />

            {/* 移动端关闭按钮 */}
            <Button
              variant="ghost"
              size="sm"
              className="lg:hidden"
              onClick={() => setMobileSidebarOpen(false)}
            >
              <X className="h-4 w-4" />
            </Button>

            {/* 桌面端折叠按钮 */}
            <Button
              variant="ghost"
              size="sm"
              className="hidden lg:inline-flex shrink-0"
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

          {/* 与右侧 TabBar 等高的 spacer，底边横线与 TabBar 底边对齐 */}
          <div className="h-10 shrink-0 border-b border-border" />

          {/* 导航菜单 */}
          <div className="flex-1 min-h-0">
            <Sidebar
              key={appCode ?? 'ruan-admin'}
              currentPath={pathname}
              collapsed={sidebarCollapsed}
              appCode={appCode}
              defaultPath={defaultPath}
            />
          </div>

          {/* 侧边栏底部个人信息 */}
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

      {/* 主内容区域 */}
      <div className="flex-1 flex flex-col overflow-hidden w-full max-w-full">
        {/* 顶部导航栏 */}
        <header className="bg-card border-b border-border">
          <div className="flex items-center justify-between h-14 px-4">
            <div className="flex items-center">
              <Button
                variant="ghost"
                size="sm"
                className="lg:hidden mr-2"
                onClick={() => setMobileSidebarOpen(true)}
              >
                <Menu className="h-4 w-4" />
              </Button>

              {/* 面包屑导航 */}
              <Breadcrumb
                items={getBreadcrumbItems()}
                homeHref={defaultPath ?? '/dashboard'}
              />
            </div>

            {/* 通知中心 + 当前部门展示/切换 */}
            <div className="flex items-center gap-2">
              <NotificationBell />
              {(user?.availableDepts?.length ?? 0) > 1 ? (
                <DeptSwitcher />
              ) : (
                <div className="hidden sm:flex items-center gap-2 rounded-(--radius-ui-btn) border border-border bg-muted/40 px-2.5 py-1.5 text-xs text-muted-foreground">
                  <Building2 className="h-3.5 w-3.5" />
                  <span className="max-w-[180px] truncate font-medium text-foreground">
                    {user?.deptName || '未分配部门'}
                  </span>
                </div>
              )}
            </div>
          </div>
        </header>

        {/* Tab栏 */}
        <div className="min-h-10">
          <TabBar />
        </div>

        {/* 页面内容 */}
        <main className="flex-1 overflow-y-auto overflow-x-hidden bg-background py-2 px-3 w-full">
          <div className="h-full w-full">
            <ErrorBoundary>{children}</ErrorBoundary>
          </div>
        </main>
      </div>
    </div>
  )
}
