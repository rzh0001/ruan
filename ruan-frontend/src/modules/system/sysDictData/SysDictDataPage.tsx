'use client'

import {useState} from 'react'
import dynamic from 'next/dynamic'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
import {DeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ActionButtons} from '@/components/ActionButtons'
import {SysDictSelector} from './SysDictSelector'
import {SysDictDataListPanel} from './SysDictDataListPanel'
const SysDictDataForm = dynamic(() => import('./SysDictDataListPanel').then(m => m.SysDictDataForm), { ssr: false })
import {useCreateSysDictData, useUpdateSysDictData, useDeleteSysDictData, sysDictDataApi} from './sysDictData.data'
import {useCrudPage} from '@/hooks/useCrudPage'
import type {SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto} from './sysDictData.data'
export function SysDictDataPage() {
  // 选中的字典标识（用于右侧列表过滤）
  const [selectedDictCode, setSelectedDictCode] = useState<string | null>(null)

  // 表单中预填的字典标识
  const [formDictCode, setFormDictCode] = useState<string>('')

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
        dictCode: data.dictCode || formDictCode,
      } as SysDictDataCreateDto),
      queryKey: [['sysDictData'], ['sysDictData', 'tree']],
      exportApi: () => sysDictDataApi.export({}),
    }
  )

  // 处理字典选择
  const handleDictSelect = (dictCode: string | null) => {
    setSelectedDictCode(dictCode)
  }

  // 打开创建对话框
  const openCreateDialog = () => {
    setFormDictCode(selectedDictCode || '')
    crud.openCreateDialog()
  }

  // 打开编辑对话框
  const openEditDialog = (item: SysDictData) => {
    setFormDictCode(item.dictCode)
    crud.openEditDialog(item)
  }

  return (
    <div className="h-full flex flex-col bg-card">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-3 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">字典数据表管理</h1>
        </div>
        
        <ActionButtons
          onAdd={openCreateDialog}
          onRefresh={crud.handleRefresh}
          onExport={crud.handleExport}
          onImport={crud.handleImport}
          showImport={true}
          showExport={true}
          addPermission="system:dictData:create"
          exportPermission="system:dictData:export"
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0 p-4">
        <div className="h-full flex gap-6">
          {/* 左侧字典列表面板 */}
          <div className="w-64 shrink-0">
            <div className="h-full overflow-hidden border border-border">
              <SysDictSelector
                selectedDictCode={selectedDictCode}
                onSelect={handleDictSelect}
              />
            </div>
          </div>

          {/* 右侧数据列表面板 */}
          <div className="flex-1 min-h-0 min-w-0 overflow-hidden p-4">
            <SysDictDataListPanel
              selectedDictCode={selectedDictCode}
              onEdit={openEditDialog}
              onDelete={crud.handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedDictCode(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={crud.isFormOpen} onOpenChange={crud.setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {crud.editingItem ? '编辑字典数据表' : '新增字典数据表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDictDataForm
            initialData={crud.editingItem || undefined}
            initialDictCode={formDictCode}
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
