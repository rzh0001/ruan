'use client'

import React from 'react'
import { useRouter } from 'next/navigation'
import { 
  Home, 
  Users, 
  Shield, 
  Building, 
  Menu as MenuIcon,
  Clock,
  TrendingUp,
  ChevronDown,
  ChevronRight,
  Code,
  Settings,
  Database,
  FileText,
  Cog
} from 'lucide-react'
import { useState } from 'react'
import { cn } from '@/lib/utils'
import { useTabsStore } from '../stores/tabs'

interface MenuItem {
  title: string
  href?: string
  icon: React.ComponentType<{ className?: string }>
  children?: MenuItem[]
}

const menuItems: MenuItem[] = [
  {
    title: '首页',
    href: '/dashboard',
    icon: Home,
  },
  {
    title: '系统管理',
    icon: Shield,
    children: [
      {
        title: '账户管理',
        href: '/system/account',
        icon: Users,
      },
      {
        title: '角色管理',
        href: '/system/role',
        icon: Shield,
      },
      {
        title: '部门管理',
        href: '/system/departments',
        icon: Building,
      },
      {
        title: '菜单管理',
        href: '/system/menu',
        icon: MenuIcon,
      },
      {
        title: '字典管理',
        href: '/system/dict',
        icon: MenuIcon,
      },
      {
        title: '系统配置',
        href: '/system/config',
        icon: Cog,
      },
    ],
  },
  {
    title: '开发工具',
    icon: Code,
    children: [
      {
        title: '表配置',
        href: '/dev/tableConfig',
        icon: Database,
      },
      {
        title: '字段配置',
        href: '/dev/columnConfig',
        icon: Settings,
      },
      {
        title: '代码生成器配置',
        href: '/dev/code-generator-config',
        icon: FileText,
      },
    ],
  },
  {
    title: '任务调度',
    icon: Clock,
    children: [
      {
        title: '任务管理',
        href: '/job/tasks',
        icon: Clock,
      },
      {
        title: '执行日志',
        href: '/job/logs',
        icon: MenuIcon,
      },
    ],
  },
  {
    title: '币安模块',
    icon: TrendingUp,
    children: [
      {
        title: '账户管理',
        href: '/binance/accounts',
        icon: Users,
      },
      {
        title: '余额监控',
        href: '/binance/balances',
        icon: TrendingUp,
      },
      {
        title: 'K线数据',
        href: '/binance/klines',
        icon: TrendingUp,
      },
    ],
  },
]

interface SidebarProps {
  currentPath: string
}

export function Sidebar({ currentPath }: SidebarProps) {
  const router = useRouter()
  const { addTab } = useTabsStore()
  
  // 根据当前路径自动确定应该展开的菜单项
  const getInitialExpandedItems = () => {
    const expandedItems: string[] = []
    
    if (currentPath.startsWith('/system/')) {
      expandedItems.push('系统管理')
    }
    if (currentPath.startsWith('/dev/')) {
      expandedItems.push('开发工具')
    }
    if (currentPath.startsWith('/job/')) {
      expandedItems.push('任务调度')
    }
    if (currentPath.startsWith('/binance/')) {
      expandedItems.push('币安模块')
    }
    
    return expandedItems
  }
  
  const [expandedItems, setExpandedItems] = useState<string[]>(getInitialExpandedItems)
  
  // 当路径变化时，更新展开状态
  React.useEffect(() => {
    const newExpandedItems: string[] = []
    
    if (currentPath.startsWith('/system/')) {
      newExpandedItems.push('系统管理')
    }
    if (currentPath.startsWith('/dev/')) {
      newExpandedItems.push('开发工具')
    }
    if (currentPath.startsWith('/job/')) {
      newExpandedItems.push('任务调度')
    }
    if (currentPath.startsWith('/binance/')) {
      newExpandedItems.push('币安模块')
    }
    
    setExpandedItems(prev => {
      // 合并当前展开的项目和新的展开项目，避免折叠用户手动展开的菜单
      const combined = [...new Set([...prev, ...newExpandedItems])]
      return combined
    })
  }, [currentPath])

  const toggleExpanded = (title: string) => {
    setExpandedItems(prev => 
      prev.includes(title) 
        ? prev.filter(item => item !== title)
        : [...prev, title]
    )
  }

  const handleMenuClick = (item: MenuItem) => {
    if (item.href) {
      // 添加到tab并导航
      addTab({
        title: item.title,
        href: item.href,
        closable: item.href !== '/dashboard', // 首页不可关闭
      })
      router.push(item.href)
    }
  }

  const isActive = (href: string) => {
    return currentPath === href || currentPath.startsWith(href + '/')
  }

  const isParentActive = (children: MenuItem[]) => {
    return children.some(child => child.href && isActive(child.href))
  }

  const renderMenuItem = (item: MenuItem, level = 0) => {
    const hasChildren = item.children && item.children.length > 0
    const isExpanded = expandedItems.includes(item.title)
    const isItemActive = item.href ? isActive(item.href) : false
    const isParentItemActive = hasChildren ? isParentActive(item.children!) : false

    if (hasChildren) {
      return (
        <div key={item.title} className="mb-1">
          <button
            onClick={() => toggleExpanded(item.title)}
            className={cn(
              'w-full flex items-center justify-between px-3 py-2 text-left text-sm font-medium rounded-md transition-colors',
              isParentItemActive 
                ? 'bg-blue-50 text-blue-700' 
                : 'text-gray-700 hover:bg-gray-100'
            )}
          >
            <div className="flex items-center">
              <item.icon className="mr-3 h-4 w-4 shrink-0" />
              <span>{item.title}</span>
            </div>
            {isExpanded ? (
              <ChevronDown className="h-4 w-4 shrink-0" />
            ) : (
              <ChevronRight className="h-4 w-4 shrink-0" />
            )}
          </button>
          {isExpanded && (
            <div className="mt-1 ml-6 space-y-1">
              {item.children!.map(child => renderMenuItem(child, level + 1))}
            </div>
          )}
        </div>
      )
    }

    return (
      <button
        key={item.title}
        onClick={() => handleMenuClick(item)}
        className={cn(
          'w-full flex items-center px-3 py-2 text-sm font-medium rounded-md transition-colors text-left',
          level > 0 ? 'pl-6' : '',
          isItemActive
            ? 'bg-blue-100 text-blue-700'
            : 'text-gray-700 hover:bg-gray-100'
        )}
      >
        <item.icon className="mr-3 h-4 w-4 shrink-0" />
        <span className="flex-1">{item.title}</span>
      </button>
    )
  }

  return (
    <nav className="flex-1 px-3 py-4">
      <div className="space-y-1">
        {menuItems.map(item => renderMenuItem(item))}
      </div>
    </nav>
  )
}