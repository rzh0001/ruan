'use client'

import { useRouter } from 'next/navigation'
import { X, MoreHorizontal } from 'lucide-react'
import { cn } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useTabsStore, type TabItem } from '../stores/tabs'

interface TabBarProps {
  className?: string
}

export function TabBar({ className }: TabBarProps) {
  const router = useRouter()
  const { tabs, activeTabId, setActiveTab, removeTab, closeOtherTabs, closeAllTabs } = useTabsStore()

  const handleTabClick = (tab: TabItem) => {
    setActiveTab(tab.id)
    router.push(tab.href)
  }

  const handleTabClose = (e: React.MouseEvent, tabId: string) => {
    e.stopPropagation()
    
    const remainingTabs = tabs.filter(tab => tab.id !== tabId)
    
    // 如果关闭后没有tab了，跳转到首页
    if (remainingTabs.length === 0) {
      removeTab(tabId)
      router.push('/dashboard')
      return
    }
    
    // 如果关闭的是当前活跃标签页，先激活另一个标签页
    if (activeTabId === tabId) {
      // 找到要关闭的标签页在数组中的位置
      const currentIndex = tabs.findIndex(tab => tab.id === tabId)
      
      // 选择下一个要激活的标签页（优先选择右边的，如果没有则选择左边的）
      let nextTab: TabItem | undefined
      if (currentIndex < tabs.length - 1) {
        // 有右边的标签页，选择右边的
        nextTab = tabs[currentIndex + 1]
      } else if (currentIndex > 0) {
        // 没有右边的，选择左边的
        nextTab = tabs[currentIndex - 1]
      }
      
      if (nextTab) {
        // 先激活下一个标签页
        setActiveTab(nextTab.id)
        router.push(nextTab.href)
        
        // 然后移除要关闭的标签页
        setTimeout(() => {
          removeTab(tabId)
        }, 10)
      } else {
        // 这种情况理论上不应该发生，因为我们已经检查了remainingTabs.length
        removeTab(tabId)
      }
    } else {
      // 如果关闭的不是当前活跃标签页，直接移除
      removeTab(tabId)
    }
  }

  const handleCloseOthers = (keepTabId: string) => {
    closeOtherTabs(keepTabId)
    const keepTab = tabs.find(tab => tab.id === keepTabId)
    if (keepTab) {
      router.push(keepTab.href)
    }
  }

  const handleCloseAll = () => {
    closeAllTabs()
    router.push('/dashboard')
  }

  if (tabs.length === 0) {
    return null
  }

  return (
    <div className={cn('chrome-tab-container flex items-end bg-white dark:bg-gray-800 px-2 pt-1', className)}>
      {/* Tab列表 */}
      <div className="flex-1 flex items-end overflow-x-auto scrollbar-hide">
        <div className="flex items-end min-w-max">
          {tabs.map((tab) => {
            const isActive = activeTabId === tab.id
            
            return (
              <div
                key={tab.id}
                className={cn(
                  'chrome-tab group relative flex items-center cursor-pointer transition-all duration-200 min-w-0',
                  'h-9 px-4 mx-1 select-none',
                  isActive
                    ? 'bg-white dark:bg-gray-800 text-blue-700 dark:text-blue-400 z-10 chrome-tab-active'
                    : 'bg-white dark:bg-gray-700 text-gray-600 dark:text-gray-300 hover:bg-gray-50 dark:hover:bg-gray-600 chrome-tab-inactive',
                )}
                style={{
                  minWidth: '120px',
                  maxWidth: '240px'
                }}
                onClick={() => handleTabClick(tab)}
              >
                {/* 标签内容 */}
                <div className="flex items-center min-w-0 w-full relative z-10">
                  <span className={cn(
                    'text-sm font-medium truncate flex-1',
                    isActive ? 'text-blue-700 dark:text-blue-400' : 'text-gray-600 dark:text-gray-300'
                  )}>
                    {tab.title}
                  </span>
                  
                  {tab.closable && (
                    <button
                      className={cn(
                        'close-button ml-2 p-1 rounded-full transition-all duration-200 shrink-0',
                        'opacity-0 group-hover:opacity-100',
                        isActive && 'opacity-60 hover:opacity-100',
                        'hover:bg-gray-200 dark:hover:bg-gray-600'
                      )}
                      onClick={(e) => handleTabClose(e, tab.id)}
                    >
                      <X className="h-3 w-3" />
                    </button>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      </div>

      {/* Tab操作菜单 */}
      <div className="shrink-0 ml-2 mb-2">
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button 
              variant="ghost" 
              size="sm" 
              className="h-7 w-7 p-0 rounded-full hover:bg-gray-200 dark:hover:bg-gray-600 transition-colors"
              title="标签页选项"
            >
              <MoreHorizontal className="h-3 w-3 text-gray-600 dark:text-gray-300" />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-48">
            <DropdownMenuItem
              onClick={() => activeTabId && handleCloseOthers(activeTabId)}
              disabled={tabs.length <= 1}
            >
              关闭其他标签页
            </DropdownMenuItem>
            <DropdownMenuItem
              onClick={handleCloseAll}
              disabled={tabs.length === 0}
            >
              关闭所有标签页
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <div className="px-2 py-1 text-xs text-gray-500 dark:text-gray-400">
              共 {tabs.length} 个标签页
            </div>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </div>
  )
}