'use client'

import React, { useState } from 'react'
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
import { useTabSync } from '@/hooks/useTabSync'
import { useNavigationMenu, getMenuBreadcrumb } from '@/hooks/useNavigationMenu'
import { Sidebar } from '@/components/Sidebar'
import { ErrorBoundary } from '@/components/ErrorBoundary'
import { Breadcrumb } from '@/components/Breadcrumb'
import { TabBar } from '@/components/TabBar'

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
      // 如果菜单数据还没加载，使用默认的面包屑逻辑
      return getDefaultBreadcrumbItems()
    }
    
    // 使用菜单数据生成面包屑
    const breadcrumbPath = getMenuBreadcrumb(menuTree, pathname)
    
    if (!breadcrumbPath || breadcrumbPath.length === 0) {
      return getDefaultBreadcrumbItems()
    }
    
    return breadcrumbPath.map((menu, index) => ({
      label: menu.title || menu.menuName,
      href: index === breadcrumbPath.length - 1 ? undefined : menu.path // 最后一项不需要链接
    }))
  }
  
  // 默认面包屑逻辑（作为后备方案）
  const getDefaultBreadcrumbItems = () => {
    // 系统管理模块
    if (pathname.includes('/system/account')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '账户管理' }
      ]
    }
    if (pathname.includes('/system/role')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '角色管理' }
      ]
    }
    if (pathname.includes('/system/departments')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '部门管理' }
      ]
    }
    if (pathname.includes('/system/menu')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '菜单管理' }
      ]
    }
    if (pathname.includes('/system/sysMenu')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '系统菜单' }
      ]
    }
    if (pathname.includes('/system/dict')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '字典管理' }
      ]
    }
    if (pathname.includes('/system/dictData')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '字典数据' }
      ]
    }
    if (pathname.includes('/system/config')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '系统配置' }
      ]
    }
    
    // 开发工具模块
    if (pathname.includes('/dev/tableConfig')) {
      return [
        { label: '开发工具', href: '/dev' },
        { label: '表格配置' }
      ]
    }
    if (pathname.includes('/dev/columnConfig')) {
      return [
        { label: '开发工具', href: '/dev' },
        { label: '字段配置' }
      ]
    }
    if (pathname.includes('/dev/code-preview')) {
      return [
        { label: '开发工具', href: '/dev' },
        { label: '代码预览' }
      ]
    }
    
    // 任务调度模块
    if (pathname.includes('/job/tasks')) {
      return [
        { label: '任务调度', href: '/job' },
        { label: '任务管理' }
      ]
    }
    if (pathname.includes('/job/logs')) {
      return [
        { label: '任务调度', href: '/job' },
        { label: '执行日志' }
      ]
    }
    
    // 币安模块
    if (pathname.includes('/binance/accounts')) {
      return [
        { label: '币安模块', href: '/binance' },
        { label: '账户管理' }
      ]
    }
    if (pathname.includes('/binance/balances')) {
      return [
        { label: '币安模块', href: '/binance' },
        { label: '余额监控' }
      ]
    }
    if (pathname.includes('/binance/klines')) {
      return [
        { label: '币安模块', href: '/binance' },
        { label: 'K线数据' }
      ]
    }
    
    // 默认情况
    if (pathname === '/dashboard') {
      return [{ label: '首页' }]
    }
    
    return []
  }

  return (
    <div className="h-screen flex bg-gray-50">
      {/* 移动端侧边栏遮罩 */}
      {mobileSidebarOpen && (
        <div 
          className="fixed inset-0 z-40 bg-black bg-opacity-50 lg:hidden"
          onClick={() => setMobileSidebarOpen(false)}
        />
      )}
      
      {/* 侧边栏 - 固定宽度 */}
      <div className={`
        fixed inset-y-0 left-0 z-50 bg-white shadow-lg transform transition-all duration-300 ease-in-out
        lg:translate-x-0 lg:static lg:inset-0
        ${mobileSidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}
        ${sidebarCollapsed ? 'lg:w-16' : 'lg:w-64'}
        w-64
      `}>
        <div className="flex flex-col h-full">
          {/* Logo区域 */}
          <div className="flex items-center justify-between h-16 px-4 border-b border-gray-200">
            <div className={`flex items-center transition-all duration-300 ${sidebarCollapsed ? 'lg:justify-center lg:w-full' : ''}`}>
              <div className="w-8 h-8 bg-blue-600 rounded-lg flex items-center justify-center shrink-0">
                <span className="text-white font-bold text-sm">R</span>
              </div>
              {!sidebarCollapsed && (
                <span className="ml-2 text-lg font-semibold text-gray-900 lg:block hidden">Ruan Admin</span>
              )}
              <span className="ml-2 text-lg font-semibold text-gray-900 lg:hidden">Ruan Admin</span>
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
                className="bg-white shadow-md hover:shadow-lg border border-gray-200"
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
        <header className="bg-white shadow-sm border-b border-gray-200">
          <div className="flex items-center justify-between h-16 px-4">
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
            
            {/* 用户菜单 */}
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button variant="ghost" size="sm" className="flex items-center space-x-2">
                  <User className="h-4 w-4" />
                  <span className="hidden sm:inline-block">{user?.nickname || '用户'}</span>
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-48">
                <DropdownMenuItem>
                  <Settings className="mr-2 h-4 w-4" />
                  <span>个人设置</span>
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                <DropdownMenuItem onClick={handleLogout}>
                  <LogOut className="mr-2 h-4 w-4" />
                  <span>退出登录</span>
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </div>
        </header>

        {/* Tab栏 */}
        <TabBar />

        {/* 页面内容 */}
        <main className="flex-1 overflow-hidden bg-white p-6 w-full">
          <div className="h-full w-full overflow-hidden">
            <ErrorBoundary>
              {children}
            </ErrorBoundary>
          </div>
        </main>
      </div>
    </div>
  )
}