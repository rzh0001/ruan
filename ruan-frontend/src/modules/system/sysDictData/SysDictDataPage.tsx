'use client'

import { useState } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { SysDictDataTreePanel } from './SysDictDataTreePanel'
import { SysDictDataListPanel } from './SysDictDataListPanel'
import { SysDictDataForm } from './SysDictDataForm'
import { useCreateSysDictData, useUpdateSysDictData, useDeleteSysDictData, useSysDictDataTree} from './sysDictData.hooks'
import { sysDictDataApi } from './sysDictData.api'
import { downloadExcel, generateTimestampFilename } from '@/utils/import-export'
import { toast } from 'sonner'
import type { SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto } from './sysDictData.types'

export function SysDictDataPage() {
  // 选中的节点（用于右侧列表过滤）
  const [selectedNodeId, setSelectedNodeId] = useState<number | null>(null)
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDictData | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateSysDictData()
  const updateMutation = useUpdateSysDictData()
  const deleteMutation = useDeleteSysDictData()
  const { refetch: refetchTree } = useSysDictDataTree()

  // 处理树形节点选择
  const handleTreeNodeSelect = (nodeId: number | null) => {
    setSelectedNodeId(nodeId)
  }

  // 打开创建对话框
  const openCreateDialog = (parentNodeId?: number) => {
    setParentId(parentNodeId)
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (item: SysDictData) => {
    setEditingItem(item)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: SysDictDataCreateDto | SysDictDataUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as SysDictDataUpdateDto)
      } else {
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        const createData = { 
          ...data, 
          parentId: data.parentId !== undefined ? data.parentId : (parentId || 0) 
        } as SysDictDataCreateDto
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      setParentId(undefined)
    } catch (error) {
      console.error('创建/更新字典数据表失败:', error)
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<SysDictData>()

  // 处理删除
  const handleDelete = async (item: SysDictData) => {
    deleteDialog.openDialog(item)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        console.error('删除字典数据表失败:', error)
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    refetchTree()
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await sysDictDataApi.export({})
      const filename = generateTimestampFilename('字典数据表数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入字典数据表数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">字典数据表管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog(0)}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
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
                onDelete={handleDelete}
              />
            </div>
          </div>

          {/* 右侧列表面板 - 自适应宽度，但不超出容器 */}
          <div className="flex-1 min-h-0 min-w-0 overflow-hidden bg-white">
            <SysDictDataListPanel
              selectedNodeId={selectedNodeId}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedNodeId(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑字典数据表' : '新增字典数据表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDictDataForm
            initialData={editingItem || undefined}
            parentId={parentId} // 传递预设的父节点ID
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
        getRecordName={(item: SysDictData) => `ID: ${item?.id}`}
      />
    </div>
  )
}