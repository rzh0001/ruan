'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { TableConfigListPanel } from '@/modules/dev/tableConfig/TableConfigListPanel'
import { TableSelectorDialog } from './TableSelectorDialog'
import { useDeleteTableConfig, useGenerateDefaultConfig} from './tableConfig.hooks'
import { tableConfigApi } from './tableConfig.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { toast } from 'sonner'
import type { DevTableConfig } from './tableConfig.types'

export function TableConfigPageNew() {
  const router = useRouter()
  const { addTab } = useTabsStore()
  
  // 表选择器状态
  const [selectorDialogOpen, setSelectorDialogOpen] = useState(false)

  // CRUD 操作
  const deleteMutation = useDeleteTableConfig()
  const generateDefaultConfigMutation = useGenerateDefaultConfig()

  // 打开表选择器对话框
  const openCreateDialog = () => {
    console.log('打开表选择器')
    setSelectorDialogOpen(true)
  }

  // 处理表选择 - 新的逻辑：直接生成默认配置
  const handleTableSelect = async (tableName: string) => {
    console.log('选择了表:', tableName)
    
    // 关闭选择器对话框
    setSelectorDialogOpen(false)
    
    try {
      // 调用后端生成默认配置
      const result = await generateDefaultConfigMutation.mutateAsync(tableName)
      
      // 生成成功后，打开编辑页面查看配置
      const tabHref = `/dev/tableConfig/edit/${result.data.id}`
      addTab({
        title: `配置 - ${tableName}`,
        href: tabHref,
        closable: true,
      })
      
      // 导航到编辑页面
      router.push(tabHref)
      
    } catch (error) {
      // 错误已在mutation中处理，这里不需要额外处理
      console.error('生成默认配置失败:', error)
    }
  }

  // 处理编辑 - 使用新tab
  const handleEdit = (tableConfig: DevTableConfig) => {
    const tabHref = `/dev/tableConfig/edit/${tableConfig.id}`
    addTab({
      title: `编辑 - ${tableConfig.tableName}`,
      href: tabHref,
      closable: true,
    })
    router.push(tabHref)
  }

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deletingTableConfig, setDeletingTableConfig] = useState<DevTableConfig | null>(null)

  // 处理删除
  const handleDelete = async (tableConfig: DevTableConfig) => {
    setDeletingTableConfig(tableConfig)
    setDeleteDialogOpen(true)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deletingTableConfig) {
      try {
        await deleteMutation.mutateAsync(deletingTableConfig.id)
        setDeleteDialogOpen(false)
        setDeletingTableConfig(null)
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    console.log('刷新开发工具表配置数据')
    // 这里可以触发数据重新获取
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await tableConfigApi.export({})
      const filename = generateTimestampFilename('开发工具表配置数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    console.log('导入开发工具表配置数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">开发工具表配置管理</h1>
        </div>
        
        <ActionButtons
          onAdd={openCreateDialog}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        {/* 只显示列表面板，不传递onAdd，避免重复的新增按钮 */}
        <TableConfigListPanel
          onEdit={handleEdit}
          onDelete={handleDelete}
        />
      </div>

      {/* 表选择器对话框 */}
      <TableSelectorDialog
        open={selectorDialogOpen}
        onOpenChange={setSelectorDialogOpen}
        onTableSelect={handleTableSelect}
        loading={generateDefaultConfigMutation.isPending}
      />

      {/* 删除确认对话框 */}
      <AlertDialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认删除</AlertDialogTitle>
            <AlertDialogDescription>
              确定要删除开发工具表配置"
              {deletingTableConfig?.tableName || `ID: ${deletingTableConfig?.id}`}
              "吗？此操作无法撤销。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>取消</AlertDialogCancel>
            <AlertDialogAction 
              onClick={confirmDelete}
              className="bg-red-600 hover:bg-red-700"
            >
              确定删除
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}