'use client'

import { useState } from 'react'
import { IconPicker } from '@/components/IconPicker'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import * as LucideIcons from 'lucide-react'

export default function IconPickerTestPage() {
  const [selectedIcon, setSelectedIcon] = useState<string>('Home')

  // 获取图标组件
  const getIconComponent = (iconName: string, size: number = 24) => {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const IconComponent = (LucideIcons as any)[iconName] as React.ComponentType<{ className?: string; size?: number }> | undefined
    return IconComponent ? <IconComponent size={size} /> : null
  }

  return (
    <div className="container mx-auto p-6 space-y-6">
      <div className="text-center">
        <h1 className="text-3xl font-bold mb-2">图标选择器测试</h1>
        <p className="text-muted-foreground">
          升级后的图标选择器现在包含 1000+ 个 Lucide React 图标
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* 图标选择器 */}
        <Card>
          <CardHeader>
            <CardTitle>选择图标</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <IconPicker
              value={selectedIcon}
              onChange={setSelectedIcon}
              placeholder="请选择图标"
            />
            
            <div className="text-sm text-muted-foreground">
              当前选择的图标: <Badge variant="outline">{selectedIcon || '无'}</Badge>
            </div>
          </CardContent>
        </Card>

        {/* 图标预览 */}
        <Card>
          <CardHeader>
            <CardTitle>图标预览</CardTitle>
          </CardHeader>
          <CardContent>
            {selectedIcon ? (
              <div className="space-y-6">
                {/* 不同尺寸预览 */}
                <div className="space-y-4">
                  <h4 className="font-medium">不同尺寸</h4>
                  <div className="flex items-center gap-6">
                    <div className="flex flex-col items-center gap-2">
                      {getIconComponent(selectedIcon, 16)}
                      <span className="text-xs text-muted-foreground">16px</span>
                    </div>
                    <div className="flex flex-col items-center gap-2">
                      {getIconComponent(selectedIcon, 24)}
                      <span className="text-xs text-muted-foreground">24px</span>
                    </div>
                    <div className="flex flex-col items-center gap-2">
                      {getIconComponent(selectedIcon, 32)}
                      <span className="text-xs text-muted-foreground">32px</span>
                    </div>
                    <div className="flex flex-col items-center gap-2">
                      {getIconComponent(selectedIcon, 48)}
                      <span className="text-xs text-muted-foreground">48px</span>
                    </div>
                  </div>
                </div>

                {/* 不同颜色 */}
                <div className="space-y-4">
                  <h4 className="font-medium">不同颜色</h4>
                  <div className="flex items-center gap-6">
                    <div className="flex flex-col items-center gap-2">
                      <div className="text-gray-500">
                        {getIconComponent(selectedIcon, 24)}
                      </div>
                      <span className="text-xs text-muted-foreground">默认</span>
                    </div>
                    <div className="flex flex-col items-center gap-2">
                      <div className="text-blue-500">
                        {getIconComponent(selectedIcon, 24)}
                      </div>
                      <span className="text-xs text-muted-foreground">蓝色</span>
                    </div>
                    <div className="flex flex-col items-center gap-2">
                      <div className="text-green-500">
                        {getIconComponent(selectedIcon, 24)}
                      </div>
                      <span className="text-xs text-muted-foreground">绿色</span>
                    </div>
                    <div className="flex flex-col items-center gap-2">
                      <div className="text-red-500">
                        {getIconComponent(selectedIcon, 24)}
                      </div>
                      <span className="text-xs text-muted-foreground">红色</span>
                    </div>
                  </div>
                </div>

                {/* 代码示例 */}
                <div className="space-y-4">
                  <h4 className="font-medium">使用代码</h4>
                  <div className="bg-muted p-3 rounded-md">
                    <code className="text-sm">
{`import { ${selectedIcon} } from 'lucide-react'

<${selectedIcon} size={24} className="text-blue-500" />`}
                    </code>
                  </div>
                </div>
              </div>
            ) : (
              <div className="text-center py-8 text-muted-foreground">
                请选择一个图标查看预览
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      {/* 功能说明 */}
      <Card>
        <CardHeader>
          <CardTitle>升级功能</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div>
              <h4 className="font-medium mb-3">新增功能</h4>
              <ul className="space-y-2 text-sm text-muted-foreground">
                <li className="flex items-center gap-2">
                  <Badge variant="secondary" className="text-xs">新</Badge>
                  图标数量从 50+ 增加到 1000+
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="secondary" className="text-xs">新</Badge>
                  按分类浏览图标（常用、导航、操作等）
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="secondary" className="text-xs">新</Badge>
                  更大的选择面板，8列网格布局
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="secondary" className="text-xs">新</Badge>
                  显示当前选择的图标名称
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="secondary" className="text-xs">新</Badge>
                  分类图标数量统计
                </li>
              </ul>
            </div>
            
            <div>
              <h4 className="font-medium mb-3">保留功能</h4>
              <ul className="space-y-2 text-sm text-muted-foreground">
                <li className="flex items-center gap-2">
                  <Badge variant="outline" className="text-xs">保留</Badge>
                  搜索图标功能
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="outline" className="text-xs">保留</Badge>
                  清除选择功能
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="outline" className="text-xs">保留</Badge>
                  图标预览和名称显示
                </li>
                <li className="flex items-center gap-2">
                  <Badge variant="outline" className="text-xs">保留</Badge>
                  完全兼容现有的 IconField 组件
                </li>
              </ul>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}