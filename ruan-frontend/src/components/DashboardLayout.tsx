'use client'

import React, { useState } from 'react'
import dynamic from 'next/dynamic'
import { usePathname, useRouter } from 'next/navigation'
import { Menu, X, User, LogOut, Settings, ChevronLeft, ChevronRight } from 'lucide-react'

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
import { useTabSync } from '@/hooks/useTabSync'
import { useNavigationMenu, getMenuBreadcrumb } from '@/hooks/useNavigationMenu'
import { ErrorBoundary } from '@/components/ErrorBoundary'
import { Breadcrumb } from '@/components/Breadcrumb'
import { ThemeSwitcher } from '@/components/ThemeSwitcher'

// 动态导入 Sidebar 和 TabBar，减少首屏 JS 体积
const Sidebar = dynamic(() => import('@/components/Sidebar').then(mod => mod.Sidebar), { ssr: false })
const TabBar = dynamic(() => import('@/components/TabBar').then(mod => mod.TabBar), { ssr: false })

interface DashboardLayoutProps {
  children: React.ReactNode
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
          </div>
          
          {/* 导航菜单 */}
          <div className="flex-1 relative">
            <Sidebar currentPath={pathname} collapsed={sidebarCollapsed} />
            
            {/* 桌面端折叠按钮 - 放在右下角 */}
            <div className="absolute bottom-4 right-4 hidden lg:block">
              <Button
                variant="ghost"
                size="sm"
                onClick={() => setSidebarCollapsed(!sidebarCollapsed)}
                className="bg-card border border-border hover:bg-muted"
              >
                {sidebarCollapsed ? (
                  <ChevronRight className="h-4 w-4" />
                ) : (
                  <ChevronLeft className="h-4 w-4" />
                )}
              </Button>
            </div>
          </div>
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
            
            {/* 主题切换 */}
            <ThemeSwitcher />

            {/* 会话级部门切换（多部门账户才显示） */}
            <DeptSwitcher />

            {/* 用户菜单 */}
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button variant="ghost" size="sm" className="flex items-center space-x-2">
                  <User className="h-4 w-4" />
                  <span className="hidden sm:inline-block">{user?.nickname || '用户'}</span>
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-48">
                <DeptSwitcher variant="submenu" />
                <DropdownMenuItem>
                  <Settings className="h-4 w-4" />
                  <span>个人设置</span>
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                <DropdownMenuItem onClick={handleLogout}>
                  <LogOut className="h-4 w-4" />
                  <span>退出登录</span>
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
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