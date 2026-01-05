'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { DictListPanel } from '@/modules/system/dict/DictListPanel'
import { DictForm } from './DictForm'
import { useCreateDict, useUpdateDict, useDeleteDict} from './dict.hooks'
import { dictApi } from './dict.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { SysDict, DictCreateDto, DictUpdateDto } from './dict.types'

export function DictPage() {
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDict | null>(null)

  // CRUD 操作
  const createMutation = useCreateDict()
  const updateMutation = useUpdateDict()
  const deleteMutation = useDeleteDict()

  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (dict: SysDict) => {
    setEditingItem(dict)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: DictCreateDto | DictUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as DictUpdateDto)
      } else {
        await createMutation.mutateAsync(data as DictCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<SysDict>()

  // 处理删除
  const handleDelete = async (dict: SysDict) => {
    deleteDialog.openDialog(dict)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    // TODO: 刷新列表数据
    console.log('刷新字典数据')
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await dictApi.export({})
      const filename = generateTimestampFilename('字典数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入字典数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">字典管理</h1>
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
        <DictListPanel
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
              {editingItem ? '编辑字典' : '新增字典'}
            </DialogTitle>
          </DialogHeader>
          
          <DictForm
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
        getRecordName={(item: SysDict) => item?.dictName || `ID: ${item?.id}`}
      />
    </div>
  )
}