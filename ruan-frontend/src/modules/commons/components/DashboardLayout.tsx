'use client'

import React, { useState } from 'react'
import { usePathname } from 'next/navigation'
import { Menu, X, User, LogOut, Settings } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { 
  DropdownMenu, 
  DropdownMenuContent, 
  DropdownMenuItem, 
  DropdownMenuSeparator, 
  DropdownMenuTrigger 
} from '@/components/ui/dropdown-menu'

import { useAuthStore } from '../stores/auth'
import { useTabSync } from '../hooks/useTabSync'
import { Sidebar } from './Sidebar'
import { ErrorBoundary } from './ErrorBoundary'
import { Breadcrumb } from './Breadcrumb'
import { TabBar } from './TabBar'

interface DashboardLayoutProps {
  children: React.ReactNode
}

export function DashboardLayout({ children }: DashboardLayoutProps) {
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const pathname = usePathname()
  const { user, logout } = useAuthStore()
  
  // 使用tab同步hook
  useTabSync()

  const handleLogout = () => {
    logout()
    window.location.href = '/login'
  }

  // 根据路径生成面包屑
  const getBreadcrumbItems = () => {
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
    if (pathname.includes('/system/dict')) {
      return [
        { label: '系统管理', href: '/system' },
        { label: '字典管理' }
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
        { label: '表配置' }
      ]
    }
    if (pathname.includes('/dev/columnConfig')) {
      return [
        { label: '开发工具', href: '/dev' },
        { label: '字段配置' }
      ]
    }
    if (pathname.includes('/dev/code-generator-config')) {
      return [
        { label: '开发工具', href: '/dev' },
        { label: '全局配置' }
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
    
    // 首页
    if (pathname === '/dashboard') {
      return [
        { label: '仪表板' }
      ]
    }
    
    return []
  }

  return (
    <div className="flex h-screen bg-white">
      {/* 移动端侧边栏遮罩 */}
      {sidebarOpen && (
        <div 
          className="fixed inset-0 z-40 bg-black bg-opacity-50 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* 侧边栏 */}
      <div className={`
        fixed inset-y-0 left-0 z-50 w-64 bg-white shadow-lg transform transition-transform duration-300 ease-in-out
        lg:relative lg:translate-x-0 lg:flex lg:flex-col
        ${sidebarOpen ? 'translate-x-0' : '-translate-x-full'}
      `}>
        <div className="flex items-center justify-between h-16 px-4 border-b flex-shrink-0">
          <h1 className="text-xl font-bold text-gray-900">Ruan 系统</h1>
          <Button
            variant="ghost"
            size="sm"
            className="lg:hidden"
            onClick={() => setSidebarOpen(false)}
          >
            <X className="h-5 w-5" />
          </Button>
        </div>
        <div className="flex-1 overflow-y-auto">
          <Sidebar currentPath={pathname} />
        </div>
      </div>

      {/* 主内容区域 */}
      <div className="flex-1 flex flex-col overflow-hidden">
        {/* 顶部导航栏 */}
        <header className="bg-white shadow-sm border-b flex-shrink-0">
          <div className="flex items-center justify-between h-16 px-4">
            <div className="flex items-center space-x-4">
              <Button
                variant="ghost"
                size="sm"
                className="lg:hidden"
                onClick={() => setSidebarOpen(true)}
              >
                <Menu className="h-5 w-5" />
              </Button>
              
              {/* 面包屑导航 */}
              <div className="hidden lg:block">
                <Breadcrumb items={getBreadcrumbItems()} />
              </div>
            </div>

            <div className="flex items-center space-x-4">
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button variant="ghost" className="flex items-center space-x-2">
                    <User className="h-4 w-4" />
                    <span>{user?.nickname || user?.loginName || '用户'}</span>
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="w-56">
                  <DropdownMenuItem>
                    <User className="mr-2 h-4 w-4" />
                    个人资料
                  </DropdownMenuItem>
                  <DropdownMenuItem>
                    <Settings className="mr-2 h-4 w-4" />
                    设置
                  </DropdownMenuItem>
                  <DropdownMenuSeparator />
                  <DropdownMenuItem onClick={handleLogout}>
                    <LogOut className="mr-2 h-4 w-4" />
                    退出登录
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </div>
          </div>
        </header>

        {/* Tab栏 */}
        <TabBar />

        {/* 页面内容 */}
        <main className="flex-1 overflow-y-auto p-6 bg-white">
          <ErrorBoundary>
            {children}
          </ErrorBoundary>
        </main>
      </div>
    </div>
  )
}