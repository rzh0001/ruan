'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { DeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
#if(isTreeMode)
import { #(frontendComponentName)TreePanel } from '@/modules/#(moduleName)/#(frontendEntityName)/#(frontendComponentName)TreePanel'
#end
import { #(frontendComponentName)ListPanel } from '@/modules/#(moduleName)/#(frontendEntityName)/#(frontendComponentName)ListPanel'
import { #(frontendComponentName)Form } from './#(frontendComponentName)Form'
import { useCreate#(frontendComponentName), useUpdate#(frontendComponentName), useDelete#(frontendComponentName)#if(isTreeMode), use#(frontendComponentName)Tree#end } from './#(frontendEntityName).hooks'
import { #(frontendEntityName)Api } from './#(frontendEntityName).api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { #(entityClassName), #(frontendComponentName)CreateDto, #(frontendComponentName)UpdateDto } from './#(frontendEntityName).types'

export function #(frontendComponentName)Page() {
#if(isTreeMode)
  // 选中的#(tableComment)（用于右侧列表过滤）
  const [selected#(frontendComponentName)Id, setSelected#(frontendComponentName)Id] = useState<number | null>(null)
#end
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<#(entityClassName) | null>(null)
#if(isTreeMode)
  const [parentId, setParentId] = useState<number | undefined>(undefined)
#end

  // CRUD 操作
  const createMutation = useCreate#(frontendComponentName)()
  const updateMutation = useUpdate#(frontendComponentName)()
  const deleteMutation = useDelete#(frontendComponentName)()
#if(isTreeMode)
  const { refetch: refetchTree } = use#(frontendComponentName)Tree()

  // 处理树形节点选择
  const handleTreeNodeSelect = (#(frontendEntityName)Id: number | null) => {
    setSelected#(frontendComponentName)Id(#(frontendEntityName)Id)
  }
#end

  // 打开创建对话框
  const openCreateDialog = (#if(isTreeMode)parent#(frontendComponentName)Id?: number#end) => {
#if(isTreeMode)
    setParentId(parent#(frontendComponentName)Id)
#end
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (#(frontendEntityName): #(entityClassName)) => {
    setEditingItem(#(frontendEntityName))
#if(isTreeMode)
    setParentId(undefined)
#end
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: #(frontendComponentName)CreateDto | #(frontendComponentName)UpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as #(frontendComponentName)UpdateDto)
      } else {
#if(isTreeMode)
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        const createData = { 
          ...data, 
          parentId: data.parentId !== undefined ? data.parentId : (parentId || 0) 
        } as #(frontendComponentName)CreateDto
        console.log('🚀 Creating #(frontendEntityName) with data:', createData)
        await createMutation.mutateAsync(createData)
#else
        await createMutation.mutateAsync(data as #(frontendComponentName)CreateDto)
#end
      }
      setIsFormOpen(false)
      setEditingItem(null)
#if(isTreeMode)
      setParentId(undefined)
      // 刷新树数据
      refetchTree()
#end
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<#(entityClassName)>()

  // 处理删除
  const handleDelete = async (#(frontendEntityName): #(entityClassName)) => {
    deleteDialog.openDialog(#(frontendEntityName))
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
#if(isTreeMode)
        // 刷新树数据
        refetchTree()
#end
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
#if(isTreeMode)
    refetchTree()
#else
    // TODO: 刷新列表数据
    console.log('刷新#(tableComment)数据')
#end
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await #(frontendEntityName)Api.export({})
      const filename = generateTimestampFilename('#(tableComment)数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入#(tableComment)数据')
    toast.info('导入功能开发中...')
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6 bg-white">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">#(tableComment)管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog(#if(isTreeMode)0#end)}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 - 白色背景 */}
      <div className="flex-1 min-h-0 bg-white">
#if(isTreeMode)
        <div className="h-full flex gap-6 bg-white">
          {/* 左侧#(tableComment)结构 - 固定宽度，使用表格样式 */}
          <div className="w-64 shrink-0">
            <div className="h-full rounded-lg bg-white overflow-hidden">
              <#(frontendComponentName)TreePanel
                selected#(frontendComponentName)Id={selected#(frontendComponentName)Id}
                onNodeSelect={handleTreeNodeSelect}
                onAdd={openCreateDialog}
                onEdit={openEditDialog}
                onDelete={handleDelete}
              />
            </div>
          </div>

          {/* 右侧#(tableComment)列表 - 自适应宽度，但不超出容器 */}
          <div className="flex-1 min-h-0 min-w-0 overflow-hidden bg-white">
            <#(frontendComponentName)ListPanel
              selected#(frontendComponentName)Id={selected#(frontendComponentName)Id}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelected#(frontendComponentName)Id(null)}
            />
          </div>
        </div>
#else
        {/* CRUD模式：只显示列表面板 */}
        <div className="bg-white">
          <#(frontendComponentName)ListPanel
            onEdit={openEditDialog}
            onDelete={handleDelete}
            onAdd={openCreateDialog}
          />
        </div>
#end
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑#(tableComment)' : '新增#(tableComment)'}
            </DialogTitle>
          </DialogHeader>
          
          <#(frontendComponentName)Form
            initialData={editingItem || undefined}
#if(isTreeMode)
            defaultParentId={parentId} // 传递预设的父#(tableComment)ID
#end
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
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
        getRecordName={(item: #(entityClassName)) => {
#for(column : table.columns)
#if(column.name.contains("name") || column.name.contains("title") || column.name.contains("label"))
          return item?.#(column.property) || `ID: ${item?.id}`
#break
#end
#end
          return `ID: ${item?.id}` // 如果没有找到名称字段，使用ID
        }}
      />
    </div>
  )
}