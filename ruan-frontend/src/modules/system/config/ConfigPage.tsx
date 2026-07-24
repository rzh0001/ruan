'use client'

import dynamic from 'next/dynamic'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ActionButtons } from '@/components/ActionButtons'
import { ConfigListPanel } from '@/modules/system/config/ConfigListPanel'

const ConfigForm = dynamic(() => import('./ConfigForm').then(m => m.ConfigForm), { ssr: false })
import { useCreateConfig, useUpdateConfig, useDeleteConfig} from './config.hooks'
import { configApi } from './config.api'
import { useCrudPage } from '@/hooks/useCrudPage'
import type { SysConfig, ConfigCreateDto, ConfigUpdateDto } from './config.types'

export function ConfigPage() {
  // CRUD 操作
  const createMutation = useCreateConfig()
  const updateMutation = useUpdateConfig()
  const deleteMutation = useDeleteConfig()

  // 统一 CRUD 页面逻辑
  const {
    isFormOpen, setIsFormOpen, editingItem,
    deleteDialog,
    openCreateDialog, openEditDialog,
    handleFormSubmit, handleDelete, confirmDelete, isSubmitting,
    handleRefresh, handleImport, handleExport,
  } = useCrudPage<SysConfig, ConfigCreateDto, ConfigUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '系统配置',
      queryKey: 'sysConfig',
      exportApi: () => configApi.export({}),
    }
  )

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 whitespace-nowrap">系统配置管理</h1>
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
          <ConfigListPanel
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
              {editingItem ? '编辑系统配置' : '新增系统配置'}
            </DialogTitle>
          </DialogHeader>
          
          <ConfigForm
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
        getRecordName={(item: SysConfig) => `${item?.module}-${item?.code}` || `ID: ${item?.id}`}
      />
    </div>
  )
}