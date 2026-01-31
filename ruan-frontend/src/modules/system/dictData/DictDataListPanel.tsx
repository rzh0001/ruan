'use client'

import React, { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'

import { useTableData } from '@/hooks/useTableData'
import { useCreateDictData, useUpdateDictData, useDeleteDictData, useBatchDeleteDictDatas } from './dictData.hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
import { DataTable, type TableColumn } from '@/components/DataTable'
import { ActionMenu } from '@/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/components/StatusBadge'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'

import { DictDataForm } from './DictDataForm'
import { dictDataApi } from './dictData.api'
import type { SysDictData, DictDataQueryDto, DictDataCreateDto, DictDataUpdateDto } from './dictData.types'

interface DictDataListPanelProps {
  dictCode?: string | null // 添加字典标识参数
  selectedDictDataId?: number | null
  onEdit?: (dictData: SysDictData) => void
  onDelete?: (dictData: SysDictData) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置 - 按重要性排序，前4个为常用字段，统一宽度
const searchFields: SearchField[] = [
  {
    key: 'dictCode',
    label: '字典标识',
    type: 'text',
    placeholder: '请输入字典标识',
    width: '160px'
  },
  {
    key: 'dictLabel',
    label: '字典标签',
    type: 'text',
    placeholder: '请输入字典标签',
    width: '160px'
  },
  {
    key: 'dictValue',
    label: '字典键值',
    type: 'text',
    placeholder: '请输入字典键值',
    width: '160px'
  },
  {
    key: 'sortOrder',
    label: '显示顺序',
    type: 'number',
    placeholder: '请输入显示顺序',
    width: '160px'
  },
  // 以下为展开后显示的字段
  {
    key: 'parentId',
    label: '父级字典ID',
    type: 'number',
    placeholder: '请输入父级字典ID',
    width: '160px'
  },
  {
    key: 'tagColor',
    label: '标签颜色',
    type: 'text',
    placeholder: '请输入标签颜色',
    width: '160px'
  },
  {
    key: 'remark',
    label: '备注',
    type: 'text',
    placeholder: '请输入备注',
    width: '160px'
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'dictCode', label: '字典标识', visible: true, width: ''},
  { key: 'dictLabel', label: '字典标签', visible: true, width: ''},
  { key: 'dictValue', label: '字典键值', visible: true, width: ''},
  { key: 'parentId', label: '父级字典ID', visible: true, width: ''},
  { key: 'sortOrder', label: '显示顺序', visible: true, width: ''},
  { key: 'tagColor', label: '标签颜色', visible: true, width: ''},
  { key: 'remark', label: '备注', visible: true, width: ''},
]



export function DictDataListPanel({ 
  dictCode,
  selectedDictDataId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: DictDataListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 数据获取
  const queryResult = useTableData(
    'dictData-list',
    (params) => dictDataApi.getList({ ...params as any, dictCode }),
    { ...queryParams as any, dictCode }
  )
  
  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])
  
  // 选择操作
  const selectAll = (checked: boolean) => {
    setSelectedIds(checked ? queryResult.data?.data?.records?.map(item => item.id) || [] : [])
  }
  
  const selectOne = (id: number, checked: boolean) => {
    if (checked) {
      setSelectedIds(prev => [...prev, id])
    } else {
      setSelectedIds(prev => prev.filter(selectedId => selectedId !== id))
    }
  }
  
  const clearSelection = () => {
    setSelectedIds([])
  }
  
  const data = queryResult.data?.data?.records || []
  const total = queryResult.data?.data?.totalRow || 0
  const loading = queryResult.isLoading
  const error = queryResult.error

  // 同步URL参数
  const handleParamsUpdate = React.useCallback((newParams: Record<string, any>) => {
    ;(updateParams as any)(newParams)
  }, [updateParams])

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedDictDataId !== undefined) {
      // 使用 setTimeout 来避免在渲染过程中调用 setState
      const timeoutId = setTimeout(() => {
        handleParamsUpdate({
          pageNum: 1, // 重置到第一页
          parentId: selectedDictDataId || undefined,
        })
      }, 0)
      
      return () => clearTimeout(timeoutId)
    }
  }, [selectedDictDataId, handleParamsUpdate])

  const isAllSelected = data.length > 0 && selectedIds.length === data.length

  // CRUD 操作
  const createMutation = useCreateDictData()
  const updateMutation = useUpdateDictData()
  const deleteMutation = useDeleteDictData()
  const batchDeleteMutation = useBatchDeleteDictDatas()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDictData | null>(null)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysDictData>()
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysDictData | null>(null)

  // 表格操作
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
  const openCreateDialog = () => {
    if (onAdd) {
      onAdd()
    } else {
      setEditingItem(null)
      setIsFormOpen(true)
    }
  }

  const openEditDialog = (record: SysDictData) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: SysDictData) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: DictDataCreateDto | DictDataUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as DictDataUpdateDto)
      } else {
        await createMutation.mutateAsync(data as DictDataCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: SysDictData) => {
    if (onDelete) {
      onDelete(record)
    } else {
      deleteDialog.openDialog(record)
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    setBatchDeleteDialogOpen(true)
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        // 错误已在 mutation 中处理
      }
    }
  }

  // 确认批量删除
  const confirmBatchDelete = async () => {
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  // 获取父字典数据名称
  const getParentDictDataName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级字典数据'
    if (!data) return '-'
    
    const parent = data.find((item: SysDictData) => item.id === parentId)
    return parent ? parent.dictLabel : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: SysDictData, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? new Date(record.created).toLocaleString() : '-'
      case 'updated':
        return record.updated ? new Date(record.updated).toLocaleString() : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: SysDictData) => (
    <ActionMenu
      record={record}
      onView={() => openDetailDialog(record)}
      onEdit={() => {
        if (onEdit) {
          onEdit(record)
        } else {
          openEditDialog(record)
        }
      }}
      onDelete={() => {
        if (onDelete) {
          onDelete(record)
        } else {
          handleDelete(record)
        }
      }}
    />
  )

  // 获取当前选中字典数据的名称（用于显示过滤状态）
  const getSelectedDictDataName = () => {
    if (!selectedDictDataId || !data) return null
    
    const selectedDictData = data.find((item: SysDictData) => item.id === selectedDictDataId)
    return selectedDictData ? selectedDictData.dictLabel : `字典数据ID: ${selectedDictDataId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedDictDataId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedDictDataName()} 下的子字典数据
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有字典数据
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有字典数据
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单 - 包含所有按钮 */}
      <div className="mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的字典数据）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedDictDataId && { parentId: selectedDictDataId })
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
          defaultVisibleCount={4}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map(col => ({
                key: col.key,
                label: col.label,
                visible: col.visible
              }))}
              onColumnChange={(updatedColumns) => {
                const newVisibleColumns = visibleColumns.map(col => {
                  const updated = updatedColumns.find(c => c.key === col.key)
                  return updated ? { ...col, visible: updated.visible } : col
                })
                setVisibleColumns(newVisibleColumns)
              }}
            />
          }
        />
      </div>

      {/* 数据表格 */}
      <div className="flex-1">
        <DataTable
          data={data || []}
          columns={visibleColumns}
          loading={loading}
          error={error}
          selectedIds={selectedIds}
          onSelectAll={handleSelectAll}
          onSelectOne={handleSelectOne}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
        />
      </div>

      {/* 分页 */}
      <div className="mt-4 flex-shrink-0">
        <Pagination
          current={(queryParams as any).pageNum || 1}
          pageSize={(queryParams as any).pageSize || 10}
          total={total}
          onPageChange={(pageNum: number) => 
            handleParamsUpdate({ pageNum })
          }
          onPageSizeChange={(pageSize: number) => 
            handleParamsUpdate({ pageNum: 1, pageSize })
          }
        />
      </div>

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {/* 表单对话框 - 仅在没有外部处理时显示 */}
      {!onEdit && !onAdd && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent className="max-w-2xl">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑字典数据' : '新增字典数据'}
              </DialogTitle>
            </DialogHeader>
            
            <DictDataForm
              initialData={editingItem || undefined}
              onSubmit={handleFormSubmit}
              onCancel={handleFormCancel}
              loading={createMutation.isPending || updateMutation.isPending}
            />
          </DialogContent>
        </Dialog>
      )}

      {/* 详情查看对话框 */}
      <Dialog open={isDetailOpen} onOpenChange={setIsDetailOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>字典数据详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">字典数据ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典标识</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典标签</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictLabel || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典键值</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictValue || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">父级字典ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.parentId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">显示顺序</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.sortOrder || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">标签颜色</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.tagColor || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">备注</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.remark || '-'}
                  </p>
                </div>
              </div>
              
              <div className="flex justify-end pt-4">
                <Button variant="outline" onClick={() => setIsDetailOpen(false)}>
                  关闭
                </Button>
              </div>
            </div>
          )}
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDictData) => item?.dictLabel || `ID: ${item?.id}`}
      />

      {/* 批量删除确认对话框 */}
      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedIds.length}
        onConfirm={confirmBatchDelete}
        loading={batchDeleteMutation.isPending}
      />
    </div>
  )
}