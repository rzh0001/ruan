'use client'

import { useEffect } from 'react'
import { usePathname } from 'next/navigation'
import { useTabsStore } from '../stores/tabs'

// 根据href获取默认标题
const getDefaultTitle = (href: string): string => {
  const pathMap: Record<string, string> = {
    '/dashboard': '仪表板',
    '/system/account': '账户管理',
    '/system/role': '角色管理',
    '/system/departments': '部门管理',
    '/system/menu': '菜单管理',
    '/system/dict': '字典管理',
    '/system/config': '系统配置',
    '/dev/tableConfig': '表配置',
    '/dev/columnConfig': '字段配置',
    '/dev/globalConfig': '全局配置',
    '/job/tasks': '任务管理',
    '/job/logs': '执行日志',
    '/binance/accounts': '币安账户',
    '/binance/balances': '余额监控',
    '/binance/klines': 'K线数据',
  }
  
  return pathMap[href] || href.split('/').pop() || '未知页面'
}

/**
 * 用于同步当前路径和tab状态的hook
 */
export function useTabSync() {
  const pathname = usePathname()
  const { tabs, activeTabId, addTab, setActiveTab } = useTabsStore()

  useEffect(() => {
    if (!pathname || pathname === '/') return

    // 查找是否已存在对应的tab
    const existingTab = tabs.find(tab => tab.href === pathname)
    
    if (existingTab) {
      // 如果tab存在但不是当前活跃tab，则激活它
      if (activeTabId !== existingTab.id) {
        setActiveTab(existingTab.id)
      }
    } else {
      // 如果tab不存在，则创建新tab
      addTab({
        title: getDefaultTitle(pathname),
        href: pathname,
        closable: pathname !== '/dashboard',
      })
    }
  }, [pathname, tabs, activeTabId, addTab, setActiveTab])
}