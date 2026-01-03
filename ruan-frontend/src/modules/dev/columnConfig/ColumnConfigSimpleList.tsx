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

import { useColumnConfigTableData, useCreateColumnConfig, useUpdateColumnConfig, useDeleteColumnConfig, useBatchDeleteColumnConfigs } from './columnConfig.hooks'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'

import { ColumnConfigForm } from './ColumnConfigForm'
import type { DevColumnConfig, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './columnConfig.types'

interface ColumnConfigSimpleListProps {
  tableConfigId: number
  onEdit?: (columnConfig: DevColumnConfig) => void
  onDelete?: (columnConfig: DevColumnConfig) => void
  onAdd?: () => void
}

// 简化的表格列配置 - 只显示核心字段
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'columnName', label: '数据库字段名', visible: true, width: '150px'},
  { key: 'columnType', label: '字段类型', visible: true, width: '120px'},
  { key: 'columnComment', label: '字段注释', visible: true, width: '200px'},
  { key: 'isPrimaryKey', label: '主键', visible: true, width: '80px'},
  { key: 'javaFieldName', label: 'Java字段名', visible: true, width: '150px'},
  { key: 'javaType', label: 'Java类型', visible: true, width: '120px'},
  { key: 'fieldLabel', label: '显示名称', visible: true, width: '150px'},
  { key: 'formType', label: '表单类型', visible: true, width: '120px'},
  { key: 'isRequired', label: '必填', visible: true, width: '80px'},
  { key: 'isQueryField', label: '查询字段', visible: true, width: '100px'},
  { key: 'isListShow', label: '列表显示', visible: true, width: '100px'},
  { key: 'sortOrder', label: '排序', visible: true, width: '80px'},
]

// 创建专用的删除对话框
const ColumnConfigDeleteDialog = createDeleteDialog<DevColumnConfig>('default')

export function ColumnConfigSimpleList({ 
  tableConfigId,
  onEdit, 
  onDelete, 
  onAdd
}: ColumnConfigSimpleListProps) {
  // 构建查询参数 - 只查询指定表配置的字段，不分页
  const queryParams = {
    configId: tableConfigId,
    pageNum: 1,
    pageSize: 1000, // 设置一个大的页面大小来获取所有数据
  }

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useColumnConfigTableData(queryParams)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []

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

  const isAllSelected = data.length > 0 && selectedIds.length === data.length

  // CRUD 操作
  const createMutation = useCreateColumnConfig()
  const updateMutation = useUpdateColumnConfig()
  const deleteMutation = useDeleteColumnConfig()
  const batchDeleteMutation = useBatchDeleteColumnConfigs()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevColumnConfig | null>(null)

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{type: 'single', record: DevColumnConfig} | null>(null)
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<DevColumnConfig | null>(null)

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

  const openEditDialog = (record: DevColumnConfig) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: DevColumnConfig) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: ColumnConfigCreateDto | ColumnConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as ColumnConfigUpdateDto)
      } else {
        // 新增时自动设置表配置ID
        const createData = {
          ...data,
          configId: tableConfigId
        } as ColumnConfigCreateDto
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      // React Query 会自动刷新数据
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: DevColumnConfig) => {
    if (onDelete) {
      onDelete(record)
    } else {
      // 弹出删除确认对话框
      setDeleteTarget({ type: 'single', record })
      setDeleteDialogOpen(true)
    }
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteTarget?.record) {
      try {
        await deleteMutation.mutateAsync(deleteTarget.record.id)
        setDeleteDialogOpen(false)
        setDeleteTarget(null)
        // React Query 会自动刷新数据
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
      // React Query 会自动刷新数据
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  // 渲染单元格内容
  const renderCell = (record: DevColumnConfig, columnKey: string) => {
    switch (columnKey) {
      case 'isPrimaryKey':
        return record.isPrimaryKey === 1 ? '是' : '否'
      case 'isRequired':
        return record.isRequired === 1 ? '是' : '否'
      case 'isQueryField':
        return record.isQueryField === 1 ? '是' : '否'
      case 'isListShow':
        return record.isListShow === 1 ? '是' : '否'
      case 'created':
        return record.created ? new Date(record.created).toLocaleString() : '-'
      case 'updated':
        return record.updated ? new Date(record.updated).toLocaleString() : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: DevColumnConfig) => (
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
    <div className="space-y-4">
      {/* 工具栏 */}
      <div className="flex items-center justify-between">
        <div className="text-sm text-gray-600">
          共 {data.length} 个字段配置
        </div>
        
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
      <div>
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

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {/* 表单对话框 - 仅在没有外部处理时显示 */}
      {!onEdit && !onAdd && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑字段配置' : '新增字段配置'}
              </DialogTitle>
            </DialogHeader>
            
            <ColumnConfigForm
              initialData={editingItem || undefined}
              defaultConfigId={tableConfigId}
              onSubmit={handleFormSubmit}
              onCancel={handleFormCancel}
              loading={createMutation.isPending || updateMutation.isPending}
            />
          </DialogContent>
        </Dialog>
      )}

      {/* 详情查看对话框 */}
      <Dialog open={isDetailOpen} onOpenChange={setIsDetailOpen}>
        <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>字段配置详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">字段ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">数据库字段名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字段类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字段注释</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnComment || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">Java字段名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.javaFieldName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">Java类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.javaType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">显示名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.fieldLabel || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">表单类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.formType || '-'}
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
      <ColumnConfigDeleteDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        target={deleteTarget}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevColumnConfig) => {
          return item?.columnName || `ID: ${item?.id}`
        }}
      />

      {/* 批量删除确认对话框 */}
      <Dialog open={batchDeleteDialogOpen} onOpenChange={setBatchDeleteDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>确认批量删除</DialogTitle>
          </DialogHeader>
          <div className="py-4">
            <p className="text-sm text-gray-600">
              确定要删除选中的 {selectedIds.length} 个字段配置吗？此操作无法撤销。
            </p>
          </div>
          <div className="flex justify-end gap-2">
            <Button
              variant="outline"
              onClick={() => setBatchDeleteDialogOpen(false)}
              disabled={batchDeleteMutation.isPending}
            >
              取消
            </Button>
            <Button
              variant="destructive"
              onClick={confirmBatchDelete}
              disabled={batchDeleteMutation.isPending}
            >
              {batchDeleteMutation.isPending ? '删除中...' : '确定删除'}
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}