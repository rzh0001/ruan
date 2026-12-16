'use client'

import dynamic from 'next/dynamic'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
import {DeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ActionButtons} from '@/components/ActionButtons'
import {AccountListPanel} from '@/modules/system/account/AccountListPanel'
const AccountForm = dynamic(() => import('@/modules/system/account/AccountListPanel').then(m => m.AccountForm), { ssr: false })
import {useCreateAccount, useUpdateAccount, useDeleteAccount, accountApi} from './account.data'
import {useCrudPage} from '@/hooks/useCrudPage'
import type {SysAccount, AccountCreateDto, AccountUpdateDto} from './account.data'
export function AccountPage() {
  // CRUD 操作
  const createMutation = useCreateAccount()
  const updateMutation = useUpdateAccount()
  const deleteMutation = useDeleteAccount()

  // 统一 CRUD 页面逻辑
  const {
    isFormOpen,
    setIsFormOpen,
    editingItem,
    deleteDialog,
    openCreateDialog,
    openEditDialog,
    handleFormSubmit,
    handleDelete,
    confirmDelete,
    isSubmitting,
    handleRefresh,
    handleImport,
    handleExport,
  } = useCrudPage<SysAccount, AccountCreateDto, AccountUpdateDto>(
    {
      create: createMutation,
      update: updateMutation,
      del: deleteMutation,
    },
    {
      entityName: '账户',
      queryKey: 'account',
      exportApi: () => accountApi.export({}),
    }
  )

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">账户管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog()}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
          addPermission="system:account:create"
          exportPermission="system:account:export"
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0 py-2 px-4">
        <AccountListPanel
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
              {editingItem ? '编辑账户' : '新增账户'}
            </DialogTitle>
          </DialogHeader>
          
          <AccountForm
            mode={editingItem ? 'edit' : 'create'}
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
        getRecordName={(item: SysAccount) => item?.loginName || `ID: ${item?.id}`}
      />
    </div>
  )
}
