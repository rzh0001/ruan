'use client'

import { useState } from 'react'
import dynamic from 'next/dynamic'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { SysDictDataTreePanel } from './SysDictDataTreePanel'
import { SysDictDataListPanel } from './SysDictDataListPanel'

const SysDictDataForm = dynamic(() => import('./SysDictDataForm').then(m => m.SysDictDataForm), { ssr: false })
import { useCreateSysDictData, useUpdateSysDictData, useDeleteSysDictData } from './sysDictData.hooks'
import { sysDictDataApi } from './sysDictData.api'
import { useCrudPage } from '@/hooks/useCrudPage'
import type { SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto } from './sysDictData.types'

export function SysDictDataPage() {
  // 选中的节点（用于右侧列表过滤）
  const [selectedNodeId, setSelectedNodeId] = useState<number | null>(null)
  
  // 树形结构的父节点ID
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateSysDictData()
  const updateMutation = useUpdateSysDictData()
  const deleteMutation = useDeleteSysDictData()

  // 统一 CRUD 页面逻辑
  const crud = useCrudPage<SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '字典数据',
      beforeCreate: (data) => ({
        ...data,
        parentId: data.parentId !== undefined ? data.parentId : (parentId || 0),
      } as SysDictDataCreateDto),
      queryKey: [['sysDictData'], ['sysDictData', 'tree']],
      exportApi: () => sysDictDataApi.export({}),
    }
  )

  // 处理树形节点选择
  const handleTreeNodeSelect = (nodeId: number | null) => {
    setSelectedNodeId(nodeId)
  }

  // 打开创建对话框（支持传入父节点ID）
  const openCreateDialog = (parentNodeId?: number) => {
    setParentId(parentNodeId)
    crud.openCreateDialog()
  }

  // 打开编辑对话框
  const openEditDialog = (item: SysDictData) => {
    setParentId(undefined)
    crud.openEditDialog(item)
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 whitespace-nowrap">字典数据表管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog(0)}
          onRefresh={crud.handleRefresh}
          onExport={crud.handleExport}
          onImport={crud.handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 - 白色背景 */}
      <div className="flex-1 min-h-0 bg-white">
        {/* 树形结构：左右布局 */}
        <div className="h-full flex gap-6 bg-white">
          {/* 左侧树形面板 - 固定宽度，使用表格样式 */}
          <div className="w-64 shrink-0">
            <div className="h-full rounded-lg bg-white overflow-hidden">
              <SysDictDataTreePanel
                selectedNodeId={selectedNodeId}
                onNodeSelect={handleTreeNodeSelect}
                onAdd={openCreateDialog}
                onEdit={openEditDialog}
                onDelete={crud.handleDelete}
              />
            </div>
          </div>

          {/* 右侧列表面板 - 自适应宽度，但不超出容器 */}
          <div className="flex-1 min-h-0 min-w-0 overflow-hidden bg-white">
            <SysDictDataListPanel
              selectedNodeId={selectedNodeId}
              onEdit={openEditDialog}
              onDelete={crud.handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedNodeId(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={crud.isFormOpen} onOpenChange={crud.setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {crud.editingItem ? '编辑字典数据表' : '新增字典数据表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDictDataForm
            initialData={crud.editingItem || undefined}
            parentId={parentId} // 传递预设的父节点ID
            onSubmit={crud.handleFormSubmit}
            onCancel={() => crud.setIsFormOpen(false)}
            loading={crud.isSubmitting}
          />
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={crud.deleteDialog.open}
        onOpenChange={crud.deleteDialog.setOpen}
        target={crud.deleteDialog.target}
        onConfirm={crud.confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDictData) => `ID: ${item?.id}`}
      />
    </div>
  )
}