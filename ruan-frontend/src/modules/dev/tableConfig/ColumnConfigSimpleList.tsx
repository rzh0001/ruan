'use client'

import { useState } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { toast } from 'sonner'

import { useColumnConfigTableData, useCreateColumnConfig, useUpdateColumnConfig, useDeleteColumnConfig, useBatchDeleteColumnConfigs } from './tableConfig.hooks'
import { BatchActions } from '@/components/BatchActions'
import { SimpleDataTable, type SimpleTableColumn } from '@/components/SimpleDataTable'
import { ActionMenu } from '@/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'

import { ColumnConfigForm } from './ColumnConfigForm'
import { FORM_TYPE_OPTIONS, QUERY_TYPE_OPTIONS } from './tableConfig.constants'
import type { DevColumnConfig, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './tableConfig.types'

interface ColumnConfigSimpleListProps {
  tableConfigId: number
  onEdit?: (columnConfig: DevColumnConfig) => void
  onDelete?: (columnConfig: DevColumnConfig) => void
  onAdd?: () => void
  /** 表名，用于快速添加字典 */
  tableName?: string
}

const defaultColumns: SimpleTableColumn[] = [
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
  { key: 'queryType', label: '查询类型', visible: true, width: '120px'},
  { key: 'isListShow', label: '列表显示', visible: true, width: '100px'},
]

export function ColumnConfigSimpleList({ 
  tableConfigId,
  onEdit, 
  onDelete, 
  onAdd,
  tableName
}: ColumnConfigSimpleListProps) {
  const queryParams = { configId: tableConfigId }
  const { data: queryResult, isLoading: loading } = useColumnConfigTableData(queryParams)
  const data = queryResult?.data || []

  const [selectedIds, setSelectedIds] = useState<number[]>([])
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevColumnConfig | null>(null)
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  const createMutation = useCreateColumnConfig()
  const updateMutation = useUpdateColumnConfig()
  const deleteMutation = useDeleteColumnConfig()
  const batchDeleteMutation = useBatchDeleteColumnConfigs()
  const deleteDialog = useDeleteConfirmDialog<DevColumnConfig>()

  const selectAll = (checked: boolean) => {
    setSelectedIds(checked ? data.map(item => item.id) : [])
  }

  const selectOne = (id: number, checked: boolean) => {
    setSelectedIds(prev => 
      checked ? [...prev, id] : prev.filter(selectedId => selectedId !== id)
    )
  }

  const clearSelection = () => setSelectedIds([])

  const openEditDialog = (record: DevColumnConfig) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const handleFormSubmit = async (data: ColumnConfigCreateDto | ColumnConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as ColumnConfigUpdateDto)
      } else {
        await createMutation.mutateAsync({ ...data, configId: tableConfigId } as ColumnConfigCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
    } catch {
      // 错误已在 mutation 中处理
    }
  }

  const handleDelete = async (record: DevColumnConfig) => {
    if (onDelete) {
      onDelete(record)
    } else {
      deleteDialog.openDialog(record)
    }
  }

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

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    setBatchDeleteDialogOpen(true)
  }

  const confirmBatchDelete = async () => {
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
    } catch {
      // 错误已在 mutation 中处理
    }
  }

  const renderCell = (record: DevColumnConfig, columnKey: string) => {
    switch (columnKey) {
      case 'isPrimaryKey':
      case 'isRequired':
      case 'isQueryField':
      case 'isListShow':
        return record[columnKey as keyof DevColumnConfig] === 1 ? '是' : '否'
      case 'formType':
        const formTypeOption = FORM_TYPE_OPTIONS.find(opt => opt.value === record.formType)
        return formTypeOption?.label || record.formType || '-'
      case 'queryType':
        const queryTypeOption = QUERY_TYPE_OPTIONS.find(opt => opt.value === record.queryType)
        return queryTypeOption?.label || record.queryType || '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  const renderActions = (record: DevColumnConfig) => (
    <ActionMenu
      record={record}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <div className="text-sm text-muted-foreground">共 {data.length} 个字段配置</div>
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

      <SimpleDataTable
        data={data || []}
        columns={visibleColumns}
        loading={loading}
        selectedIds={selectedIds}
        onSelectAll={selectAll}
        onSelectOne={selectOne}
        getRowId={(record) => record.id}
        renderCell={renderCell}
        renderActions={renderActions}
      />

      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {!onEdit && !onAdd && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent className="min-w-[1000px] max-w-6xl max-h-[90vh] overflow-y-auto">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑字段配置' : '新增字段配置'}
              </DialogTitle>
            </DialogHeader>
            <ColumnConfigForm
              initialData={editingItem || undefined}
              defaultConfigId={tableConfigId}
              onSubmit={handleFormSubmit}
              onCancel={() => {
                setIsFormOpen(false)
                setEditingItem(null)
              }}
              loading={createMutation.isPending || updateMutation.isPending}
              tableName={tableName}
            />
          </DialogContent>
        </Dialog>
      )}

      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevColumnConfig) => item?.columnName || 'Unknown'}
      />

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