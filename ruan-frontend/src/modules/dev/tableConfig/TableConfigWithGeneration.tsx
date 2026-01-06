'use client'

import { useState, useEffect } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { 
  Plus, 
  Settings, 
  Database, 
  Code, 
  FileText,
  CheckCircle,
  AlertCircle
} from 'lucide-react'
import { toast } from 'sonner'

import { TableConfigForm } from './TableConfigForm'
import { ColumnConfigListPanel } from '@/modules/dev/columnConfig/ColumnConfigListPanel'
import { GenerationPanel } from '@/modules/dev/codeGenerator/GenerationPanel'
import { useCreateTableConfig, useGetTableConfig } from './tableConfig.hooks'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import type { TableConfigCreateDto } from './tableConfig.types'
import type { DevColumnConfig } from '@/modules/dev/columnConfig/columnConfig.types'
import type { GenerationResult, BatchGenerationResult } from '@/modules/dev/codeGenerator/types'

export function TableConfigWithGeneration() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const tableName = searchParams.get('tableName')
  const configId = searchParams.get('configId')
  const { removeTab } = useTabsStore()
  
  const [tableConfigId, setTableConfigId] = useState<number | null>(
    configId ? parseInt(configId) : null
  )
  const [activeTab, setActiveTab] = useState('config')
  const [configComplete, setConfigComplete] = useState(false)
  
  const createMutation = useCreateTableConfig()
  
  // 如果有configId，获取现有配置
  const { data: existingConfig, isLoading } = useGetTableConfig(
    tableConfigId || 0,
    { enabled: !!tableConfigId }
  )

  // 检查配置是否完整
  useEffect(() => {
    if (existingConfig?.data) {
      // 检查表配置是否已完成
      const hasTableConfig = !!existingConfig.data.id
      // 这里我们简化检查逻辑，只检查表配置是否存在
      // 实际的字段配置检查应该通过单独的API调用来实现
      setConfigComplete(hasTableConfig)
    }
  }, [existingConfig])

  // 如果没有表名参数，返回错误页面
  if (!tableName) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-gray-900 mb-2">参数错误</h2>
          <p className="text-gray-600 mb-4">缺少表名参数</p>
          <Button onClick={() => router.push('/dev/tableConfig')}>
            返回表配置管理
          </Button>
        </div>
      </div>
    )
  }

  // 处理表单提交
  const handleFormSubmit = async (data: TableConfigCreateDto) => {
    try {
      const result = await createMutation.mutateAsync(data)
      toast.success('表配置创建成功')
      
      // 保存表配置ID，用于字段配置
      if (result.data && typeof result.data === 'object' && 'id' in result.data) {
        const newConfigId = (result.data as { id: number }).id
        setTableConfigId(newConfigId)
        
        // 更新URL参数
        const newUrl = new URL(window.location.href)
        newUrl.searchParams.set('configId', newConfigId.toString())
        window.history.replaceState({}, '', newUrl.toString())
      }
    } catch {
      // 错误已在hooks中处理
    }
  }

  // 处理取消操作
  const handleCancel = () => {
    const tabId = configId 
      ? `table-config-edit-${configId}`
      : `table-config-new-${tableName}`
    removeTab(tabId)
    router.push('/dev/tableConfig')
  }

  // 处理字段配置的编辑和删除
  const handleColumnEdit = (columnConfig: DevColumnConfig) => {
    toast.info(`编辑字段配置：${columnConfig.columnName}`)
  }

  const handleColumnDelete = (columnConfig: DevColumnConfig) => {
    toast.info(`删除字段配置：${columnConfig.columnName}`)
  }

  const handleColumnAdd = () => {
    if (!tableConfigId) {
      toast.warning('请先保存表配置')
      return
    }
    toast.info('新增字段配置')
  }

  // 处理代码生成完成
  const handleGenerationComplete = (result: GenerationResult | BatchGenerationResult) => {
    if (result.success) {
      toast.success('代码生成成功！')
    } else {
      toast.error('代码生成失败：' + result.message)
    }
  }

  // 检查是否可以进行代码生成
  const canGenerate = tableConfigId && configComplete

  if (isLoading) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
          <p className="text-gray-600">加载配置中...</p>
        </div>
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面头部 */}
      <div className="shrink-0 border-b bg-white p-4">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-gray-900 flex items-center space-x-2">
              <Database className="h-6 w-6" />
              <span>表配置与代码生成</span>
            </h1>
            <div className="flex items-center space-x-2 mt-2">
              <Badge variant="outline">{tableName}</Badge>
              {tableConfigId && (
                <Badge variant="secondary">ID: {tableConfigId}</Badge>
              )}
              {configComplete ? (
                <Badge variant="default" className="bg-green-600">
                  <CheckCircle className="h-3 w-3 mr-1" />
                  配置完整
                </Badge>
              ) : (
                <Badge variant="destructive">
                  <AlertCircle className="h-3 w-3 mr-1" />
                  配置未完成
                </Badge>
              )}
            </div>
          </div>
          
          <Button variant="outline" onClick={handleCancel}>
            返回列表
          </Button>
        </div>
      </div>

      {/* 主要内容 */}
      <div className="flex-1 overflow-hidden">
        <Tabs value={activeTab} onValueChange={setActiveTab} className="h-full flex flex-col">
          <div className="shrink-0 border-b bg-white px-4">
            <TabsList className="grid w-full max-w-md grid-cols-3">
              <TabsTrigger value="config" className="flex items-center space-x-2">
                <Settings className="h-4 w-4" />
                <span>表配置</span>
              </TabsTrigger>
              <TabsTrigger value="fields" className="flex items-center space-x-2">
                <FileText className="h-4 w-4" />
                <span>字段配置</span>
              </TabsTrigger>
              <TabsTrigger 
                value="generate" 
                className="flex items-center space-x-2"
                disabled={!canGenerate}
              >
                <Code className="h-4 w-4" />
                <span>代码生成</span>
              </TabsTrigger>
            </TabsList>
          </div>

          <div className="flex-1 overflow-hidden">
            {/* 表配置标签页 */}
            <TabsContent value="config" className="h-full overflow-auto p-4">
              <Card>
                <CardHeader>
                  <CardTitle>基础表配置</CardTitle>
                  <CardDescription>
                    配置表的基本信息和生成规则
                  </CardDescription>
                </CardHeader>
                <CardContent>
                  <TableConfigForm
                    initialData={existingConfig?.data}
                    onSubmit={handleFormSubmit}
                    onCancel={handleCancel}
                    loading={createMutation.isPending}
                    defaultTableName={tableName}
                    compact={false}
                  />
                </CardContent>
              </Card>
            </TabsContent>

            {/* 字段配置标签页 */}
            <TabsContent value="fields" className="h-full overflow-hidden flex flex-col">
              <div className="shrink-0 p-4 pb-2">
                <div className="flex items-center justify-between">
                  <div>
                    <h2 className="text-lg font-semibold text-gray-900">字段配置</h2>
                    <p className="text-sm text-gray-600">配置每个字段的生成规则和属性</p>
                  </div>
                  
                  {tableConfigId && (
                    <Button
                      onClick={handleColumnAdd}
                      className="flex items-center space-x-2"
                    >
                      <Plus className="h-4 w-4" />
                      <span>新增字段配置</span>
                    </Button>
                  )}
                </div>
              </div>
              
              <div className="flex-1 overflow-hidden px-4 pb-4">
                {tableConfigId ? (
                  <ColumnConfigListPanel
                    selectedColumnConfigId={tableConfigId}
                    onEdit={handleColumnEdit}
                    onDelete={handleColumnDelete}
                    onAdd={handleColumnAdd}
                  />
                ) : (
                  <Card className="h-full">
                    <CardContent className="h-full flex items-center justify-center">
                      <div className="text-center">
                        <div className="w-16 h-16 bg-gray-200 rounded-full flex items-center justify-center mx-auto mb-4">
                          <Plus className="h-8 w-8 text-gray-400" />
                        </div>
                        <h3 className="text-lg font-medium text-gray-900 mb-2">暂无字段配置</h3>
                        <p className="text-gray-600 mb-4">请先保存表配置，然后添加字段配置</p>
                      </div>
                    </CardContent>
                  </Card>
                )}
              </div>
            </TabsContent>

            {/* 代码生成标签页 */}
            <TabsContent value="generate" className="h-full overflow-auto p-4">
              {canGenerate ? (
                <GenerationPanel
                  configId={tableConfigId!}
                  tableName={tableName}
                  moduleName={existingConfig?.data?.moduleName}
                  batchMode={false}
                  onGenerationComplete={handleGenerationComplete}
                />
              ) : (
                <Card>
                  <CardContent className="flex items-center justify-center h-64">
                    <div className="text-center">
                      <AlertCircle className="h-12 w-12 mx-auto mb-4 text-orange-500" />
                      <h3 className="text-lg font-medium text-gray-900 mb-2">配置未完成</h3>
                      <p className="text-gray-600 mb-4">
                        请先完成表配置和字段配置，然后才能进行代码生成
                      </p>
                      <div className="space-y-2 text-sm text-gray-500">
                        <div className="flex items-center justify-center space-x-2">
                          {tableConfigId ? (
                            <CheckCircle className="h-4 w-4 text-green-600" />
                          ) : (
                            <AlertCircle className="h-4 w-4 text-orange-500" />
                          )}
                          <span>表配置</span>
                        </div>
                        <div className="flex items-center justify-center space-x-2">
                          {configComplete ? (
                            <CheckCircle className="h-4 w-4 text-green-600" />
                          ) : (
                            <AlertCircle className="h-4 w-4 text-orange-500" />
                          )}
                          <span>字段配置</span>
                        </div>
                      </div>
                    </div>
                  </CardContent>
                </Card>
              )}
            </TabsContent>
          </div>
        </Tabs>
      </div>
    </div>
  )
}