'use client'

import React, { useState } from 'react'
import { useRouter } from 'next/navigation'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Settings } from 'lucide-react'
import { toast } from 'sonner'

import { useTableData } from '@/hooks/useTableData'
import { useDictTree, useCreateDict, useUpdateDict, useDeleteDict, useBatchDeleteDicts } from './dict.hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
import { DataTable, type TableColumn } from '@/components/DataTable'
import { ActionMenu } from '@/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'

import { DictForm } from './DictForm'
import { dictApi } from './dict.api'
import type { SysDict, DictCreateDto, DictUpdateDto } from './dict.types'

interface DictListPanelProps {
  selectedDictId?: number | null
  onEdit?: (dict: SysDict) => void
  onDelete?: (dict: SysDict) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'parentId',
    label: '上级字典',
    type: 'text',
    placeholder: '',
  },
  {
    key: 'dictName',
    label: '字典名称',
    type: 'text',
    placeholder: '请输入字典名称',
  },
  {
    key: 'dictCode',
    label: '字典标识',
    type: 'text',
    placeholder: '请输入字典标识',
  },
  {
    key: 'description',
    label: '字典描述',
    type: 'text',
    placeholder: '请输入字典描述',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'dictName', label: '字典名称', visible: true, width: ''},
  { key: 'dictCode', label: '字典标识', visible: true, width: ''},
  { key: 'description', label: '字典描述', visible: true, width: ''},
]

export function DictListPanel({ 
  selectedDictId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: DictListPanelProps) {
  const router = useRouter()
  
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 数据获取
  const queryResult = useTableData(
    'dict-list',
    (params) => dictApi.getList(params as any),
    queryParams as any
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
    if (selectedDictId !== undefined) {
      // 使用 setTimeout 来避免在渲染过程中调用 setState
      const timeoutId = setTimeout(() => {
        handleParamsUpdate({
          pageNum: 1, // 重置到第一页
          parentId: selectedDictId || undefined,
        })
      }, 0)
      
      return () => clearTimeout(timeoutId)
    }
  }, [selectedDictId, handleParamsUpdate])

  // CRUD 操作
  const createMutation = useCreateDict()
  const updateMutation = useUpdateDict()
  const deleteMutation = useDeleteDict()
  const batchDeleteMutation = useBatchDeleteDicts()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDict | null>(null)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysDict>()
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysDict | null>(null)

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

  const openEditDialog = (record: SysDict) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: SysDict) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: DictCreateDto | DictUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as DictUpdateDto)
      } else {
        await createMutation.mutateAsync(data as DictCreateDto)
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

  const handleDelete = async (record: SysDict) => {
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

  // 渲染单元格内容
  const renderCell = (record: SysDict, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? new Date(record.created).toLocaleString() : '-'
      case 'updated':
        return record.updated ? new Date(record.updated).toLocaleString() : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 维护字典数据
  const handleManageDictData = (dict: SysDict) => {
    // 在当前页面跳转到字典数据管理页面
    const url = `/system/dictData?dictCode=${encodeURIComponent(dict.dictCode)}`
    router.push(url)
  }

  // 渲染操作菜单
  const renderActions = (record: SysDict) => (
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
      customActions={[
        {
          key: 'manage-data',
          label: '维护数据',
          icon: <Settings className="mr-2 h-4 w-4" />,
          onClick: () => handleManageDictData(record),
        }
      ]}
    />
  )

  // 获取当前选中字典的名称（用于显示过滤状态）
  const getSelectedDictName = () => {
    if (!selectedDictId || !data) return null
    
    const selectedDict = data.find((item: SysDict) => item.id === selectedDictId)
    return selectedDict ? selectedDict.dictName : `字典ID: ${selectedDictId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedDictId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedDictName()} 下的子字典
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有字典
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有字典
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的字典）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedDictId && { parentId: selectedDictId })
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
        />
        
        <div className="flex items-center gap-2">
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
        </div>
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
                {editingItem ? '编辑字典' : '新增字典'}
              </DialogTitle>
            </DialogHeader>
            
            <DictForm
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
            <DialogTitle>字典详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">字典ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典标识</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典描述</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.description || '-'}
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
        getRecordName={(item: SysDict) => item?.dictName || `ID: ${item?.id}`}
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