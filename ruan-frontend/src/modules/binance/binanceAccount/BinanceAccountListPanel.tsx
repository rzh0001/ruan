'use client'

import React, { useState } from 'react'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'

import { useBinanceAccountTableData, useCreateBinanceAccount, useUpdateBinanceAccount, useDeleteBinanceAccount, useBatchDeleteBinanceAccounts } from './binanceAccount.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { DictLabel } from '@/modules/commons/components/DictLabel'

import type { BinanceAccount, BinanceAccountQueryDto } from './binanceAccount.types'

interface BinanceAccountListPanelProps {
  onEdit?: (item: BinanceAccount) => void
  onDelete?: (item: BinanceAccount) => void
  onAdd?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'accountName',
    label: '账户名称',
    type: 'text',
    placeholder: '请输入账户名称',
  },
]

// 表格列配置 - 优化默认显示列，避免表格过宽
const defaultColumns: TableColumn[] = [
  { key: 'id', label: '主键', visible: true, width: '80'},
  { key: 'accountName', label: '账户名称', visible: true, width: '150'},
  { key: 'mobile', label: '绑定手机号', visible: true, width: '120'},
  { key: 'email', label: '绑定邮箱', visible: true, width: '150'},
  { key: 'apiKey', label: 'API Key', visible: false, width: '120'},
  { key: 'secretKey', label: 'Secret Key', visible: false, width: '120'},
  { key: 'isActive', label: '是否启用', visible: true, width: '100'},
  { key: 'created', label: '创建时间', visible: false, width: '140'},
  { key: 'updated', label: '更新时间', visible: false, width: '140'},
]

export function BinanceAccountListPanel({ 
  onEdit, 
  onDelete, 
  onAdd,
}: BinanceAccountListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)


  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useBinanceAccountTableData(queryParams as any)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 同步URL参数
  const handleParamsUpdate = (newParams: Record<string, any>) => {
    ;(updateParams as any)(newParams)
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

  // CRUD 操作
  const deleteMutation = useDeleteBinanceAccount()
  const batchDeleteMutation = useBatchDeleteBinanceAccounts()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<BinanceAccount>()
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
  const openCreateDialog = () => {
    if (onAdd) {
      onAdd()
    }
  }

  const openEditDialog = (record: BinanceAccount) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const handleDelete = async (record: BinanceAccount) => {
    if (onDelete) {
      onDelete(record)
    } else {
      // 打开删除确认对话框
      deleteDialog.openDialog(record)
    }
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

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    // 弹出批量删除确认对话框
    setBatchDeleteDialogOpen(true)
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
  const renderCell = (record: BinanceAccount, columnKey: string) => {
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
  const renderActions = (record: BinanceAccount) => (
    <ActionMenu
      record={record}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )


  return (
    <div className="h-full flex flex-col">

      {/* 搜索表单 */}
      <div className="mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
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

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: BinanceAccount) => {
          return item?.accountName || `ID: ${item?.id}`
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