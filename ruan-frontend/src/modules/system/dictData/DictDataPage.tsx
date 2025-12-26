'use client'

import { useState, useEffect } from 'react'
import { useSearchParams } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { DictDataTreePanel } from '@/modules/system/dictData/DictDataTreePanel'
import { DictDataListPanel } from '@/modules/system/dictData/DictDataListPanel'
import { DictDataForm } from './DictDataForm'
import { useCreateDictData, useUpdateDictData, useDeleteDictData, useDictDataTree} from './dictData.hooks'
import { dictDataApi } from './dictData.api'
import { downloadExcel, generateTimestampFilename } from '@/modules/commons/utils/import-export'
import { toast } from 'sonner'
import type { SysDictData, DictDataCreateDto, DictDataUpdateDto } from './dictData.types'

export function DictDataPage() {
  const searchParams = useSearchParams()
  const dictType = searchParams.get('dictType') // 从URL参数获取字典类型
  
  // 选中的字典数据（用于右侧列表过滤）
  const [selectedDictDataId, setSelectedDictDataId] = useState<number | null>(null)
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDictData | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreateDictData()
  const updateMutation = useUpdateDictData()
  const deleteMutation = useDeleteDictData()
  const { refetch: refetchTree } = useDictDataTree(dictType) // 传递字典类型参数

  // 处理树形节点选择
  const handleTreeNodeSelect = (dictDataId: number | null) => {
    setSelectedDictDataId(dictDataId)
  }

  // 打开创建对话框
  const openCreateDialog = (parentDictDataId?: number) => {
    setParentId(parentDictDataId)
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (dictData: SysDictData) => {
    setEditingItem(dictData)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: DictDataCreateDto | DictDataUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as DictDataUpdateDto)
      } else {
        // 创建模式：使用表单中用户选择的parentId，如果没有选择则使用预设值
        // 如果有指定字典类型，则自动设置dictType
        const createData = { 
          ...data, 
          parentId: data.parentId !== undefined ? data.parentId : (parentId || 0),
          dictType: dictType || data.dictType // 优先使用URL参数中的字典类型
        } as DictDataCreateDto
        console.log('🚀 Creating dictData with data:', createData)
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      setParentId(undefined)
      // 刷新树数据
      refetchTree()
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deletingDictData, setDeletingDictData] = useState<SysDictData | null>(null)

  // 处理删除
  const handleDelete = async (dictData: SysDictData) => {
    setDeletingDictData(dictData)
    setDeleteDialogOpen(true)
  }

  // 确认删除
  const confirmDelete = async () => {
    if (deletingDictData) {
      try {
        await deleteMutation.mutateAsync(deletingDictData.id)
        setDeleteDialogOpen(false)
        setDeletingDictData(null)
        // 刷新树数据
        refetchTree()
      } catch (error) {
        // 错误已在hooks中处理
      }
    }
  }

  // 刷新数据
  const handleRefresh = () => {
    refetchTree()
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const exportParams = dictType ? { dictType } : {}
      const response = await dictDataApi.export(exportParams)
      const filename = generateTimestampFilename(
        dictType ? `字典数据_${dictType}` : '字典数据', 
        'xlsx'
      )
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 导入功能（占位）
  const handleImport = async () => {
    // TODO: 实现导入功能
    console.log('导入字典数据数据')
    toast.info('导入功能开发中...')
  }

  // 页面标题
  const pageTitle = dictType ? `字典数据管理 - ${dictType}` : '字典数据管理'

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">{pageTitle}</h1>
          {dictType && (
            <p className="text-sm text-gray-500 mt-1">
              当前管理字典类型：<span className="font-medium">{dictType}</span>
            </p>
          )}
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog(0)}
          onRefresh={handleRefresh}
          onExport={handleExport}
          onImport={handleImport}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        <div className="h-full flex gap-6">
          {/* 左侧字典数据结构 */}
          <div className="w-80 flex-shrink-0">
            <div className="h-full border border-gray-200 rounded-lg bg-white flex flex-col">
              <div className="p-4 border-b border-gray-200 flex-shrink-0">
                <h2 className="text-base font-semibold text-gray-900">
                  {dictType ? `${dictType} 数据结构` : '字典数据结构'}
                </h2>
              </div>
              <div className="flex-1 min-h-0 overflow-hidden">
                <DictDataTreePanel
                  dictType={dictType} // 传递字典类型参数
                  selectedDictDataId={selectedDictDataId}
                  onNodeSelect={handleTreeNodeSelect}
                  onAdd={openCreateDialog}
                  onEdit={openEditDialog}
                  onDelete={handleDelete}
                />
              </div>
            </div>
          </div>

          {/* 右侧字典数据列表 */}
          <div className="flex-1 min-h-0">
            <DictDataListPanel
              dictType={dictType} // 传递字典类型参数
              selectedDictDataId={selectedDictDataId}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedDictDataId(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑字典数据' : '新增字典数据'}
            </DialogTitle>
          </DialogHeader>
          
          <DictDataForm
            initialData={editingItem || undefined}
            defaultParentId={parentId} // 传递预设的父字典数据ID
            defaultDictType={dictType} // 传递默认的字典类型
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
              确定要删除字典数据"{deletingDictData?.dictLabel}"吗？此操作无法撤销。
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