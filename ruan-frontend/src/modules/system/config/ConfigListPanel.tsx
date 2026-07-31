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

import { useConfigTableData, useCreateConfig, useUpdateConfig, useDeleteConfig, useBatchDeleteConfigs } from './config.hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
import { formatDateTime } from '@/modules/commons/utils/date-utils'
import dynamic from 'next/dynamic'
import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'

const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent
import { ActionMenu } from '@/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { useSelection } from '@/hooks/useSelection'
import { useTableActions } from '@/hooks/useTableActions'

import { ConfigForm } from './ConfigForm'
import type { SysConfig, ConfigCreateDto, ConfigUpdateDto } from './config.types'

interface ConfigListPanelProps {
  onEdit?: (config: SysConfig) => void
  onDelete?: (config: SysConfig) => void
  onAdd?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'module',
    label: '模块',
    type: 'text',
    placeholder: '请输入模块',
  },
  {
    key: 'group',
    label: '配置组',
    type: 'text',
    placeholder: '请输入配置组',
  },
  {
    key: 'code',
    label: '键',
    type: 'text',
    placeholder: '请输入键',
  },
  {
    key: 'value',
    label: '值',
    type: 'text',
    placeholder: '请输入值',
  },
  {
    key: 'remark',
    label: '描述',
    type: 'text',
    placeholder: '请输入描述',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'module', label: '模块', visible: true, width: ''},
  { key: 'group', label: '配置组', visible: true, width: ''},
  { key: 'code', label: '键', visible: true, width: ''},
  { key: 'value', label: '值', visible: true, width: ''},
  { key: 'remark', label: '描述', visible: true, width: ''},
]



export function ConfigListPanel({ 
  onEdit, 
  onDelete, 
  onAdd
}: ConfigListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useConfigTableData(queryParams)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 同步URL参数
  const handleParamsUpdate = (newParams: Record<string, unknown>) => {
    ;updateParams(newParams)
  }

  // 选择状态管理
  const {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    selectedCount,
  } = useSelection(data)

  // CRUD 操作
  const createMutation = useCreateConfig()
  const updateMutation = useUpdateConfig()
  const deleteMutation = useDeleteConfig()
  const batchDeleteMutation = useBatchDeleteConfigs()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysConfig | null>(null)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysConfig>()

  // 批量删除操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysConfig | null>(null)

  // CRUD 操作处理
  const openEditDialog = (record: SysConfig) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openCreateDialog = () => {
    if (onAdd) {
      onAdd()
    } else {
      setEditingItem(null)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: SysConfig) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: ConfigCreateDto | ConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as ConfigUpdateDto)
      } else {
        await createMutation.mutateAsync(data as ConfigCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      // React Query 会自动刷新数据
    } catch (error) {
      console.error('创建/更新系统配置失败:', error)
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: SysConfig) => {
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
      } catch (error) {
        console.error('删除系统配置失败:', error)
      }
    }
  }

  const handleBatchDelete = () => {
    handleBatchDeleteCheck(selectedIds)
  }

  const confirmBatchDelete = async () => {
    await confirmBatchDeleteAction(selectedIds, batchDeleteMutation.mutateAsync, clearSelection)
  }

  // 渲染单元格内容
  const renderCell = (record: SysConfig, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? formatDateTime(record.created) : '-'
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: SysConfig) => (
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

  return (
    <div className="h-full flex flex-col">
      {/* 搜索表单 */}
      <div className="mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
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
        <div className="flex items-center gap-2 mt-3">
          <Button onClick={openCreateDialog}>
            新增配置
          </Button>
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
          onSelectAll={selectAll}
          onSelectOne={selectOne}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
        />
      </div>

      {/* 分页 */}
      <div className="mt-4 flex-shrink-0">
        <Pagination
          current={Number((queryParams).pageNum) || 1}
          pageSize={Number((queryParams).pageSize) || 10}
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
        selectedCount={selectedCount}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {/* 表单对话框 - 仅在没有外部处理时显示 */}
      {!onEdit && !onAdd && (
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
            <DialogTitle>系统配置详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-muted-foreground">主键ID</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">模块</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.module || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">配置组</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.group || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">键</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.code || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">值</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.value || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">描述</label>
                  <p className="mt-1 text-sm text-foreground">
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
        getRecordName={(item: SysConfig) => {
          return `${item?.module}-${item?.code}` || `ID: ${item?.id}`
        }}
      />

      {/* 批量删除确认对话框 */}
      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedCount}
        onConfirm={confirmBatchDelete}
        loading={batchDeleteMutation.isPending}
      />
    </div>
  )
}