'use client'

import React, { useState } from 'react'
import { Button } from '@/components/ui/button'

import { useSysDictDataTableData, useDeleteSysDictData, useBatchDeleteSysDictDatas } from './sysDictData.hooks'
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
import { useForceRefresh } from '@/hooks/useForceRefresh'
import { useParamsUpdate } from '@/hooks/useParamsUpdate'
import { useSelection } from '@/hooks/useSelection'
import { useTableActions } from '@/hooks/useTableActions'
import { useQuery } from '@tanstack/react-query'
import { sysDictApi } from '@/modules/system/sysDict/sysDict.api'

import type { SysDictData } from './sysDictData.types'

interface SysDictDataListPanelProps {
  selectedDictCode?: string | null
  onEdit?: (item: SysDictData) => void
  onDelete?: (item: SysDictData) => void
  onAdd?: () => void
  onClearSelection?: () => void
  /** 是否显示过滤状态提示条（在独立页面中可隐藏，因为上下文已清晰） */
  showFilterBanner?: boolean
}

export function SysDictDataListPanel({ 
  selectedDictCode, 
  onEdit, 
  onDelete,
  onAdd,
  onClearSelection,
  showFilterBanner = true,
}: SysDictDataListPanelProps) {
  // 构建搜索字段配置
  const searchFields: SearchField[] = React.useMemo(() => [
    {
      key: 'dictLabel',
      label: '数据标签',
      type: 'text',
      placeholder: '请输入数据标签',
    },
  ], [])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
    { key: 'id', label: '字典数据ID', visible: true, width: '80'},
    { key: 'dictCode', label: '字典标识', visible: true, width: '150'},
    { key: 'dictLabel', label: '数据标签', visible: true, width: '150'},
    { key: 'dictValue', label: '数据键值', visible: true, width: '150'},
    { key: 'parentId', label: '上级节点', visible: true, width: '150'},
    { key: 'sortOrder', label: '显示顺序', visible: true, width: '150'},
    { key: 'tagColor', label: '标签颜色', visible: true, width: '150'},
    { key: 'created', label: '创建时间', visible: true, width: '160'},
    { key: 'updated', label: '更新时间', visible: true, width: '160'},
  ]

  // 强制刷新机制
  const { trigger: forceRefreshTrigger, forceRefresh } = useForceRefresh()

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  
  // 参数更新处理
  const { handleParamsUpdate, handleSystemParamsUpdate } = useParamsUpdate(updateParams, forceRefresh)

  // 获取选中字典的名称（用于显示过滤状态）
  const { data: selectedDict } = useQuery({
    queryKey: ['sysDict', 'byCode', selectedDictCode],
    queryFn: async () => {
      if (!selectedDictCode) return null
      const res = await sysDictApi.getList({ dictCode: selectedDictCode, pageNum: 1, pageSize: 1 })
      return res.data?.records?.[0] || null
    },
    enabled: !!selectedDictCode,
  })

  // 当 selectedDictCode 变化时，更新查询参数
  React.useEffect(() => {
    if (selectedDictCode) {
      handleSystemParamsUpdate({ pageNum: 1, dictCode: selectedDictCode })
    } else {
      handleSystemParamsUpdate({ pageNum: 1, dictCode: undefined })
    }
  }, [selectedDictCode])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysDictDataTableData(queryParams, forceRefreshTrigger)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    selectedCount
  } = useSelection(data)

  // 表格操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete,
    confirmBatchDelete
  } = useTableActions()

  // CRUD 操作
  const deleteMutation = useDeleteSysDictData()
  const batchDeleteMutation = useBatchDeleteSysDictDatas()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysDictData>()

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
  const openEditDialog = (record: SysDictData) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const openCreateDialog = () => {
    if (onAdd) {
      onAdd()
    }
  }

  const handleDelete = async (record: SysDictData) => {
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
      } catch {
        // 错误已在 mutation 中处理
      }
    }
  }

  const handleBatchDeleteAction = async () => {
    handleBatchDelete(selectedIds)
  }

  // 确认批量删除
  const confirmBatchDeleteAction = async () => {
    await confirmBatchDelete(selectedIds, batchDeleteMutation.mutateAsync, clearSelection)
  }

  // 渲染单元格内容
  const renderCell = (record: SysDictData, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? formatDateTime(record.created) : '-'
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      case 'tagColor':
        return record.tagColor ? (
          <div className="flex items-center gap-2">
            <span
              className="inline-block w-4 h-4 rounded-full border border-border shrink-0"
              style={{ backgroundColor: record.tagColor }}
            />
            <span className="text-muted-foreground">{record.tagColor}</span>
          </div>
        ) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: SysDictData) => (
    <ActionMenu
      record={record}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )

  // 获取当前选中字典的名称（用于显示过滤状态）
  const getSelectedDictName = () => {
    if (!selectedDictCode) return null
    return selectedDict ? `${selectedDict.dictName}（${selectedDict.dictCode}）` : selectedDictCode
  }

  return (
    <div className="h-full flex flex-col overflow-hidden bg-card">
      {/* 过滤状态提示 */}
      {showFilterBanner && selectedDictCode && (
        <div className="px-2 pt-2 shrink-0">
          <div className="bg-primary/5 border border-primary/20 p-3 mb-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-sm font-medium text-primary">
                  当前查看：{getSelectedDictName()}
                </span>
              </div>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => {
                  handleSystemParamsUpdate({ pageNum: 1, dictCode: undefined })
                  onClearSelection?.()
                }}
                className="text-primary hover:text-primary/80"
              >
                显示所有数据
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 搜索表单 */}
      <div className="px-2 pb-4 shrink-0" style={{ paddingTop: selectedDictCode ? '0' : '8px' }}>
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
              ...(selectedDictCode && { dictCode: selectedDictCode })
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
            onSelectAll={handleSelectAll}
            onSelectOne={handleSelectOne}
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
        onBatchDelete={handleBatchDeleteAction}
        onClearSelection={clearSelection}
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDictData) => {
          return `ID: ${item?.id}`
        }}
      />

      {/* 批量删除确认对话框 */}
      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedCount}
        onConfirm={confirmBatchDeleteAction}
        loading={batchDeleteMutation.isPending}
      />
    </div>
  )
}