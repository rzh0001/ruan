'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { TableConfigListPanel } from '@/modules/system/tableConfig/TableConfigListPanel'
import { TableConfigForm } from './TableConfigForm'
import { TableSelectorDialog } from './TableSelectorDialog'
import { TableConfigDialog } from './TableConfigDialog'
import { useCreateTableConfig, useUpdateTableConfig, useDeleteTableConfig} from './tableConfig.hooks'
import { tableConfigApi } from './tableConfig.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'

export function TableConfigPage() {
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevTableConfig | null>(null)

  // 新增流程状态
  const [selectorDialogOpen, setSelectorDialogOpen] = useState(false)
  const [configDialogOpen, setConfigDialogOpen] = useState(false)
  const [selectedTableName, setSelectedTableName] = useState<string>('')

  // CRUD 操作
  const createMutation = useCreateTableConfig()
  const updateMutation = useUpdateTableConfig()
  const deleteMutation = useDeleteTableConfig()

  // 打开创建对话框 - 新流程：先选择表
  const openCreateDialog = () => {
    setSelectorDialogOpen(true)
  }

  // 表选择完成后，打开配置对话框
  const handleTableSelected = (tableName: string) => {
    setSelectedTableName(tableName)
    setEditingItem(null)
    setSelectorDialogOpen(false)
    setConfigDialogOpen(true)
  }

  // 打开编辑对话框 - 直接打开配置对话框
  const openEditDialog = (tableConfig: DevTableConfig) => {
    setEditingItem(tableConfig)
    setSelectedTableName(tableConfig.tableName)
    setConfigDialogOpen(true)
  }

  // 配置对话框成功回调
  const handleConfigSuccess = () => {
    setConfigDialogOpen(false)
    setEditingItem(null)
    setSelectedTableName('')
  }

  // 处理表单提交（保留原有的简单表单）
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
          onAdd={() => openCreateDialog()}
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

      {/* 表选择对话框 */}
      <TableSelectorDialog
        open={selectorDialogOpen}
        onOpenChange={setSelectorDialogOpen}
        onTableSelect={handleTableSelected}
      />

      {/* 表配置对话框 */}
      <TableConfigDialog
        open={configDialogOpen}
        onOpenChange={setConfigDialogOpen}
        editingConfig={editingItem}
        selectedTableName={selectedTableName}
        onSuccess={handleConfigSuccess}
      />

      {/* 原有的简单表单对话框（保留作为备用） */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑开发工具表配置' : '新增开发工具表配置'}
            </DialogTitle>
          </DialogHeader>
          
          <TableConfigForm
            initialData={editingItem || undefined}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
          />
        </DialogContent>
      </Dialog>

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