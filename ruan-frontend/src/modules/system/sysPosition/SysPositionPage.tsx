'use client'

import dynamic from 'next/dynamic'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
import {DeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ActionButtons} from '@/components/ActionButtons'
import {SysPositionListPanel} from './SysPositionListPanel'
const SysPositionForm = dynamic(() => import('@/modules/system/sysPosition/SysPositionListPanel').then(m => m.SysPositionForm), { ssr: false })
import {useCreateSysPosition, useUpdateSysPosition, useDeleteSysPosition, sysPositionApi} from './sysPosition.data'
import {useCrudPage} from '@/hooks/useCrudPage'
import type {SysPosition, SysPositionCreateDto, SysPositionUpdateDto} from './sysPosition.data'
export function SysPositionPage() {
  // CRUD 操作
  const createMutation = useCreateSysPosition()
  const updateMutation = useUpdateSysPosition()
  const deleteMutation = useDeleteSysPosition()

  // 统一 CRUD 页面逻辑
  const {
    isFormOpen, setIsFormOpen, editingItem,
    deleteDialog,
    openCreateDialog, openEditDialog,
    handleFormSubmit, handleDelete, confirmDelete, isSubmitting,
    handleRefresh, handleImport, handleExport,
  } = useCrudPage<SysPosition, SysPositionCreateDto, SysPositionUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '职位表',
      queryKey: 'sysPosition',
      exportApi: () => sysPositionApi.export({}),
    }
  )

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">职位表管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog()}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
          addPermission="system:position:create"
          exportPermission="system:position:export"
        />
      </div>

      {/* 主要内容区域 - 白色背景 */}
      <div className="flex-1 min-h-0 py-2 px-4">
        <SysPositionListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑职位表' : '新增职位表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysPositionForm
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
        getRecordName={(item: SysPosition) => `ID: ${item?.id}`}
      />
    </div>
  )
}
