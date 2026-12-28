'use client'

import dynamic from 'next/dynamic'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { SysAppListPanel } from './SysAppListPanel'
import {
  useCreateSysApp,
  useUpdateSysApp,
  useDeleteSysApp,
  sysAppApi,
  type SysApp,
  type SysAppCreateDto,
  type SysAppUpdateDto,
} from './sysApp.data'
import { useCrudPage } from '@/hooks/useCrudPage'

const SysAppForm = dynamic(
  () => import('@/modules/system/sysApp/SysAppListPanel').then((m) => m.SysAppForm),
  { ssr: false },
)

export function SysAppPage() {
  const createMutation = useCreateSysApp()
  const updateMutation = useUpdateSysApp()
  const deleteMutation = useDeleteSysApp()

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
    handleExport,
  } = useCrudPage<SysApp, SysAppCreateDto, SysAppUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '应用',
      queryKey: [['sysApp'], ['apps']],
      exportApi: () => sysAppApi.export({}),
    },
  )

  return (
    <div className="h-full flex flex-col">
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">应用管理</h1>
        </div>

        <ActionButtons
          onAdd={openCreateDialog}
          onRefresh={handleRefresh}
          onExport={handleExport}
          showImport={false}
          showExport={true}
          addPermission="system:app:create"
          exportPermission="system:app:export"
        />
      </div>

      <div className="flex-1 min-h-0 py-2 px-4">
        <SysAppListPanel onEdit={openEditDialog} onDelete={handleDelete} />
      </div>

      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>{editingItem ? '编辑应用' : '新增应用'}</DialogTitle>
          </DialogHeader>

          <SysAppForm
            initialData={editingItem || undefined}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={isSubmitting}
          />
        </DialogContent>
      </Dialog>

      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysApp) => item?.appName || `ID: ${item?.id}`}
      />
    </div>
  )
}
