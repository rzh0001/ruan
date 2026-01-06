'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
#if(isTreeStructure)
import { ResizablePanelGroup, ResizablePanel, ResizableHandle } from '@/components/ui/resizable'
import { #(className)TreePanel } from './#(className)TreePanel'
#end
import { #(className)ListPanel } from './#(className)ListPanel'
import { #(className)Form } from './#(className)Form'
import { useCreate#(className), useUpdate#(className), useDelete#(className)#if(isTreeStructure), use#(className)Tree#end } from './#(entityName).hooks'
import { #(entityName)Api } from './#(entityName).api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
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
    } catch (error) {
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
      } catch (error) {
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
    } catch (error) {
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
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">#(tableComment)管理</h1>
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

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
#if(isTreeStructure)
        {/* 树形结构：左右布局 */}
        <div className="h-full flex gap-6">
          {/* 左侧树形面板 */}
          <div className="w-80 flex-shrink-0">
            <div className="h-full border border-gray-200 rounded-lg bg-white">
              <div className="p-4 border-b border-gray-200">
                <h2 className="text-base font-semibold text-gray-900">#(tableComment)树</h2>
              </div>
              <div className="h-full overflow-hidden">
                <#(className)TreePanel
                  selectedNodeId={selectedNodeId}
                  onNodeSelect={handleTreeNodeSelect}
                  onAdd={openCreateDialog}
                  onEdit={openEditDialog}
                  onDelete={handleDelete}
                />
              </div>
            </div>
          </div>

          {/* 右侧列表面板 */}
          <div className="flex-1 min-h-0">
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
        <#(className)ListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
#end
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑#(tableComment)' : '新增#(tableComment)'}
            </DialogTitle>
          </DialogHeader>
          
          <#(className)Form
            initialData={editingItem || undefined}
#if(isTreeStructure)
            parentId={parentId} // 传递预设的父节点ID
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
        getRecordName={(item: #(className)) => item?.#(getDisplayField()) || `ID: ${item?.id}`}
      />
    </div>
  )
}