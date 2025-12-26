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

import { useDictDataTableData, useCreateDictData, useUpdateDictData, useDeleteDictData, useBatchDeleteDictDatas } from './dictData.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { DictDataForm } from './DictDataForm'
import type { SysDictData, DictDataQueryDto, DictDataCreateDto, DictDataUpdateDto } from './dictData.types'

interface DictDataListPanelProps {
  dictCode?: string | null // 添加字典标识参数
  selectedDictDataId?: number | null
  onEdit?: (dictData: SysDictData) => void
  onDelete?: (dictData: SysDictData) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'parentId',
    label: '父级字典ID',
    type: 'text',
    placeholder: '请输入父级字典ID',
  },
  {
    key: 'dictCode',
    label: '字典标识',
    type: 'text',
    placeholder: '请输入字典标识',
  },
  {
    key: 'dictLabel',
    label: '字典标签（显示值）',
    type: 'text',
    placeholder: '请输入字典标签（显示值）',
  },
  {
    key: 'dictValue',
    label: '字典键值（实际值）',
    type: 'text',
    placeholder: '请输入字典键值（实际值）',
  },
  {
    key: 'levelPath',
    label: '层级路径',
    type: 'text',
    placeholder: '请输入层级路径',
  },
  {
    key: 'sortOrder',
    label: '显示顺序',
    type: 'text',
    placeholder: '请输入显示顺序',
  },
  {
    key: 'cssClass',
    label: 'CSS类名',
    type: 'text',
    placeholder: '请输入CSS类名',
  },
  {
    key: 'listClass',
    label: '列表样式类名',
    type: 'text',
    placeholder: '请输入列表样式类名',
  },
  {
    key: 'isDefault',
    label: '是否默认',
    type: 'text',
    placeholder: '请输入是否默认',
  },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    options: commonStatusOptions.enableDisable,
    placeholder: '请输入状态',
  },
  {
    key: 'remark',
    label: '备注',
    type: 'text',
    placeholder: '请输入备注',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'dictCode', label: '字典标识', visible: true, width: ''},
  { key: 'dictLabel', label: '字典标签（显示值）', visible: true, width: ''},
  { key: 'dictValue', label: '字典键值（实际值）', visible: true, width: ''},
  { key: 'parentId', label: '父级字典ID', visible: true, width: ''},
  { key: 'levelPath', label: '层级路径', visible: true, width: ''},
  { key: 'sortOrder', label: '显示顺序', visible: true, width: ''},
  { key: 'cssClass', label: 'CSS类名', visible: true, width: ''},
  { key: 'listClass', label: '列表样式类名', visible: true, width: ''},
  { key: 'isDefault', label: '是否默认', visible: true, width: ''},
  { key: 'status', label: '状态', visible: true, width: '80px'},
  { key: 'remark', label: '备注', visible: true, width: ''},
]

// 创建专用的删除对话框
const DictDataDeleteDialog = createDeleteDialog<SysDictData>('default')

export function DictDataListPanel({ 
  dictCode, // 接收字典标识参数
  selectedDictDataId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: DictDataListPanelProps) {
  // URL 参数管理 - 根据字典标识调整默认参数
  const defaultParams = {
    pageNum: 1,
    pageSize: 10,
    ...(dictCode && { dictCode }), // 如果有字典标识，添加到默认参数中
  }
  
  const { params: queryParams, updateParams } = useUrlSearchParams(defaultParams)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedDictDataId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedDictDataId || undefined,
      })
    }
  }, [selectedDictDataId])

  // 表格数据管理
  const {
    data,
    total,
    loading,
    error,
    updateParams: updateTableParams,
  } = useDictDataTableData(queryParams as any)

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Record<string, any>) => {
    ;(updateParams as any)(newParams)
    ;(updateTableParams as any)(newParams)
  }

  // 选择操作
  const selectAll = (checked: boolean) => {
    setSelectedIds(checked ? data.map(item => item.id) : [])
  }

  const selectOne = (id: number, checked: boolean) => {
    setSelectedIds(prev => 
      checked ? [...prev, id] : prev.filter(selectedId => selectedId !== id)
    )
  }

  const clearSelection = () => {
    setSelectedIds([])
  }

  const isAllSelected = data.length > 0 && selectedIds.length === data.length

  // CRUD 操作
  const createMutation = useCreateDictData()
  const updateMutation = useUpdateDictData()
  const deleteMutation = useDeleteDictData()
  const batchDeleteMutation = useBatchDeleteDictDatas()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDictData | null>(null)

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
      try {
        await deleteMutation.mutateAsync(record.id)
      } catch (error) {
        // 错误已在 mutation 中处理
      }
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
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
      case 'status':
        return (
          <StatusBadge 
            status={record.status || 0} 
            options={commonStatusOptions.enableDisable}
          />
        )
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

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时保留分页参数、parentId（如果有选中的字典数据）和dictCode（字典标识）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedDictDataId && { parentId: selectedDictDataId }),
              ...(dictCode && { dictCode }), // 保留字典标识，不重置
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
                  <label className="text-sm font-medium text-gray-500">字典标签（显示值）</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictLabel || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典键值（实际值）</label>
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
                  <label className="text-sm font-medium text-gray-500">层级路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.levelPath || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">显示顺序</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.sortOrder || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">CSS类名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.cssClass || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">列表样式类名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.listClass || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否默认</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isDefault || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">状态</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.status === 1 ? '正常' : '停用'}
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
    </div>
  )
}