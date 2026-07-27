'use client'

import dynamic from 'next/dynamic'
import { useRouter } from 'next/navigation'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { SysDictListPanel } from './SysDictListPanel'
import { useTabsStore } from '@/stores/tabs'

const SysDictForm = dynamic(() => import('./SysDictForm').then(m => m.SysDictForm), { ssr: false })
import { useCreateSysDict, useUpdateSysDict, useDeleteSysDict} from './sysDict.hooks'
import { sysDictApi } from './sysDict.api'
import { useCrudPage } from '@/hooks/useCrudPage'
import type { SysDict, SysDictCreateDto, SysDictUpdateDto } from './sysDict.types'

export function SysDictPage() {
  const router = useRouter()
  const { addTab } = useTabsStore()

  // CRUD 操作
  const createMutation = useCreateSysDict()
  const updateMutation = useUpdateSysDict()
  const deleteMutation = useDeleteSysDict()

  // 统一 CRUD 页面逻辑
  const {
    isFormOpen, setIsFormOpen, editingItem,
    deleteDialog,
    openCreateDialog, openEditDialog,
    handleFormSubmit, handleDelete, confirmDelete, isSubmitting,
    handleRefresh, handleImport, handleExport,
  } = useCrudPage<SysDict, SysDictCreateDto, SysDictUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '字典表',
      queryKey: 'sysDict',
      exportApi: () => sysDictApi.export({}),
    }
  )

  // 打开字典数据管理 Tab 页
  const openMaintainTab = (item: SysDict) => {
    const href = `/system/sysDict/data?dictCode=${encodeURIComponent(item.dictCode)}&dictName=${encodeURIComponent(item.dictName)}`
    addTab({
      title: `${item.dictName} - 字典数据`,
      href,
      closable: true,
    })
    router.push(href)
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-3 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">字典表管理</h1>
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

      {/* 主要内容区域 - 白色背景 */}
      <div className="flex-1 min-h-0 p-4">
        {/* 非树形结构：只显示列表面板 */}
        <div className="bg-card">
          <SysDictListPanel
            onEdit={openEditDialog}
            onDelete={handleDelete}
            onAdd={openCreateDialog}
            onMaintain={openMaintainTab}
          />
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent width="80%" className="max-h-[90vh]">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑字典表' : '新增字典表'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDictForm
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
        getRecordName={(item: SysDict) => `ID: ${item?.id}`}
      />
    </div>
  )
}