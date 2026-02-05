'use client'

import { useState } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
#if(isTreeStructure)
import { #(className)TreePanel } from './#(className)TreePanel'
#end
#if(isParentChildMode)
import { #(className)ListPanel } from './#(className)ParentChildListPanel'
#else
import { #(className)ListPanel } from './#(className)ListPanel'
#end
import { #(className)Form } from './#(className)Form'
import { useCreate#(className), useUpdate#(className), useDelete#(className)#if(isTreeStructure), use#(className)Tree#end } from './#(entityName).hooks'
import { #(entityName)Api } from './#(entityName).api'
import { downloadExcel, generateTimestampFilename } from '@/utils/import-export'
import { toast } from 'sonner'
import type { #(className), #(className)CreateDto, #(className)UpdateDto } from './#(entityName).types'

export function #(className)Page() {
#if(isTreeStructure)
  // 选中的节点（用于右侧列表过滤）
  const [selectedNodeId, setSelectedNodeId] = useState<number | null>(null)
#end
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<#(className) | null>(null)
#if(isTreeStructure)
  const [parentId, setParentId] = useState<number | undefined>(undefined)
#end

  // CRUD 操作
  const createMutation = useCreate#(className)()
  const updateMutation = useUpdate#(className)()
  const deleteMutation = useDelete#(className)()
#if(isTreeStructure)
  const { refetch: refetchTree } = use#(className)Tree()
#end

#if(isTreeStructure)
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
#else
  // 打开创建对话框
  const openCreateDialog = () => {
    setEditingItem(null)
    setIsFormOpen(true)
  }
#end

  // 打开编辑对话框
  const openEditDialog = (item: #(className)) => {
    setEditingItem(item)
#if(isTreeStructure)
    setParentId(undefined)
#end
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: #(className)CreateDto | #(className)UpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as #(className)UpdateDto)
      } else {
#if(isTreeStructure)
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        const createData = { 
          ...data, 
          #(parentIdField): data.#(parentIdField) !== undefined ? data.#(parentIdField) : (parentId || 0) 
        } as #(className)CreateDto
        await createMutation.mutateAsync(createData)
#else
        await createMutation.mutateAsync(data as #(className)CreateDto)
#end
      }
      setIsFormOpen(false)
      setEditingItem(null)
#if(isTreeStructure)
      setParentId(undefined)
#end
    } catch {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<#(className)>()

  // 处理删除
  const handleDelete = async (item: #(className)) => {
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
#if(isTreeStructure)
    refetchTree()
#else
    // TODO: 刷新列表数据
    console.log('刷新#(tableComment)数据')
#end
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await #(entityName)Api.export({})
      const filename = generateTimestampFilename('#(tableComment)数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入#(tableComment)数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">#(tableComment)管理</h1>
#if(isParentChildMode)
          <p className="text-sm text-gray-500 mt-1">母子表模式 - 点击"维护数据"按钮管理子表数据</p>
#end
        </div>
        
        <ActionButtons
#if(isTreeStructure)
          onAdd={() => openCreateDialog(0)}
#else
          onAdd={() => openCreateDialog()}
#end
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 - 白色背景 */}
      <div className="flex-1 min-h-0 bg-white">
#if(isTreeStructure)
        {/* 树形结构：左右布局 */}
        <div className="h-full flex gap-6 bg-white">
          {/* 左侧树形面板 - 固定宽度，使用表格样式 */}
          <div className="w-64 shrink-0">
            <div className="h-full rounded-lg bg-white overflow-hidden">
              <#(className)TreePanel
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
            <#(className)ListPanel
              selectedNodeId={selectedNodeId}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedNodeId(null)}
            />
          </div>
        </div>
#else
        {/* 非树形结构：只显示列表面板 */}
        <div className="bg-white">
          <#(className)ListPanel
            onEdit={openEditDialog}
            onDelete={handleDelete}
            onAdd={openCreateDialog}
          />
        </div>
#end
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑#(tableComment)' : '新增#(tableComment)'}
            </DialogTitle>
          </DialogHeader>
          
          <#(className)Form
            initialData={editingItem || undefined}
#if(isTreeStructure)
            #(parentIdField)={parentId} // 传递预设的父节点ID
#end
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
        getRecordName={(item: #(className)) => `ID: ${item?.id}`}
      />
    </div>
  )
}