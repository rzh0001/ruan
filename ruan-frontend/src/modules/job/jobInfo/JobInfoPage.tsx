'use client'

import dynamic from 'next/dynamic'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'

import type { JobInfoListPanel as JobInfoListPanelType } from './JobInfoListPanel'
import type { JobInfoForm as JobInfoFormType } from './JobInfoListPanel'
import {
  jobInfoApi,
  useCreateJobInfo,
  useDeleteJobInfo,
  useUpdateJobInfo,
  type JobInfo,
  type JobInfoCreateDto,
  type JobInfoUpdateDto,
} from './jobInfo.data'
import { useCrudPage } from '@/hooks/useCrudPage'

const DataTablePanel = dynamic(
  () => import('./JobInfoListPanel').then((m) => m.JobInfoListPanel),
  { ssr: false },
) as typeof JobInfoListPanelType
const CreateForm = dynamic(
  () => import('./JobInfoListPanel').then((m) => m.JobInfoForm),
  { ssr: false },
) as typeof JobInfoFormType
export function JobInfoPage() {
  const createMutation = useCreateJobInfo()
  const updateMutation = useUpdateJobInfo()
  const deleteMutation = useDeleteJobInfo()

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
  } = useCrudPage<JobInfo, JobInfoCreateDto, JobInfoUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '定时任务',
      queryKey: 'jobInfo',
      exportApi: () => jobInfoApi.export({}),
    },
  )


  return (
    <div className="h-full flex flex-col">
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">定时任务管理</h1>
        <ActionButtons
            onAdd={openCreateDialog}
            onRefresh={handleRefresh}
            onExport={handleExport}
            showExport
            addPermission="job:jobInfo:create"
            exportPermission="job:jobInfo:export"
        />
      </div>

      <div className="flex-1 min-h-0 py-2 px-4">
        <DataTablePanel onEdit={openEditDialog} onDelete={handleDelete} />
      </div>

      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editingItem ? '编辑定时任务' : '新增定时任务'}</DialogTitle>
          </DialogHeader>
          <CreateForm
            key={editingItem?.id ?? 'create'}
            initialData={editingItem ?? undefined}
            onSubmit={(data) => void handleFormSubmit(data as JobInfoCreateDto | JobInfoUpdateDto)}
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
        getRecordName={(item: JobInfo) => item?.jobName || `ID: ${item?.id}`}
      />
    </div>
  )
}
