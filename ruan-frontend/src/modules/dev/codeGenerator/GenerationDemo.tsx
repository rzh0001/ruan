'use client'

import { useState } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { 
  Code, 
  Database, 
  Settings,
  Play,
  Users,
  FileText
} from 'lucide-react'

import { GenerationPanel } from './GenerationPanel'
import type { GenerationResult, BatchGenerationResult } from './types'

/**
 * 代码生成演示页面
 * 展示 GenerationPanel 组件的各种使用场景
 */
export function GenerationDemo() {
  const [activeDemo, setActiveDemo] = useState('single')

  // 模拟的表配置数据
  const mockTableConfigs = [
    { id: 1, tableName: 'sys_user', moduleName: 'system', displayName: '系统用户表' },
    { id: 2, tableName: 'sys_role', moduleName: 'system', displayName: '系统角色表' },
    { id: 3, tableName: 'sys_menu', moduleName: 'system', displayName: '系统菜单表' },
    { id: 4, tableName: 'sys_dept', moduleName: 'system', displayName: '系统部门表' },
  ]

  const handleGenerationComplete = (result: GenerationResult | BatchGenerationResult) => {
    console.log('生成完成:', result)
  }

  return (
    <div className="container mx-auto py-6 space-y-6">
      {/* 页面标题 */}
      <div className="text-center space-y-2">
        <h1 className="text-3xl font-bold">代码生成演示</h1>
        <p className="text-gray-600">
          展示 GenerationPanel 组件的功能和使用方法
        </p>
      </div>

      {/* 功能特性介绍 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center space-x-2">
            <Settings className="h-5 w-5" />
            <span>功能特性</span>
          </CardTitle>
          <CardDescription>
            GenerationPanel 组件提供了完整的代码生成功能
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="text-center p-4 border rounded-lg">
              <Code className="h-8 w-8 mx-auto mb-2 text-blue-600" />
              <h3 className="font-medium mb-1">多种代码类型</h3>
              <p className="text-sm text-gray-600">支持生成实体类、控制器、服务层、前端组件等</p>
            </div>
            
            <div className="text-center p-4 border rounded-lg">
              <FileText className="h-8 w-8 mx-auto mb-2 text-green-600" />
              <h3 className="font-medium mb-1">代码预览</h3>
              <p className="text-sm text-gray-600">生成前可预览代码内容，确保符合预期</p>
            </div>
            
            <div className="text-center p-4 border rounded-lg">
              <Users className="h-8 w-8 mx-auto mb-2 text-purple-600" />
              <h3 className="font-medium mb-1">批量生成</h3>
              <p className="text-sm text-gray-600">支持批量选择多个表进行代码生成</p>
            </div>
            
            <div className="text-center p-4 border rounded-lg">
              <Play className="h-8 w-8 mx-auto mb-2 text-orange-600" />
              <h3 className="font-medium mb-1">实时进度</h3>
              <p className="text-sm text-gray-600">显示生成进度和详细结果信息</p>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* 演示选项卡 */}
      <Tabs value={activeDemo} onValueChange={setActiveDemo}>
        <TabsList className="grid w-full grid-cols-2">
          <TabsTrigger value="single" className="flex items-center space-x-2">
            <Database className="h-4 w-4" />
            <span>单表生成</span>
          </TabsTrigger>
          <TabsTrigger value="batch" className="flex items-center space-x-2">
            <Users className="h-4 w-4" />
            <span>批量生成</span>
          </TabsTrigger>
        </TabsList>

        {/* 单表生成演示 */}
        <TabsContent value="single" className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>单表代码生成演示</CardTitle>
              <CardDescription>
                为单个数据表生成完整的前后端代码
              </CardDescription>
            </CardHeader>
            <CardContent>
              <div className="mb-4">
                <h4 className="font-medium mb-2">当前选择的表:</h4>
                <div className="flex items-center space-x-2">
                  <Badge variant="outline">
                    {mockTableConfigs[0].tableName}
                  </Badge>
                  <span className="text-sm text-gray-600">
                    {mockTableConfigs[0].displayName}
                  </span>
                  <Badge variant="secondary">
                    {mockTableConfigs[0].moduleName}
                  </Badge>
                </div>
              </div>
              
              <Separator className="my-4" />
              
              <GenerationPanel
                configId={mockTableConfigs[0].id}
                tableName={mockTableConfigs[0].tableName}
                moduleName={mockTableConfigs[0].moduleName}
                batchMode={false}
                onGenerationComplete={handleGenerationComplete}
              />
            </CardContent>
          </Card>
        </TabsContent>

        {/* 批量生成演示 */}
        <TabsContent value="batch" className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>批量代码生成演示</CardTitle>
              <CardDescription>
                同时为多个数据表生成代码，提高开发效率
              </CardDescription>
            </CardHeader>
            <CardContent>
              <div className="mb-4">
                <h4 className="font-medium mb-2">选择的表列表:</h4>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
                  {mockTableConfigs.map((config) => (
                    <div key={config.id} className="flex items-center space-x-2 p-2 border rounded">
                      <Database className="h-4 w-4 text-gray-500" />
                      <Badge variant="outline">
                        {config.tableName}
                      </Badge>
                      <span className="text-sm text-gray-600 flex-1">
                        {config.displayName}
                      </span>
                      <Badge variant="secondary" className="text-xs">
                        {config.moduleName}
                      </Badge>
                    </div>
                  ))}
                </div>
              </div>
              
              <Separator className="my-4" />
              
              <GenerationPanel
                configIds={mockTableConfigs.map(c => c.id)}
                batchMode={true}
                onGenerationComplete={handleGenerationComplete}
              />
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>

      {/* 使用说明 */}
      <Card>
        <CardHeader>
          <CardTitle>使用说明</CardTitle>
          <CardDescription>
            如何在实际项目中使用 GenerationPanel 组件
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div>
            <h4 className="font-medium mb-2">1. 基本使用</h4>
            <pre className="text-sm bg-gray-50 p-4 rounded-lg overflow-x-auto">
              <code>{`import { GenerationPanel } from '@/modules/dev/codeGenerator'

// 单表生成
<GenerationPanel
  configId={tableConfigId}
  tableName="sys_user"
  moduleName="system"
  onGenerationComplete={(result) => {
    console.log('生成完成:', result)
  }}
/>`}</code>
            </pre>
          </div>

          <div>
            <h4 className="font-medium mb-2">2. 批量生成</h4>
            <pre className="text-sm bg-gray-50 p-4 rounded-lg overflow-x-auto">
              <code>{`// 批量生成
<GenerationPanel
  configIds={[1, 2, 3, 4]}
  batchMode={true}
  onGenerationComplete={(result) => {
    console.log('批量生成完成:', result)
  }}
/>`}</code>
            </pre>
          </div>

          <div>
            <h4 className="font-medium mb-2">3. 组件属性</h4>
            <div className="text-sm space-y-2">
              <div><code className="bg-gray-100 px-2 py-1 rounded">configId</code> - 单个表配置ID</div>
              <div><code className="bg-gray-100 px-2 py-1 rounded">configIds</code> - 批量表配置ID数组</div>
              <div><code className="bg-gray-100 px-2 py-1 rounded">tableName</code> - 表名（用于显示）</div>
              <div><code className="bg-gray-100 px-2 py-1 rounded">moduleName</code> - 模块名（用于显示）</div>
              <div><code className="bg-gray-100 px-2 py-1 rounded">batchMode</code> - 是否批量模式</div>
              <div><code className="bg-gray-100 px-2 py-1 rounded">onGenerationComplete</code> - 生成完成回调</div>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}