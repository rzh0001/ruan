'use client'

import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { useRouter } from 'next/navigation'

/**
 * 多标签页功能演示组件
 * 用于展示和测试标签页功能
 */
export function TabDemo() {
  const router = useRouter()
  const { tabs, activeTabId, addTab, removeTab, closeOtherTabs, closeAllTabs } = useTabsStore()

  const demoPages = [
    { title: '账户管理', href: '/system/account' },
    { title: '角色管理', href: '/system/role' },
    { title: '部门管理', href: '/system/departments' },
    { title: '系统配置', href: '/system/config' },
    { title: '表配置', href: '/dev/tableConfig' },
    { title: '字段配置', href: '/dev/columnConfig' },
  ]

  const handleOpenTab = (page: { title: string; href: string }) => {
    addTab({
      title: page.title,
      href: page.href,
      closable: true,
    })
    router.push(page.href)
  }

  const handleCloseTab = (tabId: string) => {
    removeTab(tabId)
  }

  const handleCloseOthers = () => {
    if (activeTabId) {
      closeOtherTabs(activeTabId)
    }
  }

  const handleCloseAll = () => {
    closeAllTabs()
    router.push('/dashboard')
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>多标签页功能演示</CardTitle>
          <CardDescription>
            测试和演示多标签页的各种功能
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {/* 快速打开标签页 */}
          <div>
            <h3 className="text-sm font-medium mb-2">快速打开标签页</h3>
            <div className="flex flex-wrap gap-2">
              {demoPages.map((page) => (
                <Button
                  key={page.href}
                  variant="outline"
                  size="sm"
                  onClick={() => handleOpenTab(page)}
                >
                  打开 {page.title}
                </Button>
              ))}
            </div>
          </div>

          {/* 批量操作 */}
          <div>
            <h3 className="text-sm font-medium mb-2">批量操作</h3>
            <div className="flex gap-2">
              <Button
                variant="outline"
                size="sm"
                onClick={handleCloseOthers}
                disabled={tabs.length <= 1}
              >
                关闭其他标签页
              </Button>
              <Button
                variant="outline"
                size="sm"
                onClick={handleCloseAll}
                disabled={tabs.length === 0}
              >
                关闭所有标签页
              </Button>
            </div>
          </div>

          {/* 当前标签页状态 */}
          <div>
            <h3 className="text-sm font-medium mb-2">当前标签页状态</h3>
            <div className="text-sm text-gray-600 space-y-1">
              <p>总标签页数: {tabs.length}</p>
              <p>活跃标签页: {activeTabId}</p>
            </div>
          </div>

          {/* 标签页列表 */}
          <div>
            <h3 className="text-sm font-medium mb-2">标签页列表</h3>
            <div className="space-y-2">
              {tabs.map((tab) => (
                <div
                  key={tab.id}
                  className={`flex items-center justify-between p-2 border rounded ${
                    tab.id === activeTabId ? 'bg-blue-50 border-blue-200' : 'bg-gray-50'
                  }`}
                >
                  <div className="flex items-center space-x-2">
                    <span className="text-sm font-medium">{tab.title}</span>
                    <span className="text-xs text-gray-500">{tab.href}</span>
                    {tab.id === activeTabId && (
                      <span className="text-xs bg-blue-100 text-blue-600 px-1 rounded">
                        活跃
                      </span>
                    )}
                  </div>
                  <div className="flex items-center space-x-1">
                    {tab.closable ? (
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => handleCloseTab(tab.id)}
                        className="h-6 w-6 p-0"
                      >
                        ×
                      </Button>
                    ) : (
                      <span className="text-xs text-gray-400 px-2">不可关闭</span>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </CardContent>
      </Card>

      {/* 使用说明 */}
      <Card>
        <CardHeader>
          <CardTitle>使用说明</CardTitle>
        </CardHeader>
        <CardContent className="text-sm text-gray-600 space-y-2">
          <p>• 点击侧边栏菜单项会自动创建新标签页</p>
          <p>• 相同页面不会重复创建标签页，而是激活已存在的标签页</p>
          <p>• 点击标签页标题可以切换到对应页面</p>
          <p>• 点击标签页右侧的 × 按钮可以关闭标签页</p>
          <p>• 仪表板标签页不可关闭，确保始终有一个可用页面</p>
          <p>• 标签页状态会自动保存，刷新页面后会恢复</p>
          <p>• 点击标签栏右侧的 ⋯ 按钮可以进行批量操作</p>
        </CardContent>
      </Card>
    </div>
  )
}