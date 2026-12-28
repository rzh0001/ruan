import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export interface TabItem {
  id: string
  title: string
  href: string
  closable: boolean
}

interface AppHomeTab {
  href: string
  title: string
}

interface TabsState {
  /** 当前标签集合所属应用编码；切换应用时清空重建 */
  appCode: string | null
  tabs: TabItem[]
  activeTabId: string | null
  
  // 操作方法
  resetForApp: (appCode: string, home: AppHomeTab) => void
  addTab: (tab: Omit<TabItem, 'id'>) => void
  removeTab: (tabId: string) => void
  setActiveTab: (tabId: string) => void
  closeOtherTabs: (keepTabId: string) => void
  closeAllTabs: () => void
  updateTabTitle: (tabId: string, title: string) => void
}

// 生成唯一ID
const generateTabId = (href: string): string => {
  return `tab-${href.replace(/\//g, '-').replace(/[?&=]/g, '-')}`
}

// 菜单树未提供标题时的兜底：取路径末段（忽略查询串与末尾斜杠）
export const getFallbackTabTitle = (href: string): string => {
  const path = href.split(/[?#]/)[0] || ''
  const segment = path.split('/').filter(Boolean).pop()
  if (!segment) return '未知页面'
  try {
    return decodeURIComponent(segment)
  } catch {
    return segment
  }
}

export const useTabsStore = create<TabsState>()(
  persist(
    (set, get) => ({
      appCode: null,
      tabs: [],
      activeTabId: null,

      resetForApp: (appCode, home) => {
        const homeTab: TabItem = {
          id: generateTabId(home.href),
          title: home.title || getFallbackTabTitle(home.href),
          href: home.href,
          closable: false,
        }
        set({
          appCode,
          tabs: [homeTab],
          activeTabId: homeTab.id,
        })
      },

      addTab: (tabData) => {
        const { tabs } = get()
        
        const tabId = generateTabId(tabData.href)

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
          title: tabData.title?.trim() || getFallbackTabTitle(tabData.href),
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
        // 首页标签不可关闭
        if (!tabs[tabIndex].closable) return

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
        if (!keepTab) return

        // 保留指定 tab 与不可关闭的首页 tab
        const newTabs = tabs.filter(
          (tab) => !tab.closable || tab.id === keepTabId,
        )

        set({
          tabs: newTabs,
          activeTabId: keepTabId,
        })
      },

      closeAllTabs: () => {
        const { tabs } = get()
        const homeTabs = tabs.filter((tab) => !tab.closable)

        set({
          tabs: homeTabs,
          activeTabId: homeTabs[0]?.id || null,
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
        appCode: state.appCode,
        tabs: state.tabs,
        activeTabId: state.activeTabId,
      }),
    }
  )
)
