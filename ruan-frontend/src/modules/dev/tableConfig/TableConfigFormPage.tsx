'use client'

import { useState, useEffect } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { ArrowLeft, Plus } from 'lucide-react'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { TableConfigForm } from './TableConfigForm'
import { ColumnConfigListPanel } from '@/modules/dev/columnConfig/ColumnConfigListPanel'
import { useCreateTableConfig } from './tableConfig.hooks'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { toast } from 'sonner'
import type { TableConfigCreateDto } from './tableConfig.types'
import type { DevColumnConfig } from '@/modules/dev/columnConfig/columnConfig.types'

export function TableConfigFormPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const tableName = searchParams.get('tableName')
  const { removeTab, updateTabTitle } = useTabsStore()
  
  const [hasUnsavedChanges, setHasUnsavedChanges] = useState(false)
  const [tableConfigId, setTableConfigId] = useState<number | null>(null)
  
  // 确认对话框状态
  const [confirmDialogOpen, setConfirmDialogOpen] = useState(false)
  const [pendingAction, setPendingAction] = useState<'cancel' | 'back' | null>(null)
  
  const createMutation = useCreateTableConfig()

  // 更新tab标题
  useEffect(() => {
    if (tableName) {
      const tabId = `table-config-new-${tableName}`
      updateTabTitle(tabId, `新增表配置 - ${tableName}`)
    }
  }, [tableName, updateTabTitle])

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
      setHasUnsavedChanges(false)
      
      // 保存表配置ID，用于字段配置
      if (result.data && typeof result.data === 'object' && 'id' in result.data) {
        setTableConfigId((result.data as { id: number }).id)
      }
    } catch {
      // 错误已在hooks中处理
    }
  }

  // 处理取消操作
  const handleCancel = () => {
    if (hasUnsavedChanges) {
      setPendingAction('cancel')
      setConfirmDialogOpen(true)
    } else {
      const tabId = `table-config-new-${tableName}`
      removeTab(tabId)
      router.push('/dev/tableConfig')
    }
  }

  // 返回列表页
  const handleBackToList = () => {
    if (hasUnsavedChanges) {
      setPendingAction('back')
      setConfirmDialogOpen(true)
    } else {
      router.push('/dev/tableConfig')
    }
  }

  // 确认离开
  const confirmLeave = () => {
    const tabId = `table-config-new-${tableName}`
    
    if (pendingAction === 'cancel') {
      removeTab(tabId)
      router.push('/dev/tableConfig')
    } else if (pendingAction === 'back') {
      router.push('/dev/tableConfig')
    }
    
    setConfirmDialogOpen(false)
    setPendingAction(null)
  }

  // 处理字段配置的编辑和删除（暂时使用toast提示）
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

  return (
    <div className="h-full flex flex-col">
      {/* 页面头部 */}
      <div className="flex items-center justify-between p-6 border-b bg-white shrink-0">
        <div className="flex items-center gap-4">
          <Button
            variant="ghost"
            size="sm"
            onClick={handleBackToList}
            className="flex items-center gap-2"
          >
            <ArrowLeft className="h-4 w-4" />
            返回列表
          </Button>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">新增表配置</h1>
            <p className="text-sm text-gray-600 mt-1">
              为数据表 <code className="bg-gray-100 px-2 py-1 rounded text-sm font-mono">{tableName}</code> 创建配置
            </p>
          </div>
        </div>
        
        <div className="flex items-center gap-2">
          {hasUnsavedChanges && (
            <span className="text-sm text-orange-600 flex items-center gap-1">
              <div className="w-2 h-2 bg-orange-500 rounded-full"></div>
              有未保存的更改
            </span>
          )}
        </div>
      </div>

      {/* 主要内容区域 - 上下分布 */}
      <div className="flex-1 overflow-hidden flex flex-col">
        {/* 上半部分：表配置表单 */}
        <div className="shrink-0 border-b bg-white">
          <div className="p-6">
            <div className="mb-4">
              <h2 className="text-lg font-semibold text-gray-900 flex items-center gap-2">
                <div className="w-1 h-6 bg-blue-500 rounded"></div>
                表配置信息
              </h2>
              <p className="text-sm text-gray-600 mt-1">配置数据表的基本信息和生成选项</p>
            </div>
            
            <TableConfigForm
              initialData={undefined}
              onSubmit={handleFormSubmit}
              onCancel={handleCancel}
              loading={createMutation.isPending}
              defaultTableName={tableName}
              onFormChange={() => setHasUnsavedChanges(true)}
              compact={true} // 紧凑模式，减少内边距
            />
          </div>
        </div>

        {/* 下半部分：字段配置列表 */}
        <div className="flex-1 overflow-hidden flex flex-col bg-gray-50">
          <div className="p-6 pb-4 bg-white border-b">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-lg font-semibold text-gray-900 flex items-center gap-2">
                  <div className="w-1 h-6 bg-green-500 rounded"></div>
                  字段配置列表
                </h2>
                <p className="text-sm text-gray-600 mt-1">
                  {tableConfigId 
                    ? '配置表中各个字段的属性和行为' 
                    : '请先保存表配置后再配置字段信息'
                  }
                </p>
              </div>
              
              {tableConfigId && (
                <Button
                  onClick={handleColumnAdd}
                  className="flex items-center gap-2"
                >
                  <Plus className="h-4 w-4" />
                  新增字段配置
                </Button>
              )}
            </div>
          </div>
          
          <div className="flex-1 overflow-hidden">
            {tableConfigId ? (
              <ColumnConfigListPanel
                selectedColumnConfigId={tableConfigId}
                onEdit={handleColumnEdit}
                onDelete={handleColumnDelete}
                onAdd={handleColumnAdd}
              />
            ) : (
              <div className="h-full flex items-center justify-center bg-gray-50">
                <div className="text-center">
                  <div className="w-16 h-16 bg-gray-200 rounded-full flex items-center justify-center mx-auto mb-4">
                    <Plus className="h-8 w-8 text-gray-400" />
                  </div>
                  <h3 className="text-lg font-medium text-gray-900 mb-2">暂无字段配置</h3>
                  <p className="text-gray-600 mb-4">请先保存表配置，然后添加字段配置</p>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* 未保存更改确认对话框 */}
      <AlertDialog open={confirmDialogOpen} onOpenChange={setConfirmDialogOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认离开</AlertDialogTitle>
            <AlertDialogDescription>
              您有未保存的更改，确定要离开吗？未保存的更改将会丢失。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={() => setConfirmDialogOpen(false)}>
              取消
            </AlertDialogCancel>
            <AlertDialogAction 
              onClick={confirmLeave}
              className="bg-red-600 hover:bg-red-700"
            >
              确定离开
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}