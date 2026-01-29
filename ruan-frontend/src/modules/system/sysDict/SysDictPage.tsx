'use client'

import { useState } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { SysDictListPanel } from './SysDictListPanel'
import { SysDictForm } from './SysDictForm'
import { useCreateSysDict, useUpdateSysDict, useDeleteSysDict} from './sysDict.hooks'
import { sysDictApi } from './sysDict.api'
import { downloadExcel, generateTimestampFilename } from '@/utils/import-export'
import { toast } from 'sonner'
import type { SysDict, SysDictCreateDto, SysDictUpdateDto } from './sysDict.types'

export function SysDictPage() {
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDict | null>(null)

  // CRUD 操作
  const createMutation = useCreateSysDict()
  const updateMutation = useUpdateSysDict()
  const deleteMutation = useDeleteSysDict()

  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (item: SysDict) => {
    setEditingItem(item)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: SysDictCreateDto | SysDictUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as SysDictUpdateDto)
      } else {
        await createMutation.mutateAsync(data as SysDictCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<SysDict>()

  // 处理删除
  const handleDelete = async (item: SysDict) => {
    deleteDialog.openDialog(item)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    // TODO: 刷新列表数据
    console.log('刷新字典表数据')
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await sysDictApi.export({})
      const filename = generateTimestampFilename('字典表数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入字典表数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">字典表管理</h1>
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

      {/* 主要内容区域 - 白色背景 */}
      <div className="flex-1 min-h-0 bg-white">
        {/* 非树形结构：只显示列表面板 */}
        <div className="bg-white">
          <SysDictListPanel
            onEdit={openEditDialog}
            onDelete={handleDelete}
            onAdd={openCreateDialog}
          />
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑字典表' : '新增字典表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDictForm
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
        getRecordName={(item: SysDict) => `ID: ${item?.id}`}
      />
    </div>
  )
}