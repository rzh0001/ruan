'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { GlobalConfigListPanel } from '@/modules/system/globalConfig/GlobalConfigListPanel'
import { GlobalConfigForm } from './GlobalConfigForm'
import { useCreateGlobalConfig, useUpdateGlobalConfig, useDeleteGlobalConfig} from './globalConfig.hooks'
import { globalConfigApi } from './globalConfig.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { DevGlobalConfig, GlobalConfigCreateDto, GlobalConfigUpdateDto } from './globalConfig.types'

export function GlobalConfigPage() {
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevGlobalConfig | null>(null)

  // CRUD 操作
  const createMutation = useCreateGlobalConfig()
  const updateMutation = useUpdateGlobalConfig()
  const deleteMutation = useDeleteGlobalConfig()

  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (globalConfig: DevGlobalConfig) => {
    setEditingItem(globalConfig)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: GlobalConfigCreateDto | GlobalConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as GlobalConfigUpdateDto)
      } else {
        await createMutation.mutateAsync(data as GlobalConfigCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deletingGlobalConfig, setDeletingGlobalConfig] = useState<DevGlobalConfig | null>(null)

  // 处理删除
  const handleDelete = async (globalConfig: DevGlobalConfig) => {
    setDeletingGlobalConfig(globalConfig)
    setDeleteDialogOpen(true)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deletingGlobalConfig) {
      try {
        await deleteMutation.mutateAsync(deletingGlobalConfig.id)
        setDeleteDialogOpen(false)
        setDeletingGlobalConfig(null)
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    // TODO: 刷新列表数据
    console.log('刷新开发工具全局配置数据')
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await globalConfigApi.export({})
      const filename = generateTimestampFilename('开发工具全局配置数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入开发工具全局配置数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">开发工具全局配置管理</h1>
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
        <GlobalConfigListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑开发工具全局配置' : '新增开发工具全局配置'}
            </DialogTitle>
          </DialogHeader>
          
          <GlobalConfigForm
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
              确定要删除开发工具全局配置"
              {`ID: ${deletingGlobalConfig?.id}`}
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