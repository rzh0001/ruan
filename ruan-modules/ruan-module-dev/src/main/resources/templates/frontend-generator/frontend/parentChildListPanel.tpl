'use client'

import React, { useState } from 'react'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'
import { useRouter } from 'next/navigation'

import { use#(className)TableData, useDelete#(className), useBatchDelete#(className)s } from './#(entityName).hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
import { DataTable, type TableColumn } from '@/components/DataTable'
import { ActionMenu } from '@/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { DictLabel } from '@/components/DictLabel'

import type { #(className) } from './#(entityName).types'

interface #(className)ListPanelProps {
  onEdit?: (item: #(className)) => void
  onDelete?: (item: #(className)) => void
  onAdd?: () => void
}

export function #(className)ListPanel({ 
  onEdit, 
  onDelete, 
  onAdd,
}: #(className)ListPanelProps) {
  const router = useRouter()
  
  // 构建搜索字段配置
  const searchFields: SearchField[] = React.useMemo(() => [
#for(field : searchFields)
#if(field.searchType == "text")
    {
      key: '#(field.javaField)',
      label: '#(field.fieldLabel)',
      type: 'text',
      placeholder: '请输入#(field.fieldLabel)',
    },
#elseif(field.searchType == "select" && field.dictCode)
    {
      key: '#(field.javaField)',
      label: '#(field.fieldLabel)',
      type: 'dict-select',
      dictCode: '#(field.dictCode)',
      placeholder: '请选择#(field.fieldLabel)',
    },
#elseif(field.searchType == "date")
    {
      key: '#(field.javaField)',
      label: '#(field.fieldLabel)',
      type: 'date',
      placeholder: '请选择#(field.fieldLabel)',
    },
#elseif(field.searchType == "daterange")
    {
      key: '#(field.javaField)',
      label: '#(field.fieldLabel)',
      type: 'date-range',
      placeholder: '请选择#(field.fieldLabel)',
    },
#end
#end
  ], [])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
#for(field : listFields)
    { key: '#(field.javaField)', label: '#(field.fieldLabel)', visible: true, width: '#(field.columnWidth || "120")'},
#end
  ]

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = use#(className)TableData(queryParams as any)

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
  const deleteMutation = useDelete#(className)()
  const batchDeleteMutation = useBatchDelete#(className)s()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<#(className)>()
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
  const openEditDialog = (record: #(className)) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const handleDelete = async (record: #(className)) => {
    if (onDelete) {
      onDelete(record)
    } else {
      // 打开删除确认对话框
      deleteDialog.openDialog(record)
    }
  }

  // 维护数据按钮处理
  const handleManageData = (record: #(className)) => {
    // 跳转到子表数据维护页面
    router.push(`/dashboard/system/#(childTable.replace('sys_', ''))Data?#(childRelationField)=${record.#(parentRelationJavaField)}`)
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
  const renderCell = (record: #(className), columnKey: string) => {
    switch (columnKey) {
#for(field : listFields)
#if(field.dictCode)
      case '#(field.javaField)':
        return <DictLabel dictCode="#(field.dictCode)" value={record.#(field.javaField)} />
#elseif(field.javaType == "LocalDateTime" || field.javaType == "Date")
      case '#(field.javaField)':
        return record.#(field.javaField) ? new Date(record.#(field.javaField)).toLocaleString() : '-'
#elseif(field.javaType == "LocalDate")
      case '#(field.javaField)':
        return record.#(field.javaField) ? new Date(record.#(field.javaField)).toLocaleDateString() : '-'
#end
#end
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: #(className)) => (
    <div className="flex items-center gap-2">
      <Button
        variant="outline"
        size="sm"
        onClick={() => handleManageData(record)}
        className="text-blue-600 hover:text-blue-700"
      >
        维护数据
      </Button>
      <ActionMenu
        record={record}
        onEdit={() => openEditDialog(record)}
        onDelete={() => handleDelete(record)}
      />
    </div>
  )

  return (
    <div className="h-full flex flex-col overflow-hidden bg-white">

      {/* 搜索表单 */}
      <div className="px-2 pb-4 shrink-0" style={{ paddingTop: '8px' }}>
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
        </div>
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
        getRecordName={(item: #(className)) => {
          return `ID: ${item?.id}`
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