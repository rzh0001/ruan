'use client'

import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { ConfigListPanel } from '@/modules/system/config/ConfigListPanel'
import { ConfigForm } from './ConfigForm'
import { useCreateConfig, useUpdateConfig, useDeleteConfig} from './config.hooks'
import { configApi } from './config.api'
import { downloadExcel, generateTimestampFilename } from '@/utils/import-export'
import { toast } from 'sonner'
import type { SysConfig, ConfigCreateDto, ConfigUpdateDto } from './config.types'

export function ConfigPage() {
  const queryClient = useQueryClient()
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysConfig | null>(null)

  // CRUD 操作
  const createMutation = useCreateConfig()
  const updateMutation = useUpdateConfig()
  const deleteMutation = useDeleteConfig()

  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (config: SysConfig) => {
    setEditingItem(config)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: ConfigCreateDto | ConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as ConfigUpdateDto)
      } else {
        await createMutation.mutateAsync(data as ConfigCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      console.error('创建/更新系统配置失败:', error)
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<SysConfig>()

  // 处理删除
  const handleDelete = async (config: SysConfig) => {
    deleteDialog.openDialog(config)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        console.error('删除系统配置失败:', error)
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    queryClient.invalidateQueries({ queryKey: ['sysConfig'] })
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await configApi.export({})
      const filename = generateTimestampFilename('系统配置数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch {
      toast.error('导出失败')
    }
  }

  // 导入功能（依赖后端接口实现）
  const handleImport = async () => {
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">系统配置管理</h1>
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
        <ConfigListPanel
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
              {editingItem ? '编辑系统配置' : '新增系统配置'}
            </DialogTitle>
          </DialogHeader>
          
          <ConfigForm
            initialData={editingItem || undefined}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
          />
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysConfig) => `${item?.module}-${item?.code}` || `ID: ${item?.id}`}
      />
    </div>
  )
}