'use client'

import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { SysDictDataListPanel } from './SysDictDataListPanel'
import { useCreateSysDictData, useUpdateSysDictData, useDeleteSysDictData } from './sysDictData.hooks'
import { useCrudPage } from '@/hooks/useCrudPage'
import { sysDictDataApi } from './sysDictData.api'
import type { SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto } from './sysDictData.types'
import dynamic from 'next/dynamic'
import { useRouter } from 'next/navigation'
import { ArrowLeft } from 'lucide-react'
import { Button } from '@/components/ui/button'

const SysDictDataForm = dynamic(() => import('./SysDictDataForm').then(m => m.SysDictDataForm), { ssr: false })

interface SysDictDataManagePageProps {
  dictCode: string
  dictName: string
}

/**
 * 字典数据管理页面
 * 作为字典管理页面的子页面（新 tab 页），管理指定字典的数据项
 */
export function SysDictDataManagePage({ dictCode, dictName }: SysDictDataManagePageProps) {
  const router = useRouter()

  // CRUD 操作
  const createMutation = useCreateSysDictData()
  const updateMutation = useUpdateSysDictData()
  const deleteMutation = useDeleteSysDictData()

  // 统一 CRUD 页面逻辑
  const crud = useCrudPage<SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '字典数据',
      beforeCreate: (data) => ({
        ...data,
        dictCode,
      } as SysDictDataCreateDto),
      queryKey: [['sysDictData'], ['sysDictData', 'tree']],
      exportApi: () => sysDictDataApi.export({}),
    }
  )

  return (
    <div className="h-full flex flex-col bg-card">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-3 border-b border-border">
        <div className="flex items-center gap-3">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => router.back()}
            className="h-8 w-8 p-0"
          >
            <ArrowLeft className="h-4 w-4" />
          </Button>
          <div>
            <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">
              {dictName} - 字典数据
            </h1>
          </div>
        </div>

        <ActionButtons
          onAdd={() => crud.openCreateDialog()}
          onRefresh={crud.handleRefresh}
          onExport={crud.handleExport}
          onImport={crud.handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 数据列表面板 */}
      <div className="flex-1 min-h-0 p-4">
        <div className="h-full">
          <SysDictDataListPanel
            selectedDictCode={dictCode}
            onEdit={crud.openEditDialog}
            onDelete={crud.handleDelete}
            onAdd={() => crud.openCreateDialog()}
            showFilterBanner={false}
          />
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={crud.isFormOpen} onOpenChange={crud.setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {crud.editingItem ? '编辑字典数据' : '新增字典数据'}
            </DialogTitle>
          </DialogHeader>

          <SysDictDataForm
            initialData={crud.editingItem || undefined}
            initialDictCode={dictCode}
            onSubmit={crud.handleFormSubmit}
            onCancel={() => crud.setIsFormOpen(false)}
            loading={crud.isSubmitting}
          />
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={crud.deleteDialog.open}
        onOpenChange={crud.deleteDialog.setOpen}
        target={crud.deleteDialog.target}
        onConfirm={crud.confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDictData) => `ID: ${item?.id}`}
      />
    </div>
  )
}
