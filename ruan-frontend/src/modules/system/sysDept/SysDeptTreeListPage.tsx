'use client'

import { useState } from 'react'
import { Plus, RefreshCw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ResizablePanelGroup, ResizablePanel, ResizableHandle } from '@/components/ui/resizable'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { SysDeptTreePanel } from '@/modules/system/sysDept/SysDeptTreePanel'
import { SysDeptListPage } from '@/modules/system/sysDept/SysDeptListPage'
import { SysDeptForm } from './SysDeptForm'
import { useCreateSysDept, useUpdateSysDept, useDeleteSysDept, useDeptTree } from './sysDept.hooks'
import type { SysDept, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'

export function SysDeptTreeListPage() {
  // 选中的部门（用于右侧列表过滤）
  const [selectedDeptId, setSelectedDeptId] = useState<number | null>(null)
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDept | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateSysDept()
  const updateMutation = useUpdateSysDept()
  const deleteMutation = useDeleteSysDept()
  const { refetch: refetchTree } = useDeptTree()

  // 处理树形节点选择
  const handleTreeNodeSelect = (deptId: number | null) => {
    setSelectedDeptId(deptId)
  }

  // 打开创建对话框
  const openCreateDialog = (parentDeptId?: number) => {
    setParentId(parentDeptId)
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (dept: SysDept) => {
    setEditingItem(dept)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: SysDeptCreateDto | SysDeptUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as SysDeptUpdateDto)
      } else {
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        const createData = { 
          ...data, 
          parentId: data.parentId !== undefined ? data.parentId : (parentId || 0) 
        } as SysDeptCreateDto
        console.log('🚀 Creating dept with data:', createData)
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
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deletingDept, setDeletingDept] = useState<SysDept | null>(null)

  // 处理删除
  const handleDelete = async (dept: SysDept) => {
    setDeletingDept(dept)
    setDeleteDialogOpen(true)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deletingDept) {
      try {
        await deleteMutation.mutateAsync(deletingDept.id)
        setDeleteDialogOpen(false)
        setDeletingDept(null)
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    refetchTree()
  }

  // 导出功能（占位）
  const handleExport = async () => {
    // TODO: 实现导出功能
    console.log('导出部门数据')
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入部门数据')
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">部门管理</h1>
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

      {/* 主要内容区域 - 移除分隔线，调整布局 */}
      <div className="flex-1 min-h-0">
        <div className="h-full flex gap-6">
          {/* 左侧组织架构 */}
          <div className="w-80 flex-shrink-0">
            <div className="h-full border border-gray-200 rounded-lg bg-white">
              <div className="p-4 border-b border-gray-200">
                <h2 className="text-base font-semibold text-gray-900">组织架构</h2>
              </div>
              <div className="h-full overflow-hidden">
                <SysDeptTreePanel
                  selectedDeptId={selectedDeptId}
                  onNodeSelect={handleTreeNodeSelect}
                  onAdd={openCreateDialog}
                  onEdit={openEditDialog}
                  onDelete={handleDelete}
                />
              </div>
            </div>
          </div>

          {/* 右侧部门列表 */}
          <div className="flex-1 min-h-0">
            <SysDeptListPage
              selectedDeptId={selectedDeptId}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedDeptId(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑部门' : '新增部门'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDeptForm
            initialData={editingItem || undefined}
            parentId={parentId} // 传递预设的父部门ID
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
              确定要删除部门"{deletingDept?.deptName}"吗？此操作无法撤销。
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