'use client'

import React, { useState, useCallback } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'

import { useTableConfigTableData, useDeleteTableConfig, useBatchDeleteTableConfigs } from './tableConfig.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { useRouter } from 'next/navigation'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import type { DevTableConfig, TableConfigQueryDto } from './tableConfig.types'

interface TableConfigListPanelProps {
  selectedTableConfigId?: number | null
  onEdit?: (tableConfig: DevTableConfig) => void
  onDelete?: (tableConfig: DevTableConfig) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'tableName',
    label: '表名',
    type: 'text',
    placeholder: '请输入表名',
  },
  {
    key: 'tableComment',
    label: '表注释',
    type: 'text',
    placeholder: '请输入表注释',
  },
  {
    key: 'moduleName',
    label: '模块名称',
    type: 'text',
    placeholder: '请输入模块名称',
  },
  {
    key: 'packageName',
    label: '包名',
    type: 'text',
    placeholder: '请输入包名',
  },
  {
    key: 'className',
    label: '类名',
    type: 'text',
    placeholder: '请输入类名',
  },
  {
    key: 'functionName',
    label: '功能名称',
    type: 'text',
    placeholder: '请输入功能名称',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'tableName', label: '表名', visible: true, width: '150px'},
  { key: 'tableComment', label: '表注释', visible: true, width: '200px'},
  { key: 'moduleName', label: '模块名称', visible: true, width: '120px'},
  { key: 'packageName', label: '包名', visible: true, width: '180px'},
  { key: 'className', label: '类名', visible: true, width: '150px'},
  { key: 'functionName', label: '功能名称', visible: true, width: '120px'},
]

export function TableConfigListPanel({
  selectedTableConfigId,
  onEdit,
  onDelete,
  onAdd,
  onClearSelection
}: TableConfigListPanelProps) {
  const router = useRouter()
  const { addTab } = useTabsStore()
  
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields as SearchField[])

  // 同步URL参数
  const handleParamsUpdate = useCallback((newParams: Record<string, unknown>) => {
    updateParams(newParams as any)
  }, [updateParams])

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedTableConfigId !== undefined) {
      // 使用 setTimeout 来避免在渲染过程中调用 setState
      const timeoutId = setTimeout(() => {
        handleParamsUpdate({
          pageNum: 1, // 重置到第一页
          parentId: selectedTableConfigId || undefined,
        })
      }, 0)
      
      return () => clearTimeout(timeoutId)
    }
  }, [selectedTableConfigId, handleParamsUpdate])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
  } = useTableConfigTableData(queryParams as unknown as TableConfigQueryDto)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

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

  // CRUD 操作
  const deleteMutation = useDeleteTableConfig()
  const batchDeleteMutation = useBatchDeleteTableConfigs()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevTableConfig | null>(null)

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<DevTableConfig>()
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 表格操作
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
  const openEditDialog = (record: DevTableConfig) => {
    console.log('TableConfigListPanel - openEditDialog被调用, onEdit存在:', !!onEdit)
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const handleDelete = async (record: DevTableConfig) => {
    if (onDelete) {
      onDelete(record)
    } else {
      deleteDialog.openDialog(record)
    }
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
        // React Query 会自动刷新数据
      } catch {
        // 错误已在 mutation 中处理
      }
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    setBatchDeleteDialogOpen(true)
  }

  // 确认批量删除
  const confirmBatchDelete = async () => {
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
      // React Query 会自动刷新数据
    } catch {
      // 错误已在 mutation 中处理
    }
  }

  // 渲染单元格内容
  const renderCell = (record: DevTableConfig, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? new Date(record.created).toLocaleString() : '-'
      case 'updated':
        return record.updated ? new Date(record.updated).toLocaleString() : '-'
      default:
        const value = (record as unknown as Record<string, unknown>)[columnKey]
        return String(value || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: DevTableConfig) => (
    <ActionMenu
      record={record}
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

  // 获取当前选中开发工具表配置的名称（用于显示过滤状态）
  const getSelectedTableConfigName = () => {
    if (!selectedTableConfigId || !data) return null
    
    const selectedTableConfig = data.find((item: DevTableConfig) => item.id === selectedTableConfigId)
    return selectedTableConfig ? selectedTableConfig.tableName : `开发工具表配置ID: ${selectedTableConfigId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedTableConfigId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedTableConfigName()} 下的子开发工具表配置
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有开发工具表配置
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有开发工具表配置
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as unknown as Record<string, unknown>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的开发工具表配置）
            const resetParams: Record<string, unknown> = {
              pageNum: 1,
              pageSize: Number((queryParams as unknown as Record<string, unknown>).pageSize) || 10,
              ...(selectedTableConfigId && { parentId: selectedTableConfigId })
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
          selectedIds={selectedIds}
          onSelectAll={handleSelectAll}
          onSelectOne={handleSelectOne}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
        />
      </div>

      {/* 分页 */}
      <div className="mt-4 shrink-0">
        <Pagination
          current={Number((queryParams as unknown as Record<string, unknown>).pageNum) || 1}
          pageSize={Number((queryParams as unknown as Record<string, unknown>).pageSize) || 10}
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
      {(() => {
        const shouldShow = !onEdit && !onAdd
        console.log('TableConfigListPanel - 表单对话框显示条件:', { onEdit: !!onEdit, onAdd: !!onAdd, shouldShow, isFormOpen })
        return shouldShow
      })() && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent width="90%">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑开发工具表配置' : '新增开发工具表配置'}
              </DialogTitle>
            </DialogHeader>
            
            <div className="p-4">
              <p className="text-gray-500">表单组件待实现</p>
            </div>
          </DialogContent>
        </Dialog>
      )}

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevTableConfig) => {
          return item?.tableName || `ID: ${item?.id}`
        }}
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