'use client'

import React, { useState } from 'react'
import { toast } from 'sonner'

import { useSysPositionTableData, useDeleteSysPosition, useBatchDeleteSysPositions } from './sysPosition.hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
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
import { useDictData } from '@/hooks/useDictData'
import { DictLabel } from '@/components/DictLabel'

import type { SysPosition } from './sysPosition.types'

interface SysPositionListPanelProps {
  onEdit?: (item: SysPosition) => void
  onDelete?: (item: SysPosition) => void
  onAdd?: () => void
}

export function SysPositionListPanel({ 
  onEdit, 
  onDelete,
}: SysPositionListPanelProps) {
  // 加载字典数据
  const { data: statusOptions } = useDictData('ENABLE_STATUS')

  // 构建搜索字段配置（动态加载字典选项）
  const searchFields: SearchField[] = React.useMemo(() => [
    {
      key: 'positionName',
      label: '职位名称',
      type: 'text',
      placeholder: '请输入职位名称',
    },
    {
      key: 'positionCode',
      label: '职位编码',
      type: 'text',
      placeholder: '请输入职位编码',
    },
    {
      key: 'status',
      label: '状态',
      type: 'select',
      placeholder: '请选择状态',
      options: statusOptions?.map(item => ({
        label: item.dictLabel,
        value: item.dictValue
      })) || [],
    },
  ], [statusOptions])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
    { key: 'id', label: '职位ID', visible: true, width: '80'},
    { key: 'positionName', label: '职位名称', visible: true, width: '150'},
    { key: 'positionCode', label: '职位编码', visible: true, width: '150'},
    { key: 'positionLevel', label: '职位级别', visible: true, width: '150'},
    { key: 'status', label: '状态', visible: true, width: '100'},
    { key: 'created', label: '创建时间', visible: true, width: '160'},
    { key: 'updated', label: '更新时间', visible: true, width: '160'},
  ]

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)


  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysPositionTableData(queryParams)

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
  const deleteMutation = useDeleteSysPosition()
  const batchDeleteMutation = useBatchDeleteSysPositions()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysPosition>()

  // 批量删除操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // CRUD 操作处理
  const openEditDialog = (record: SysPosition) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const handleDelete = async (record: SysPosition) => {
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
        console.error('删除职位表失败:', error)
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
  const renderCell = (record: SysPosition, columnKey: string) => {
    switch (columnKey) {
      case 'status':
        return (
          <DictLabel 
            dictCode="ENABLE_STATUS" 
            value={record.status}
            mode="badge"
            useTagColor={true}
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
  const renderActions = (record: SysPosition) => (
    <ActionMenu
      record={record}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )


  return (
    <div className="h-full flex flex-col overflow-hidden bg-white">

      {/* 搜索表单 */}
      <div className="px-2 pb-4 shrink-0" style={{ paddingTop: '8px' }}>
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

      {/* 数据表格容器 - 使用auto模式，无内部垂直滚动 */}
      <div className="flex-1 overflow-y-auto">
        <div className="px-2 pb-2">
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
            scrollMode="auto"
          />
          
          {/* 分页组件 */}
          <div className="mt-4">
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
        </div>
      </div>

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedCount}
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
        getRecordName={(item: SysPosition) => {
          return `ID: ${item?.id}`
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