'use client'

import { useState, useEffect, useMemo } from 'react'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { toast } from 'sonner'
import { 
  Database, 
  Settings, 
  Search,
  ChevronRight,
  Save,
  Trash2
} from 'lucide-react'

import { useColumnConfigTableData, useUpdateColumnConfig, useDeleteColumnConfig } from './tableConfig.hooks'
import { ColumnConfigForm } from './ColumnConfigForm'
import type { ColumnConfigFormData } from './ColumnConfigForm'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { Input } from '@/components/ui/input'
import type { DevColumnConfig, ColumnConfigUpdateDto } from './tableConfig.types'

interface ColumnConfigSplitViewProps {
  tableConfigId: number
  /** 表名，用于快速添加字典 */
  tableName?: string
}

export function ColumnConfigSplitView({ 
  tableConfigId,
  tableName
}: ColumnConfigSplitViewProps) {
  const queryParams = { configId: tableConfigId }
  
  const { data: queryResult, isLoading: loading } = useColumnConfigTableData(queryParams)
  const data = queryResult?.data || []

  const [searchTerm, setSearchTerm] = useState('')
  const [formRef, setFormRef] = useState<{ getValues: () => ColumnConfigFormData } | null>(null)
  const [selectedColumn, setSelectedColumn] = useState<DevColumnConfig | null>(null)
  const [hasUserSelected, setHasUserSelected] = useState(false)

  const updateMutation = useUpdateColumnConfig()
  const deleteMutation = useDeleteColumnConfig()
  const deleteDialog = useDeleteConfirmDialog<DevColumnConfig>()

  // 过滤字段列表
  const filteredData = data.filter(column => {
    if (!searchTerm) return true

    const searchLower = searchTerm.toLowerCase()
    const displayName = column.fieldLabel || column.columnComment || column.columnName

    return column.columnName.toLowerCase().includes(searchLower) ||
           displayName.toLowerCase().includes(searchLower)
  })

  // 自动选择第一个字段，避免在 effect 中同步调用 setState
  const effectiveSelectedColumn = useMemo(() => {
    if (hasUserSelected) return selectedColumn
    return filteredData[0] || null
  }, [hasUserSelected, selectedColumn, filteredData])

  // 处理字段选择
  const handleColumnSelect = (column: DevColumnConfig) => {
    setHasUserSelected(true)
    setSelectedColumn(column)
  }

  // 手动保存 - 简化版本
  const handleManualSave = async () => {
    if (!effectiveSelectedColumn) {
      toast.warning('请先选择一个字段')
      return
    }

    if (!formRef) {
      toast.warning('表单未准备就绪')
      return
    }

    try {
      const formData = formRef.getValues()
      const submitData = {
        ...formData,
        id: effectiveSelectedColumn.id,
        version: effectiveSelectedColumn.version,
      } as ColumnConfigUpdateDto

      await updateMutation.mutateAsync(submitData)
      toast.success('字段配置更新成功')
      
      // 更新选中的字段数据
      const updatedColumn = { ...effectiveSelectedColumn, ...formData }
      setSelectedColumn(updatedColumn)
    } catch {
      // 错误已在 mutation 中处理
    }
  }

  // 处理表单引用 - 简化版本
  const handleFormRef = (ref: { getValues: () => ColumnConfigFormData } | null) => {
    setFormRef(ref)
  }

  // 处理表单提交 - 空函数
  const handleFormSubmit = () => {
    // 不做任何操作
  }

  // 处理删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        toast.success('字段配置删除成功')
        
        // 如果删除的是当前选中的字段，清空选择
        if (effectiveSelectedColumn?.id === deleteDialog.target.id) {
          setSelectedColumn(null)
        }
        
        deleteDialog.closeDialog()
      } catch {
        // 错误已在 mutation 中处理
      }
    }
  }

  // 组件卸载时清理
  useEffect(() => {
    return () => {
      // 清理工作
    }
  }, [])

  // 获取字段配置状态
  const getColumnStatus = (column: DevColumnConfig) => {
    const hasFormConfig = column.formType && column.formType !== ''
    const hasQueryConfig = column.isQueryField === 1
    const hasListConfig = column.isListShow === 1
    
    if (hasFormConfig && hasQueryConfig && hasListConfig) {
      return { status: 'complete', label: '已完整配置', color: 'bg-green-100 text-green-800' }
    } else if (hasFormConfig || hasQueryConfig || hasListConfig) {
      return { status: 'partial', label: '部分配置', color: 'bg-yellow-100 text-yellow-800' }
    } else {
      return { status: 'none', label: '未配置', color: 'bg-muted text-muted-foreground' }
    }
  }

  // 获取字段类型图标
  const getColumnTypeIcon = (column: DevColumnConfig) => {
    if (column.isPrimaryKey === 1) {
      return <div className="w-2 h-2 bg-primary/50 rounded-full" title="主键" />
    }
    return <div className="w-2 h-2 bg-gray-300 rounded-full" />
  }

  return (
    <div className="h-full flex bg-card rounded-lg overflow-hidden gap-4 ">
      {/* 左侧字段列表 */}
      <div className="w-64 border rounded-lg flex flex-col bg-muted/50">
        {/* 搜索和过滤 */}
        <div className="p-3 border-b space-y-2">
        
          
          <div className="relative">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-muted-foreground/60" />
            <Input
              placeholder="搜索字段名..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="pl-9 h-8"
            />
          </div>
        </div>

        {/* 字段列表 */}
        <div className="flex-1 overflow-y-auto">
          <div className="p-2">
            {loading ? (
              <div className="flex items-center justify-center py-6">
                <div className="animate-spin rounded-full h-5 w-5 border-b-2 border-blue-600"></div>
              </div>
            ) : filteredData.length === 0 ? (
              <div className="text-center py-6 text-muted-foreground">
                <Database className="h-6 w-6 mx-auto mb-2 text-muted-foreground/30" />
                <p className="text-sm">
                  {searchTerm ? '没有匹配的字段' : '暂无字段数据'}
                </p>
              </div>
            ) : (
              <div className="space-y-0.5">
                {filteredData.map((column) => {
                  const status = getColumnStatus(column)
                  const isSelected = effectiveSelectedColumn?.id === column.id
                  
                  // 精简字段名称显示
                  const displayName = column.fieldLabel || column.columnComment || column.columnName
                  
                  return (
                    <div
                      key={column.id}
                      onClick={() => handleColumnSelect(column)}
                      className={`
                        px-2 py-1 rounded cursor-pointer transition-all duration-200 flex items-center justify-between
                        ${isSelected 
                          ? 'bg-primary/10 text-primary border border-primary/20' 
                          : 'hover:bg-card text-muted-foreground'
                        }
                      `}
                    >
                      <div className="flex items-center space-x-2 flex-1 min-w-0">
                        {getColumnTypeIcon(column)}
                        <span className="text-sm font-medium truncate">
                          {displayName}
                        </span>
                      </div>
                      
                      <div className="flex items-center space-x-1 shrink-0">
                        <div className={`w-1.5 h-1.5 rounded-full ${
                          status.status === 'complete' ? 'bg-green-500' :
                          status.status === 'partial' ? 'bg-yellow-500' : 'bg-gray-300'
                        }`} />
                        {isSelected && (
                          <ChevronRight className="h-3 w-3 text-primary" />
                        )}
                      </div>
                    </div>
                  )
                })}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* 右侧详细配置 */}
      <div className="flex-1 flex flex-col border rounded-lg bg-card">
        {effectiveSelectedColumn ? (
          <>
            {/* 字段信息头部 */}
            <div className="p-3 border-b bg-muted/50">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="font-semibold text-foreground flex items-center space-x-2">
                    <Settings className="h-4 w-4" />
                    <span>{effectiveSelectedColumn.columnName}</span>
                    <span>{effectiveSelectedColumn.columnComment}</span>
                    {effectiveSelectedColumn.isPrimaryKey === 1 && (
                      <Badge variant="default" className="bg-primary">主键</Badge>
                    )}
                  </h3>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Button
                    onClick={() => deleteDialog.openDialog(effectiveSelectedColumn)}
                    disabled={deleteMutation.isPending}
                    variant="outline"
                    size="sm"
                    className="text-red-600 hover:text-red-700 hover:bg-red-50"
                  >
                    {deleteMutation.isPending ? (
                      <>
                        <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-red-600 mr-2"></div>
                        删除中...
                      </>
                    ) : (
                      <>
                        <Trash2 className="h-4 w-4 mr-2" />
                        删除
                      </>
                    )}
                  </Button>
                  
                  <Button
                    onClick={handleManualSave}
                    disabled={updateMutation.isPending}
                    size="sm"
                  >
                    {updateMutation.isPending ? (
                      <>
                        <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white mr-2"></div>
                        更新中...
                      </>
                    ) : (
                      <>
                        <Save className="h-4 w-4 mr-2" />
                        更新
                      </>
                    )}
                  </Button>
                </div>
              </div>
            </div>

            {/* 配置表单 */}
            <div className="flex-1 overflow-y-auto">
              <div className="p-3">
                <ColumnConfigForm
                  key={effectiveSelectedColumn?.id} // 添加 key 确保组件重新渲染
                  initialData={effectiveSelectedColumn}
                  defaultConfigId={tableConfigId}
                  onSubmit={handleFormSubmit}
                  onCancel={() => {}} // 在分割视图中不需要取消操作
                  loading={updateMutation.isPending}
                  tableName={tableName}
                  onFormRef={handleFormRef}
                />
              </div>
            </div>
          </>
        ) : (
          <div className="flex-1 flex items-center justify-center">
            <div className="text-center">
              <Settings className="h-12 w-12 mx-auto mb-4 text-muted-foreground/30" />
              <h3 className="text-lg font-medium text-foreground mb-2">选择字段进行配置</h3>
              <p className="text-muted-foreground mb-4">
                从左侧列表中选择一个字段来查看和编辑其配置
              </p>
              {data.length === 0 && (
                <p className="text-sm text-muted-foreground">
                  请先在表配置中添加字段
                </p>
              )}
            </div>
          </div>
        )}
      </div>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevColumnConfig) => item?.columnName || 'Unknown'}
      />
    </div>
  )
}