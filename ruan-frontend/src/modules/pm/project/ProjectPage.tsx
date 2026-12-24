'use client'

import { useCallback, useRef, useState } from 'react'
import { ActionButtons } from '@/components/ActionButtons'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { useCrudPage } from '@/hooks/useCrudPage'
import { PM_PERMISSIONS } from '@/modules/pm/pm.shared'
import { ProjectListPanel } from './ProjectListPanel'
import { ProjectForm } from './ProjectForm'
import { ProjectDetailDialog } from './ProjectDetailDialog'
import {
  projectApi,
  useCreateProject,
  useUpdateProject,
  useDeleteProject,
  type PmProjectCreateDto,
  type PmProjectUpdateDto,
  type PmProjectVO,
} from './project.data'

export function ProjectPage() {
  const createMutation = useCreateProject()
  const updateMutation = useUpdateProject()
  const deleteMutation = useDeleteProject()

  const versionsRef = useRef<Map<string, number>>(new Map())
  const rememberData = useCallback((items: PmProjectVO[]) => {
    items.forEach((item) => versionsRef.current.set(item.id, item.version))
  }, [])

  const [detailOpen, setDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<PmProjectVO | null>(null)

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
  } = useCrudPage<PmProjectVO, PmProjectCreateDto, PmProjectUpdateDto>(
    {
      create: createMutation,
      update: {
        mutateAsync: async (data: PmProjectUpdateDto): Promise<void> => {
          if (!editingItem) throw new Error('缺少编辑目标')
          await updateMutation.mutateAsync({ ...data, id: editingItem.id })
        },
        isPending: updateMutation.isPending,
      },
      del: {
        mutateAsync: async (id: string): Promise<void> => {
          let version = versionsRef.current.get(id)
          if (version === undefined) {
            const latest = await projectApi.detail(id)
            version = latest.data.version
          }
          await deleteMutation.mutateAsync({ id, version })
          versionsRef.current.delete(id)
        },
        isPending: deleteMutation.isPending,
      },
    },
    { entityName: '项目', queryKey: 'pmProject' },
  )

  const handleBatchDelete = async (items: PmProjectVO[]) => {
    for (const item of items) {
      try {
        await deleteMutation.mutateAsync({ id: item.id, version: item.version })
        versionsRef.current.delete(item.id)
      } catch {
        // onError 已统一提示；仅 owner 可删项目，非 owner 由后端拒绝
      }
    }
  }

  return (
    <div className="h-full flex flex-col">
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <h1 className="text-xl font-bold text-foreground whitespace-nowrap">项目列表</h1>
        <ActionButtons
          onAdd={openCreateDialog}
          onRefresh={handleRefresh}
          addPermission={PM_PERMISSIONS.PROJECT_CREATE}
        />
      </div>

      <div className="flex-1 min-h-0 py-2 px-4">
        <ProjectListPanel
          onView={(item) => {
            setDetailItem(item)
            setDetailOpen(true)
          }}
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onBatchDelete={(items) => void handleBatchDelete(items)}
          onDataLoaded={rememberData}
        />
      </div>

      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editingItem ? '编辑项目设置' : '创建项目'}</DialogTitle>
            <DialogDescription>填写项目基本信息，项目 KEY 将作为工作项编号前缀。</DialogDescription>
          </DialogHeader>
          <ProjectForm
            initialData={editingItem}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={isSubmitting}
          />
        </DialogContent>
      </Dialog>

      <ProjectDetailDialog
        open={detailOpen}
        onOpenChange={setDetailOpen}
        record={detailItem}
      />

      <DeleteConfirmDialog<PmProjectVO>
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        description={
          deleteDialog.target
            ? `确定要删除项目「${deleteDialog.target.name}」吗？仅项目负责人可执行，子表数据保留不级联。`
            : undefined
        }
        getRecordName={(item) => item?.name || `ID: ${item?.id}`}
      />
    </div>
  )
}
