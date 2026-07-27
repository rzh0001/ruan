import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export interface TabItem {
  id: string
  title: string
  href: string
  closable: boolean
}

interface TabsState {
  tabs: TabItem[]
  activeTabId: string | null
  
  // 操作方法
  addTab: (tab: Omit<TabItem, 'id'>) => void
  removeTab: (tabId: string) => void
  setActiveTab: (tabId: string) => void
  closeOtherTabs: (keepTabId: string) => void
  closeAllTabs: () => void
  updateTabTitle: (tabId: string, title: string) => void
}

// 生成唯一ID
const generateTabId = (href: string): string => {
  // 移除时间戳，使用路径作为唯一标识
  return `tab-${href.replace(/\//g, '-').replace(/[?&=]/g, '-')}`
}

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
    '/dev/globalConfig': '配置',
    '/job/tasks': '任务管理',
    '/job/logs': '执行日志',
  }
  
  // 处理动态路径
  if (href.startsWith('/dev/tableConfig/new')) {
    return '新增表配置'
  }
  if (href.startsWith('/dev/tableConfig/edit/')) {
    return '编辑表配置'
  }
  
  return pathMap[href] || href.split('/').pop() || '未知页面'
}

export const useTabsStore = create<TabsState>()(
  persist(
    (set, get) => ({
      tabs: [
        {
          id: 'dashboard',
          title: '仪表板',
          href: '/dashboard',
          closable: false, // 首页不可关闭
        }
      ],
      activeTabId: 'dashboard',

      addTab: (tabData) => {
        const { tabs } = get()
        
        // 为动态路径生成特殊ID
        let tabId: string
        if (tabData.href.startsWith('/dev/tableConfig/new')) {
          const urlParams = new URLSearchParams(tabData.href.split('?')[1] || '')
          const tableName = urlParams.get('tableName')
          tabId = `table-config-new-${tableName || 'unknown'}`
        } else if (tabData.href.startsWith('/dev/tableConfig/edit/')) {
          const configId = tabData.href.split('/').pop()?.split('?')[0] // 移除查询参数
          tabId = `table-config-edit-${configId || 'unknown'}`
        } else if (tabData.href.startsWith('/system/sysDict/data')) {
          const urlParams = new URLSearchParams(tabData.href.split('?')[1] || '')
          const dictCode = urlParams.get('dictCode')
          tabId = `sysDict-data-${dictCode || 'unknown'}`
        } else {
          // 对于普通路径，直接使用路径作为ID（不包含时间戳）
          tabId = generateTabId(tabData.href)
        }

        // 检查是否已存在相同href的tab（更严格的检查）
        const existingTab = tabs.find(tab => tab.href === tabData.href)
        if (existingTab) {
          // 如果存在相同href的tab，直接激活
          set({ activeTabId: existingTab.id })
          return
        }

        // 创建新tab
        const newTab: TabItem = {
          id: tabId,
          title: tabData.title || getDefaultTitle(tabData.href),
          href: tabData.href,
          closable: tabData.closable !== false, // 默认可关闭
        }

        set({
          tabs: [...tabs, newTab],
          activeTabId: newTab.id,
        })
      },

      removeTab: (tabId) => {
        const { tabs, activeTabId } = get()
        const tabIndex = tabs.findIndex(tab => tab.id === tabId)
        
        if (tabIndex === -1) return

        const newTabs = tabs.filter(tab => tab.id !== tabId)
        
        // 如果关闭的是当前活跃tab，需要切换到其他tab
        let newActiveTabId = activeTabId
        if (activeTabId === tabId) {
          if (newTabs.length > 0) {
            // 优先选择右边的tab，如果没有则选择左边的
            const nextTab = newTabs[tabIndex] || newTabs[tabIndex - 1] || newTabs[0]
            newActiveTabId = nextTab.id
          } else {
            newActiveTabId = null
          }
        }

        set({
          tabs: newTabs,
          activeTabId: newActiveTabId,
        })
      },

      setActiveTab: (tabId) => {
        const { tabs } = get()
        const tab = tabs.find(t => t.id === tabId)
        if (tab) {
          set({ activeTabId: tabId })
        }
      },

      closeOtherTabs: (keepTabId) => {
        const { tabs } = get()
        const keepTab = tabs.find(tab => tab.id === keepTabId)
        const dashboardTab = tabs.find(tab => tab.href === '/dashboard')
        
        if (!keepTab) return

        // 保留指定tab和首页tab（如果不是同一个）
        const newTabs = [
          ...(dashboardTab && dashboardTab.id !== keepTabId ? [dashboardTab] : []),
          keepTab
        ]

        set({
          tabs: newTabs,
          activeTabId: keepTabId,
        })
      },

      closeAllTabs: () => {
        const { tabs } = get()
        const dashboardTab = tabs.find(tab => tab.href === '/dashboard')
        
        set({
          tabs: dashboardTab ? [dashboardTab] : [],
          activeTabId: dashboardTab?.id || null,
        })
      },

      updateTabTitle: (tabId, title) => {
        const { tabs } = get()
        const updatedTabs = tabs.map(tab =>
          tab.id === tabId ? { ...tab, title } : tab
        )
        set({ tabs: updatedTabs })
      },
    }),
    {
      name: 'tabs-storage',
      // 只持久化基本信息，不持久化复杂对象
      partialize: (state) => ({
        tabs: state.tabs,
        activeTabId: state.activeTabId,
      }),
    }
  )
)