'use client'

import React, { useState } from 'react'
import dynamic from 'next/dynamic'
import { usePathname, useRouter } from 'next/navigation'
import { Menu, X, LogOut, Settings, ChevronLeft, ChevronRight, ChevronUp, Building2 } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { 
  DropdownMenu, 
  DropdownMenuContent, 
  DropdownMenuItem, 
  DropdownMenuSeparator, 
  DropdownMenuTrigger 
} from '@/components/ui/dropdown-menu'

import { useAuthStore } from '@/stores/auth'
import { DeptSwitcher } from '@/components/DeptSwitcher'
import { ThemeSwitcher } from '@/components/ThemeSwitcher'
import { useTabSync } from '@/hooks/useTabSync'
import { useNavigationMenu, getMenuBreadcrumb } from '@/hooks/useNavigationMenu'
import { ErrorBoundary } from '@/components/ErrorBoundary'
import { Breadcrumb } from '@/components/Breadcrumb'
import type { LoginAccount } from '@/types/auth'

// 动态导入 Sidebar 和 TabBar，减少首屏 JS 体积
const Sidebar = dynamic(() => import('@/components/Sidebar').then(mod => mod.Sidebar), { ssr: false })
const TabBar = dynamic(() => import('@/components/TabBar').then(mod => mod.TabBar), { ssr: false })

interface DashboardLayoutProps {
  children: React.ReactNode
}

interface ProfileFooterProps {
  user: LoginAccount | null
  collapsed: boolean
  onOpenSettings: () => void
  onLogout: () => void
}

/** 侧边栏底部个人信息入口：点击头像/昵称可进入个人设置或退出登录 */
function ProfileFooter({ user, collapsed, onOpenSettings, onLogout }: ProfileFooterProps) {
  const displayName = user?.nickname || user?.loginName || '用户'

  return (
    <div className={`border-t border-border p-3 ${collapsed ? 'lg:px-2' : ''}`}>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <button
            type="button"
            className={`flex w-full items-center rounded-md text-left transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring ${
              collapsed ? 'lg:justify-center' : 'gap-3 px-2 py-2'
            }`}
          >
            {user?.avatar ? (
              // 头像为远程 URL，尺寸固定且远小于 contentful 图片，无需 next/image 优化。
              // eslint-disable-next-line @next/next/no-img-element
              <img
                src={user.avatar}
                alt=""
                className="h-8 w-8 shrink-0 rounded-full object-cover ring-1 ring-border"
              />
            ) : (
              <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-primary text-xs font-semibold text-primary-foreground">
                {displayName.slice(0, 1)}
              </span>
            )}
            {!collapsed && (
              <>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-medium text-foreground">{displayName}</span>
                  <span className="block truncate text-xs text-muted-foreground">
                    {user?.loginName || '个人设置'}
                  </span>
                </span>
                <ChevronUp className="h-4 w-4 shrink-0 text-muted-foreground" />
              </>
            )}
          </button>
        </DropdownMenuTrigger>
        <DropdownMenuContent side="top" align="start" className="w-56">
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

export function DashboardLayout({ children }: DashboardLayoutProps) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false)
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false)
  const pathname = usePathname()
  const router = useRouter()
  const { user, logout } = useAuthStore()
  
  // 使用tab同步hook
  useTabSync()
  
  // 获取导航菜单数据
  const { data: menuTree } = useNavigationMenu()

  const handleLogout = () => {
    logout()
    router.replace('/login')
  }

  // 根据路径和菜单数据生成面包屑
  const getBreadcrumbItems = () => {
    if (!menuTree || !Array.isArray(menuTree) || menuTree.length === 0) {
      // 如果菜单数据还没加载，返回空数组
      return []
    }
    
    // 使用菜单数据生成面包屑
    const breadcrumbPath = getMenuBreadcrumb(menuTree, pathname)
    
    if (!breadcrumbPath || breadcrumbPath.length === 0) {
      return []
    }
    
    return breadcrumbPath.map((menu, index) => ({
      label: menu.menuName,
      href: index === breadcrumbPath.length - 1 ? undefined : menu.path // 最后一项不需要链接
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
      <div className={`
        fixed inset-y-0 left-0 z-50 bg-card border-r border-border transform transition-all duration-300 ease-in-out
        lg:translate-x-0 lg:static lg:inset-0
        ${mobileSidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}
        ${sidebarCollapsed ? 'lg:w-16' : 'lg:w-64'}
        w-64
      `}>
        <div className="flex flex-col h-full">
          {/* Logo区域 */}
          <div className="flex items-center justify-between h-14 px-4 border-b border-border">
            <div className={`flex items-center ${sidebarCollapsed ? 'lg:justify-center lg:w-full' : ''}`}>
              <div className="w-8 h-8 bg-primary flex items-center justify-center shrink-0">
                <span className="text-primary-foreground font-bold text-sm">R</span>
              </div>
              {!sidebarCollapsed && (
                <span className="ml-2 text-base font-semibold text-foreground lg:block hidden">Ruan Admin</span>
              )}
              <span className="ml-2 text-base font-semibold text-foreground lg:hidden">Ruan Admin</span>
            </div>
            
            {/* 移动端关闭按钮 */}
            <Button
              variant="ghost"
              size="sm"
              className="lg:hidden"
              onClick={() => setMobileSidebarOpen(false)}
            >
              <X className="h-4 w-4" />
            </Button>

            {/* 桌面端折叠按钮：移到顶部，避免和底部个人信息重叠 */}
            <Button
              variant="ghost"
              size="sm"
              className="hidden lg:inline-flex"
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
          
          {/* 导航菜单 */}
          <div className="flex-1 min-h-0">
            <Sidebar currentPath={pathname} collapsed={sidebarCollapsed} />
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

      {/* 主内容区域 - 响应式宽度，不超出视口 */}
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
              <Breadcrumb items={getBreadcrumbItems()} />
            </div>
            
            {/* 当前部门展示 + 多部门切换（右上角） */}
            <div className="flex items-center gap-2">
              <ThemeSwitcher />
              {(user?.availableDepts?.length ?? 0) > 1 ? (
                <DeptSwitcher />
              ) : (
                <div className="hidden sm:flex items-center gap-2 rounded-md border border-border bg-muted/40 px-2.5 py-1.5 text-xs text-muted-foreground">
                  <Building2 className="h-3.5 w-3.5" />
                  <span className="max-w-[180px] truncate font-medium text-foreground">
                    {user?.deptName || '未分配部门'}
                  </span>
                </div>
              )}
            </div>
          </div>
        </header>

        {/* Tab栏 - 固定高度容器防止 SSR 阶段布局偏移 */}
        <div className="min-h-10">
          <TabBar />
        </div>

        {/* 页面内容 */}
        <main className="flex-1 overflow-y-auto overflow-x-hidden bg-background p-4 w-full">
          <div className="h-full w-full">
            <ErrorBoundary>
              {children}
            </ErrorBoundary>
          </div>
        </main>
      </div>
    </div>
  )
}
