'use client'

import { useEffect } from 'react'
import { usePathname } from 'next/navigation'
import { useTabsStore } from '../stores/tabs'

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
    } else if (!existingTab && pathname === '/system/sysDict/data') {
      if (typeof window !== 'undefined') {
        const searchParams = new URLSearchParams(window.location.search)
        const dictCode = searchParams.get('dictCode')
        if (dictCode) {
          const expectedTabId = `sysDict-data-${dictCode}`
          existingTab = tabs.find(tab => tab.id === expectedTabId)
        }
      }
    }
    
    // 只有当找到对应的标签页，且当前没有活跃标签页或活跃标签页不匹配时，才激活
    if (existingTab && (!activeTabId || activeTabId !== existingTab.id)) {
      setActiveTab(existingTab.id)
    }
  }, [pathname, tabs, activeTabId, setActiveTab])
}