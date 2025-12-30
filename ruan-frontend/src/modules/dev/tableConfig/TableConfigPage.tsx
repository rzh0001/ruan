'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { LargeDialog, LargeDialogContent, LargeDialogHeader, LargeDialogTitle } from '@/components/ui/large-dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { TableConfigListPanel } from '@/modules/dev/tableConfig/TableConfigListPanel'
import { TableConfigForm } from './TableConfigForm'
import { TableSelectorDialog } from './TableSelectorDialog'
import { useCreateTableConfig, useUpdateTableConfig, useDeleteTableConfig} from './tableConfig.hooks'
import { tableConfigApi } from './tableConfig.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { toast } from 'sonner'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'

export function TableConfigPage() {
  const router = useRouter()
  const { addTab } = useTabsStore()
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevTableConfig | null>(null)
  
  // 表选择器状态
  const [selectorDialogOpen, setSelectorDialogOpen] = useState(false)

  // CRUD 操作
  const createMutation = useCreateTableConfig()
  const updateMutation = useUpdateTableConfig()
  const deleteMutation = useDeleteTableConfig()

  // 打开表选择器对话框
  const openCreateDialog = () => {
    setSelectorDialogOpen(true)
  }

  // 处理表选择
  const handleTableSelect = (tableName: string) => {
    console.log('TableConfigPage - 收到表选择:', tableName)
    
    // 关闭选择器对话框
    setSelectorDialogOpen(false)
    
    // 打开新tab
    const tabHref = `/dev/tableConfig/new?tableName=${encodeURIComponent(tableName)}`
    console.log('TableConfigPage - 准备添加tab:', tabHref)
    
    addTab({
      title: `新增表配置 - ${tableName}`,
      href: tabHref,
      closable: true,
    })
    
    console.log('TableConfigPage - 准备导航到:', tabHref)
    
    // 导航到新tab
    router.push(tabHref)
  }

  // 打开编辑对话框
  const openEditDialog = (tableConfig: DevTableConfig) => {
    setEditingItem(tableConfig)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: TableConfigCreateDto | TableConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as TableConfigUpdateDto)
      } else {
        await createMutation.mutateAsync(data as TableConfigCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      // 错误已在hooks中处理
    }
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
    // TODO: 刷新列表数据
    console.log('刷新开发工具表配置数据')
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
    // TODO: 实现导入功能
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
        {/* CRUD模式：只显示列表面板 */}
        <TableConfigListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
      </div>

      {/* 表选择器对话框 */}
      <TableSelectorDialog
        open={selectorDialogOpen}
        onOpenChange={setSelectorDialogOpen}
        onTableSelect={handleTableSelect}
      />

      {/* 编辑表单对话框 */}
      <LargeDialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <LargeDialogContent>
          <LargeDialogHeader>
            <LargeDialogTitle>
              编辑开发工具表配置
            </LargeDialogTitle>
          </LargeDialogHeader>
          
          <TableConfigForm
            initialData={editingItem || undefined}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
          />
        </LargeDialogContent>
      </LargeDialog>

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