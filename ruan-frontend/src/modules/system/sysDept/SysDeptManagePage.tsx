'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { SysDeptListPage } from './SysDeptListPage'
import { SysDeptTreeView } from './SysDeptTreeView'
import { SysDeptForm } from './SysDeptForm'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { useCreateSysDept, useUpdateSysDept, useDeleteSysDept } from './sysDept.hooks'
import type { SysDept, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'
import { cn } from '@/lib/utils'

export function SysDeptManagePage() {
  const [activeTab, setActiveTab] = useState('tree')
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDept | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateSysDept()
  const updateMutation = useUpdateSysDept()
  const deleteMutation = useDeleteSysDept()

  const openCreateDialog = (parentDeptId?: number) => {
    setParentId(parentDeptId)
    setEditingItem(null)
    setIsFormOpen(true)
  }

  const openEditDialog = (dept: SysDept) => {
    setEditingItem(dept)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  const handleFormSubmit = async (data: SysDeptCreateDto | SysDeptUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as SysDeptUpdateDto)
      } else {
        const createData = { ...data, parentId: parentId || 0 } as SysDeptCreateDto
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      setParentId(undefined)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deletingDept, setDeletingDept] = useState<SysDept | null>(null)

  const handleDelete = async (dept: SysDept) => {
    setDeletingDept(dept)
    setDeleteDialogOpen(true)
  }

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

  return (
    <div className="space-y-6">
      {/* 简单的标签页切换 */}
      <div className="border-b border-gray-200">
        <nav className="-mb-px flex space-x-8">
          <button
            onClick={() => setActiveTab('tree')}
            className={cn(
              'py-2 px-1 border-b-2 font-medium text-sm',
              activeTab === 'tree'
                ? 'border-blue-500 text-blue-600'
                : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
            )}
          >
            树形视图
          </button>
          <button
            onClick={() => setActiveTab('table')}
            className={cn(
              'py-2 px-1 border-b-2 font-medium text-sm',
              activeTab === 'table'
                ? 'border-blue-500 text-blue-600'
                : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
            )}
          >
            表格视图
          </button>
        </nav>
      </div>
      
      {/* 内容区域 */}
      {activeTab === 'tree' && (
        <SysDeptTreeView
          onAdd={openCreateDialog}
          onEdit={openEditDialog}
          onDelete={handleDelete}
        />
      )}
      
      {activeTab === 'table' && (
        <SysDeptListPage />
      )}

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