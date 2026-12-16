'use client'

import dynamic from 'next/dynamic'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
import {DeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ActionButtons} from '@/components/ActionButtons'
import {ConfigListPanel} from '@/modules/system/config/ConfigListPanel'
const ConfigForm = dynamic(() => import('@/modules/system/config/ConfigListPanel').then(m => m.ConfigForm), { ssr: false })
import {useCreateConfig, useUpdateConfig, useDeleteConfig, configApi} from './config.data'
import {useCrudPage} from '@/hooks/useCrudPage'
import type {SysConfig, ConfigCreateDto, ConfigUpdateDto} from './config.data'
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
    handleRefresh, handleExport,
  } = useCrudPage<SysConfig, ConfigCreateDto, ConfigUpdateDto>(
    { create: createMutation, update: updateMutation, del: deleteMutation },
    {
      entityName: '系统配置',
      queryKey: 'config',
      exportApi: () => configApi.export({}),
    }
  )

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold text-foreground whitespace-nowrap">系统配置管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog()}
          onRefresh={handleRefresh}
          onExport={handleExport}
          showExport={true}
          addPermission="system:config:create"
          exportPermission="system:config:export"
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0 py-2 px-4">
        <ConfigListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
        />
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
        getRecordName={(item: SysConfig) => item?.configName || item?.configKey || `ID: ${item?.id}`}
      />
    </div>
  )
}
