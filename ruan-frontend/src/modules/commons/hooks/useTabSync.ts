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
    '/dev/globalConfig': '代码生成器配置',
    '/job/tasks': '任务管理',
    '/job/logs': '执行日志',
    '/binance/accounts': '币安账户',
    '/binance/balances': '余额监控',
    '/binance/klines': 'K线数据',
  }
  
  // 处理动态路径
  if (href.startsWith('/dev/tableConfig/new')) {
    const urlParams = new URLSearchParams(href.split('?')[1] || '')
    const tableName = urlParams.get('tableName')
    return tableName ? `新增表配置 - ${tableName}` : '新增表配置'
  }
  if (href.startsWith('/dev/tableConfig/edit/')) {
    return '编辑表配置'
  }
  
  return pathMap[href] || href.split('/').pop() || '未知页面'
}

/**
 * 用于同步当前路径和tab状态的hook
 */
export function useTabSync() {
  const pathname = usePathname()
  const { tabs, activeTabId, setActiveTab } = useTabsStore()

  useEffect(() => {
    if (!pathname || pathname === '/') return

    // 查找是否已存在对应的tab
    let existingTab = tabs.find(tab => tab.href === pathname)
    
    // 对于动态路径，尝试通过ID匹配
    if (!existingTab && pathname.startsWith('/dev/tableConfig/new')) {
      const urlParams = new URLSearchParams(pathname.split('?')[1] || '')
      const tableName = urlParams.get('tableName')
      if (tableName) {
        const expectedTabId = `table-config-new-${tableName}`
        existingTab = tabs.find(tab => tab.id === expectedTabId)
      }
    } else if (!existingTab && pathname.startsWith('/dev/tableConfig/edit/')) {
      const configId = pathname.split('/').pop()
      if (configId) {
        const expectedTabId = `table-config-edit-${configId}`
        existingTab = tabs.find(tab => tab.id === expectedTabId)
      }
    }
    
    // 只有当找到对应的标签页，且当前没有活跃标签页或活跃标签页不匹配时，才激活
    if (existingTab && (!activeTabId || activeTabId !== existingTab.id)) {
      setActiveTab(existingTab.id)
    }
  }, [pathname]) // 只依赖pathname
}