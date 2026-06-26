'use client'

import { useState, createElement } from 'react'
import { getIcon, getAvailableIconNames, isValidIconName } from '@/utils/icon-mapper'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'

export default function IconMapperTestPage() {
  const [testIconName, setTestIconName] = useState('Home')
  const [searchTerm, setSearchTerm] = useState('')

  // 获取所有可用图标
  const allIcons = getAvailableIconNames()
  
  // 过滤图标
  const filteredIcons = allIcons.filter(name => 
    name.toLowerCase().includes(searchTerm.toLowerCase())
  ).slice(0, 50) // 限制显示数量以提高性能

  // 测试图标
  const TestIcon = getIcon(testIconName)
  const isValid = isValidIconName(testIconName)

  // 常用图标测试
  const commonIcons = [
    'Home', 'Users', 'Settings', 'Database', 'FileText', 'Folder',
    'Plus', 'Edit', 'Trash2', 'Search', 'Eye', 'Lock', 'Star', 'Bell',
    'Smile', 'Laugh', 'Calendar', 'Mail'
  ]

  return (
    <div className="container mx-auto p-6 space-y-6">
      <div className="text-center">
        <h1 className="text-3xl font-bold mb-2">图标映射器测试</h1>
        <p className="text-muted-foreground">
          测试侧边栏图标映射功能，现在支持所有 {allIcons.length} 个 Lucide 图标
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* 图标测试 */}
        <Card>
          <CardHeader>
            <CardTitle>图标测试</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <label className="text-sm font-medium">输入图标名称:</label>
              <Input
                value={testIconName}
                onChange={(e) => setTestIconName(e.target.value)}
                placeholder="例如: Home, Users, Settings"
                className="mt-1"
              />
            </div>
            
            <div className="flex items-center gap-4">
              <div className="flex items-center gap-2">
                {createElement(TestIcon, { size: 32 })}
                <div>
                  <div className="font-medium">{testIconName}</div>
                  <Badge variant={isValid ? 'default' : 'destructive'}>
                    {isValid ? '有效' : '无效'}
                  </Badge>
                </div>
              </div>
            </div>

            <div className="text-sm text-muted-foreground">
              {isValid 
                ? `图标 "${testIconName}" 可以正常显示` 
                : `图标 "${testIconName}" 不存在，显示默认图标`
              }
            </div>
          </CardContent>
        </Card>

        {/* 常用图标展示 */}
        <Card>
          <CardHeader>
            <CardTitle>常用图标</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="grid grid-cols-4 gap-4">
              {commonIcons.map(iconName => {
                const IconComponent = getIcon(iconName)
                return (
                  <Button
                    key={iconName}
                    variant="ghost"
                    className="h-16 flex flex-col gap-1 p-2"
                    onClick={() => setTestIconName(iconName)}
                  >
                    {createElement(IconComponent, { size: 20 })}
                    <span className="text-xs">{iconName}</span>
                  </Button>
                )
              })}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* 图标搜索 */}
      <Card>
        <CardHeader>
          <CardTitle>图标搜索</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <Input
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="搜索图标名称..."
          />
          
          <div className="text-sm text-muted-foreground">
            找到 {allIcons.filter(name => 
              name.toLowerCase().includes(searchTerm.toLowerCase())
            ).length} 个匹配的图标 (显示前50个)
          </div>

          <div className="grid grid-cols-8 gap-2 max-h-96 overflow-y-auto">
            {filteredIcons.map(iconName => {
              const IconComponent = getIcon(iconName)
              return (
                <Button
                  key={iconName}
                  variant="ghost"
                  size="sm"
                  className="h-12 flex flex-col gap-1 p-1"
                  onClick={() => setTestIconName(iconName)}
                  title={iconName}
                >
                  {createElement(IconComponent, { size: 16 })}
                  <span className="text-[9px] truncate w-full text-center">
                    {iconName}
                  </span>
                </Button>
              )
            })}
          </div>
        </CardContent>
      </Card>

      {/* 使用说明 */}
      <Card>
        <CardHeader>
          <CardTitle>使用说明</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-4">
            <div>
              <h4 className="font-medium mb-2">侧边栏图标显示原理</h4>
              <ul className="list-disc list-inside space-y-1 text-sm text-muted-foreground">
                <li>侧边栏使用 <code>getIcon()</code> 函数根据菜单的 icon 字段获取图标组件</li>
                <li>现在支持所有 {allIcons.length} 个 Lucide React 图标</li>
                <li>如果图标名称不存在，会显示默认的 FileText 图标</li>
                <li>图标名称区分大小写，需要使用正确的 PascalCase 格式</li>
              </ul>
            </div>
            
            <div>
              <h4 className="font-medium mb-2">如何在菜单中使用新图标</h4>
              <ol className="list-decimal list-inside space-y-1 text-sm text-muted-foreground">
                <li>在系统菜单管理中编辑菜单项</li>
                <li>在图标字段中输入或选择图标名称（如: Calendar, Database, Users）</li>
                <li>保存后刷新页面，侧边栏会显示新的图标</li>
                <li>可以使用上面的图标选择器来预览和测试图标</li>
              </ol>
            </div>

            <div>
              <h4 className="font-medium mb-2">常见问题</h4>
              <ul className="list-disc list-inside space-y-1 text-sm text-muted-foreground">
                <li><strong>图标不显示</strong>: 检查图标名称是否正确，使用 PascalCase 格式</li>
                <li><strong>显示默认图标</strong>: 图标名称不存在，请使用有效的 Lucide 图标名称</li>
                <li><strong>需要刷新页面</strong>: 菜单数据可能有缓存，修改后需要刷新</li>
              </ul>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}