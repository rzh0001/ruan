'use client'

import dynamic from 'next/dynamic'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { AccountListPanel } from '@/modules/system/account/AccountListPanel'

const AccountForm = dynamic(() => import('./AccountForm').then(m => m.AccountForm), { ssr: false })
import { useCreateAccount, useUpdateAccount, useDeleteAccount} from './account.hooks'
import { accountApi } from './account.api'
import { useCrudPage } from '@/hooks/useCrudPage'
import type { SysAccount, AccountCreateDto, AccountUpdateDto } from './account.types'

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
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 whitespace-nowrap">账户管理</h1>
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
      <div className="flex-1 min-h-0 bg-white">
        <div className="bg-white">
        {/* CRUD模式：只显示列表面板 */}
          <AccountListPanel
            onEdit={openEditDialog}
            onDelete={handleDelete}
            onAdd={openCreateDialog}
          />
        </div>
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