'use client'

import dynamic from 'next/dynamic'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
import {DeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ActionButtons} from '@/components/ActionButtons'
import {RoleListPanel} from '@/modules/system/role/RoleListPanel'
const RoleForm = dynamic(() => import('@/modules/system/role/RoleListPanel').then(m => m.RoleForm), { ssr: false })
import {useCreateRole, useUpdateRole, useDeleteRole, roleApi} from './role.data'
import {useCrudPage} from '@/hooks/useCrudPage'
import type {SysRole, RoleCreateDto, RoleUpdateDto} from './role.data'
export function RolePage() {
  // CRUD 操作
  const createMutation = useCreateRole()
  const updateMutation = useUpdateRole()
  const deleteMutation = useDeleteRole()

  // 统一 CRUD 页面逻辑
  const {
    isFormOpen, setIsFormOpen, editingItem,
    deleteDialog,
    openCreateDialog, openEditDialog,
    handleFormSubmit, handleDelete, confirmDelete, isSubmitting,
    handleRefresh, handleImport, handleExport,
  } = useCrudPage<SysRole, RoleCreateDto, RoleUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '角色',
      queryKey: 'role',
      exportApi: () => roleApi.export({}),
    }
  )

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">角色管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog()}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
          addPermission="system:role:create"
          exportPermission="system:role:export"
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0 py-2 px-4">
        <RoleListPanel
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
              {editingItem ? '编辑角色' : '新增角色'}
            </DialogTitle>
          </DialogHeader>
          
          <RoleForm
            initialData={editingItem || undefined}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={isSubmitting}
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
        getRecordName={(item: SysRole) => item?.roleName || `ID: ${item?.id}`}
      />
    </div>
  )
}
