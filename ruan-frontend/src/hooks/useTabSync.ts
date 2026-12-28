'use client'

import { useEffect } from 'react'
import { usePathname } from 'next/navigation'
import { useTabsStore } from '../stores/tabs'
import { findMenuByPath } from './useNavigationMenu'
import type { SysMenuTreeVO } from '@/modules/system/sysMenu/sysMenu.data'

interface UseTabSyncOptions {
  /** 当前应用菜单树：用于补建标签与同步首页标题 */
  menuTree?: SysMenuTreeVO[]
  /** 当前应用默认落地页（首页标签路径） */
  defaultPath?: string
}

/**
 * 同步当前路径（含查询参数）与标签状态。
 * 切换应用由 AppProvider 清空重建标签，这里只维护当前应用内的激活与标题。
 */
export function useTabSync(options: UseTabSyncOptions = {}) {
  const { menuTree, defaultPath } = options
  const pathname = usePathname() ?? ''
  const { tabs, activeTabId, setActiveTab, addTab, updateTabTitle } = useTabsStore()

  useEffect(() => {
    if (!pathname || pathname === '/') return

    const search = typeof window !== 'undefined' ? window.location.search : ''
    const fullPath = `${pathname}${search}`

    // 优先按含查询串的完整路径匹配（如 /system/sysDict/data?dictCode=...），再退回纯路径
    let existingTab = tabs.find((tab) => tab.href === fullPath)
    if (!existingTab) {
      existingTab = tabs.find((tab) => tab.href === pathname)
    }

    // 直接访问合法菜单页（刷新 / 外链）时补建标签，标题取当前应用菜单树
    if (!existingTab && menuTree) {
      const menu = findMenuByPath(menuTree, pathname)
      if (menu?.path) {
        addTab({
          title: menu.menuName,
          href: fullPath,
          closable: menu.path !== defaultPath,
        })
        return
      }
    }

    if (existingTab && (!activeTabId || activeTabId !== existingTab.id)) {
      setActiveTab(existingTab.id)
    }

    // 首页标签标题以当前应用菜单树为准（初始为应用名，菜单加载后修正）
    if (menuTree && defaultPath) {
      const homeMenu = findMenuByPath(menuTree, defaultPath)
      const homeTab = tabs.find((tab) => tab.href === defaultPath)
      if (homeMenu && homeTab && homeTab.title !== homeMenu.menuName) {
        updateTabTitle(homeTab.id, homeMenu.menuName)
      }
    }
  }, [pathname, tabs, activeTabId, setActiveTab, addTab, updateTabTitle, menuTree, defaultPath])
}
