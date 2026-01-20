'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { ResizablePanelGroup, ResizablePanel, ResizableHandle } from '@/components/ui/resizable'
import { SysMenuTreePanel } from './SysMenuTreePanel'
import { SysMenuListPanel } from './SysMenuListPanel'
import { SysMenuForm } from './SysMenuForm'
import { useCreateSysMenu, useUpdateSysMenu, useDeleteSysMenu, useSysMenuTree} from './sysMenu.hooks'
import { sysMenuApi } from './sysMenu.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { SysMenu, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'

export function SysMenuPage() {
  // 选中的节点（用于右侧列表过滤）
  const [selectedNodeId, setSelectedNodeId] = useState<number | null>(null)
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysMenu | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateSysMenu()
  const updateMutation = useUpdateSysMenu()
  const deleteMutation = useDeleteSysMenu()
  const { refetch: refetchTree } = useSysMenuTree()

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
  const openEditDialog = (item: SysMenu) => {
    setEditingItem(item)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: SysMenuCreateDto | SysMenuUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as SysMenuUpdateDto)
      } else {
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        const createData = { 
          ...data, 
          parentId: data.parentId !== undefined ? data.parentId : (parentId || 0) 
        } as SysMenuCreateDto
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      setParentId(undefined)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<SysMenu>()

  // 处理删除
  const handleDelete = async (item: SysMenu) => {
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
    refetchTree()
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await sysMenuApi.export({})
      const filename = generateTimestampFilename('菜单表数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入菜单表数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">菜单表管理</h1>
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

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        {/* 树形结构：左右布局 - 左边固定宽度，右边自适应 */}
        <div className="h-full flex gap-6">
          {/* 左侧树形面板 - 固定宽度 */}
          <div className="w-64 flex-shrink-0">
            <div className="h-full border border-gray-200 rounded-lg bg-white">
              <div className="p-4 border-b border-gray-200">
                <h2 className="text-base font-semibold text-gray-900">菜单表树</h2>
              </div>
              <div className="h-full overflow-hidden">
                <SysMenuTreePanel
                  selectedNodeId={selectedNodeId}
                  onNodeSelect={handleTreeNodeSelect}
                  onAdd={openCreateDialog}
                  onEdit={openEditDialog}
                  onDelete={handleDelete}
                />
              </div>
            </div>
          </div>

          {/* 右侧列表面板 - 自适应宽度 */}
          <div className="flex-1 min-h-0">
            <SysMenuListPanel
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
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑菜单表' : '新增菜单表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysMenuForm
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
        getRecordName={(item: SysMenu) => item?.menuName || `ID: ${item?.id}`}
      />
    </div>
  )
}