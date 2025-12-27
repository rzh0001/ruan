'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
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

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleting#(frontendComponentName), setDeleting#(frontendComponentName)] = useState<#(entityClassName) | null>(null)

  // 处理删除
  const handleDelete = async (#(frontendEntityName): #(entityClassName)) => {
    setDeleting#(frontendComponentName)(#(frontendEntityName))
    setDeleteDialogOpen(true)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deleting#(frontendComponentName)) {
      try {
        await deleteMutation.mutateAsync(deleting#(frontendComponentName).id)
        setDeleteDialogOpen(false)
        setDeleting#(frontendComponentName)(null)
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
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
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

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
#if(isTreeMode)
        <div className="h-full flex gap-6">
          {/* 左侧#(tableComment)结构 */}
          <div className="w-80 flex-shrink-0">
            <div className="h-full border border-gray-200 rounded-lg bg-white flex flex-col">
              <div className="p-4 border-b border-gray-200 flex-shrink-0">
                <h2 className="text-base font-semibold text-gray-900">#(tableComment)结构</h2>
              </div>
              <div className="flex-1 min-h-0 overflow-hidden">
                <#(frontendComponentName)TreePanel
                  selected#(frontendComponentName)Id={selected#(frontendComponentName)Id}
                  onNodeSelect={handleTreeNodeSelect}
                  onAdd={openCreateDialog}
                  onEdit={openEditDialog}
                  onDelete={handleDelete}
                />
              </div>
            </div>
          </div>

          {/* 右侧#(tableComment)列表 */}
          <div className="flex-1 min-h-0">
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
        <#(frontendComponentName)ListPanel
          onEdit={openEditDialog}
          onDelete={handleDelete}
          onAdd={openCreateDialog}
        />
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
      <AlertDialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认删除</AlertDialogTitle>
            <AlertDialogDescription>
              确定要删除#(tableComment)"
#set(hasNameField = false)
#for(column : table.columns)
#if(column.name.contains("name") || column.name.contains("title") || column.name.contains("label"))
              {deleting#(frontendComponentName)?.#(column.property) || `ID: ${deleting#(frontendComponentName)?.id}`}
#set(hasNameField = true)
#break
#end
#end
#if(!hasNameField)
              {`ID: ${deleting#(frontendComponentName)?.id}`}
#end
              "吗？此操作无法撤销。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>取消</AlertDialogCancel>
            <AlertDialogAction 
              onClick={confirmDelete}
              className="bg-red-600 hover:bg-red-700"
            >
              确定删除
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}