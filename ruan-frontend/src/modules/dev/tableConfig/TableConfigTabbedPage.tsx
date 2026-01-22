'use client'

import { useState, useEffect, useMemo } from 'react'
import { useRouter, useSearchParams, useParams } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Badge } from '@/components/ui/badge'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { 
  Settings, 
  Database, 
  Code, 
  FileText,
  Menu as MenuIcon,
  CheckCircle,
  AlertCircle,
  ArrowLeft
} from 'lucide-react'
import { toast } from 'sonner'

import { TableConfigForm } from './TableConfigForm'
import { ColumnConfigSimpleList } from './ColumnConfigSimpleList'
import { ColumnConfigForm } from './ColumnConfigForm'
import { MenuConfigForm } from './MenuConfigForm'
import { CodePreviewWrapper } from '@/modules/dev/codeGenerator/CodePreviewWrapper'
import { CodeGeneratorConfigPanel } from '@/modules/dev/codeGenerator/CodeGeneratorConfigPanel'
import { generationApi } from '@/modules/dev/codeGenerator/generation.api'
import { useCreateTableConfig, useUpdateTableConfig, useGetTableConfig, useColumnConfigTableData, useCreateColumnConfig, useUpdateColumnConfig, useDeleteColumnConfig } from './tableConfig.hooks'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import type { TableConfigCreateDto, TableConfigUpdateDto, DevColumnConfig } from './tableConfig.types'
import type { CodeGenerationConfig } from '@/modules/dev/codeGenerator/CodeGeneratorConfigPanel'

export function TableConfigTabbedPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const params = useParams()
  
  // 获取参数：编辑模式从路由参数获取ID，新增模式从查询参数获取表名
  const tableName = searchParams.get('tableName')
  const configId = params.id as string || searchParams.get('configId')
  const { removeTab, updateTabTitle } = useTabsStore()
  
  const [tableConfigId, setTableConfigId] = useState<number | null>(
    configId ? parseInt(configId) : null
  )
  const [activeTab, setActiveTab] = useState('table-config')
  
  const createMutation = useCreateTableConfig()
  const updateMutation = useUpdateTableConfig()
  
  // 如果有configId，获取现有配置
  const { data: existingConfig, isLoading } = useGetTableConfig(
    tableConfigId || 0,
    { enabled: !!tableConfigId }
  )
  
  // 使用 useMemo 计算派生状态，避免在 effect 中设置状态
  const configComplete = useMemo(() => {
    return !!existingConfig?.data?.id
  }, [existingConfig?.data?.id])
  
  const isEditMode = useMemo(() => {
    return !!configId || !!existingConfig?.data?.id
  }, [configId, existingConfig?.data?.id])

  // 获取表名：优先使用URL参数，其次使用现有配置中的表名
  const effectiveTableName = tableName || existingConfig?.data?.tableName

  // 更新tab标题
  useEffect(() => {
    if (effectiveTableName) {
      const title = isEditMode 
        ? `编辑表配置 - ${effectiveTableName}`
        : `新增表配置 - ${effectiveTableName}`
      
      const tabId = configId 
        ? `table-config-edit-${configId}`
        : `table-config-new-${effectiveTableName}`
      
      updateTabTitle(tabId, title)
    }
  }, [effectiveTableName, isEditMode, configId, updateTabTitle])

  // 只有在新增模式下才需要表名参数，编辑模式可以从后端获取
  if (!tableName && !configId && !isLoading) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-gray-900 mb-2">参数错误</h2>
          <p className="text-gray-600 mb-4">缺少表名参数或配置ID</p>
          <Button onClick={() => router.push('/dev/tableConfig')}>
            返回表配置管理
          </Button>
        </div>
      </div>
    )
  }

  // 处理表单提交（新增）
  const handleFormCreate = async (data: TableConfigCreateDto) => {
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
        
        // 自动切换到字段配置标签页
        setActiveTab('column-config')
      }
    } catch {
      // 错误已在hooks中处理
    }
  }

  // 处理表单提交（更新）
  const handleFormUpdate = async (data: TableConfigCreateDto | TableConfigUpdateDto) => {
    if (!tableConfigId) return
    
    try {
      // 为更新操作添加id字段
      const updateData = { ...data, id: tableConfigId } as TableConfigUpdateDto
      await updateMutation.mutateAsync(updateData)
      toast.success('表配置更新成功')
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
  const [isColumnFormOpen, setIsColumnFormOpen] = useState(false)
  const [editingColumn, setEditingColumn] = useState<DevColumnConfig | null>(null)
  
  const createColumnMutation = useCreateColumnConfig()
  const updateColumnMutation = useUpdateColumnConfig()
  const deleteColumnMutation = useDeleteColumnConfig()

  const handleColumnEdit = (columnConfig: DevColumnConfig) => {
    setEditingColumn(columnConfig)
    setIsColumnFormOpen(true)
  }

  const handleColumnDelete = async (columnConfig: DevColumnConfig) => {
    try {
      await deleteColumnMutation.mutateAsync(columnConfig.id)
      toast.success(`字段配置 ${columnConfig.columnName} 删除成功`)
    } catch {
      // 错误已在hooks中处理
    }
  }

  const handleColumnAdd = () => {
    if (!tableConfigId) {
      toast.warning('请先保存表配置')
      return
    }
    setEditingColumn(null)
    setIsColumnFormOpen(true)
  }

  const handleColumnFormSubmit = async (data: any) => {
    try {
      if (editingColumn) {
        // 更新模式
        await updateColumnMutation.mutateAsync({
          ...data,
          id: editingColumn.id,
          version: editingColumn.version,
        })
        toast.success('字段配置更新成功')
      } else {
        // 创建模式
        await createColumnMutation.mutateAsync({
          ...data,
          configId: tableConfigId!,
        })
        toast.success('字段配置创建成功')
      }
      setIsColumnFormOpen(false)
      setEditingColumn(null)
    } catch {
      // 错误已在hooks中处理
    }
  }

  const handleColumnFormCancel = () => {
    setIsColumnFormOpen(false)
    setEditingColumn(null)
  }

  // 处理菜单配置成功
  const handleMenuConfigSuccess = () => {
    toast.success('菜单配置成功')
  }

  const handleMenuConfigCancel = () => {
    // 可以在这里添加取消逻辑
  }

  // 处理代码生成完成
  const handleGenerationComplete = async (config: CodeGenerationConfig) => {
    if (!tableConfigId) {
      toast.error('缺少表配置ID')
      return
    }

    try {
      // 调用代码生成API，不传overwrite参数，由后端控制
      const result = await generationApi.generateCode(tableConfigId, config)
      if (result.data.success) {
        toast.success('代码生成成功！')
      } else {
        toast.error('代码生成失败：' + result.data.message)
      }
    } catch (err) {
      console.error('代码生成失败:', err)
      toast.error('代码生成失败')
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
      <div className="shrink-0 border-b bg-white p-3">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-xl font-bold text-gray-900 flex items-center space-x-2">
              <Database className="h-5 w-5" />
              <span>{effectiveTableName}</span>
            </h1>
            <div className="flex items-center space-x-2 mt-2">
              <Badge variant="outline">{isEditMode ? '编辑模式' : '新增模式'}</Badge>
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
          
          <Button variant="outline" onClick={handleCancel} className="flex items-center space-x-2">
            <ArrowLeft className="h-4 w-4" />
            <span>返回列表</span>
          </Button>
        </div>
      </div>

      {/* 主要内容 */}
      <div className="flex-1 overflow-hidden">
        <Tabs value={activeTab} onValueChange={setActiveTab} className="h-full flex flex-col">
          <div className="shrink-0 border-b bg-white px-3">
            <TabsList className="grid w-full max-w-3xl grid-cols-5">
              <TabsTrigger value="table-config" className="flex items-center space-x-2">
                <Settings className="h-4 w-4" />
                <span>表配置</span>
              </TabsTrigger>
              <TabsTrigger 
                value="column-config" 
                className="flex items-center space-x-2"
                disabled={!tableConfigId}
              >
                <FileText className="h-4 w-4" />
                <span>字段配置</span>
              </TabsTrigger>
              <TabsTrigger 
                value="menu-config" 
                className="flex items-center space-x-2"
                disabled={!tableConfigId}
              >
                <MenuIcon className="h-4 w-4" />
                <span>菜单配置</span>
              </TabsTrigger>
              <TabsTrigger 
                value="code-preview" 
                className="flex items-center space-x-2"
                disabled={!canGenerate}
              >
                <Code className="h-4 w-4" />
                <span>代码预览</span>
              </TabsTrigger>
              <TabsTrigger 
                value="code-generation" 
                className="flex items-center space-x-2"
                disabled={!canGenerate}
              >
                <Database className="h-4 w-4" />
                <span>代码生成</span>
              </TabsTrigger>
            </TabsList>
          </div>

          <div className="flex-1 overflow-hidden">
            {/* 表配置标签页 */}
            <TabsContent value="table-config" className="h-full overflow-y-auto">
              <div className="p-6">
                <div className="mb-6">
                  <h2 className="text-lg font-semibold text-gray-900 mb-2">基础表配置</h2>
                  <p className="text-sm text-gray-600">
                    配置表的基本信息和生成规则
                  </p>
                </div>
                
                {/* 编辑模式下，等待数据加载完成后再渲染表单 */}
                {isEditMode && isLoading ? (
                  <div className="flex items-center justify-center py-12">
                    <div className="text-center">
                      <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
                      <p className="text-gray-600">加载配置数据中...</p>
                    </div>
                  </div>
                ) : (
                  <TableConfigForm
                    initialData={existingConfig?.data}
                    onSubmit={isEditMode ? handleFormUpdate : handleFormCreate}
                    onCancel={handleCancel}
                    loading={createMutation.isPending || updateMutation.isPending}
                    defaultTableName={effectiveTableName}
                    compact={true}
                  />
                )}
              </div>
            </TabsContent>

            {/* 字段配置标签页 */}
            <TabsContent value="column-config" className="h-full overflow-y-auto">
              <div className="p-6">
                <div className="mb-6">
                  <h2 className="text-lg font-semibold text-gray-900 mb-2">字段配置</h2>
                  <p className="text-sm text-gray-600">配置每个字段的生成规则和属性</p>
                </div>
                
                {tableConfigId ? (
                  <ColumnConfigSimpleList
                    tableConfigId={tableConfigId}
                    onEdit={handleColumnEdit}
                    onDelete={handleColumnDelete}
                    onAdd={handleColumnAdd}
                  />
                ) : (
                  <div className="flex items-center justify-center py-12">
                    <div className="text-center">
                      <div className="w-16 h-16 bg-gray-200 rounded-full flex items-center justify-center mx-auto mb-4">
                        <AlertCircle className="h-8 w-8 text-gray-400" />
                      </div>
                      <h3 className="text-lg font-medium text-gray-900 mb-2">请先保存表配置</h3>
                      <p className="text-gray-600 mb-4">保存表配置后才能添加字段配置</p>
                    </div>
                  </div>
                )}
              </div>
            </TabsContent>

            {/* 菜单配置标签页 */}
            <TabsContent value="menu-config" className="h-full overflow-y-auto">
              <div className="p-6">
                <div className="mb-6">
                  <h2 className="text-lg font-semibold text-gray-900 mb-2">菜单配置</h2>
                  <p className="text-sm text-gray-600">为当前表配置创建对应的菜单项</p>
                </div>
                
                {tableConfigId ? (
                  <MenuConfigForm
                    tableConfigId={tableConfigId}
                    tableName={effectiveTableName}
                    tableConfig={existingConfig?.data}
                    onSuccess={handleMenuConfigSuccess}
                    onCancel={handleMenuConfigCancel}
                  />
                ) : (
                  <div className="flex items-center justify-center py-12">
                    <div className="text-center">
                      <div className="w-16 h-16 bg-gray-200 rounded-full flex items-center justify-center mx-auto mb-4">
                        <AlertCircle className="h-8 w-8 text-gray-400" />
                      </div>
                      <h3 className="text-lg font-medium text-gray-900 mb-2">请先保存表配置</h3>
                      <p className="text-gray-600 mb-4">保存表配置后才能创建菜单</p>
                    </div>
                  </div>
                )}
              </div>
            </TabsContent>

            {/* 代码预览标签页 */}
            <TabsContent value="code-preview" className="h-full overflow-y-auto">
              <div className="p-6">
                {canGenerate ? (
                  <CodePreviewWrapper 
                    configId={tableConfigId!}
                    tableName={effectiveTableName}
                  />
                ) : (
                  <div className="flex items-center justify-center py-12">
                    <div className="text-center">
                      <AlertCircle className="h-12 w-12 mx-auto mb-4 text-orange-500" />
                      <h3 className="text-lg font-medium text-gray-900 mb-2">配置未完成</h3>
                      <p className="text-gray-600 mb-4">
                        请先完成表配置和字段配置，然后才能预览代码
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
                  </div>
                )}
              </div>
            </TabsContent>

            {/* 代码生成标签页 */}
            <TabsContent value="code-generation" className="h-full overflow-y-auto">
              <div className="p-6">
                {canGenerate ? (
                  <CodeGeneratorConfigPanel
                    tableConfig={existingConfig?.data}
                    tableConfigId={tableConfigId}
                    onGenerate={handleGenerationComplete}
                  />
                ) : (
                  <div className="flex items-center justify-center py-12">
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
                  </div>
                )}
              </div>
            </TabsContent>
          </div>
        </Tabs>
      </div>

      {/* 字段配置表单对话框 */}
      <Dialog open={isColumnFormOpen} onOpenChange={setIsColumnFormOpen}>
        <DialogContent className="min-w-[800px] max-w-5xl max-h-[90vh] flex flex-col">
          <DialogHeader className="shrink-0">
            <DialogTitle>
              {editingColumn ? '编辑字段配置' : '新增字段配置'}
            </DialogTitle>
          </DialogHeader>
          
          <div className="flex-1 overflow-y-auto pr-2">
            <ColumnConfigForm
              initialData={editingColumn || undefined}
              defaultConfigId={tableConfigId || undefined}
              onSubmit={handleColumnFormSubmit}
              onCancel={handleColumnFormCancel}
              loading={createColumnMutation.isPending || updateColumnMutation.isPending}
            />
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}