'use client'

import React, { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { toast } from 'sonner'

import { useColumnConfigTableData, useCreateColumnConfig, useUpdateColumnConfig, useDeleteColumnConfig, useBatchDeleteColumnConfigs } from './tableConfig.hooks'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { SimpleDataTable, type SimpleTableColumn } from '@/modules/commons/components/SimpleDataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { DictSelect } from '@/modules/commons/components/DictSelect'

import { ColumnConfigForm } from './ColumnConfigForm'
import { FORM_TYPE_OPTIONS, QUERY_TYPE_OPTIONS, JAVA_TYPE_OPTIONS } from './tableConfig.constants'
import type { DevColumnConfig, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './tableConfig.types'

interface ColumnConfigSimpleListProps {
  tableConfigId: number
  onEdit?: (columnConfig: DevColumnConfig) => void
  onDelete?: (columnConfig: DevColumnConfig) => void
  onAdd?: () => void
}

// 完整的表格列配置 - 包含所有字段，默认可编辑
const defaultColumns: SimpleTableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'columnName', label: '数据库字段名', visible: true, width: '150px'},
  { key: 'columnType', label: '字段类型', visible: true, width: '120px'},
  { key: 'columnLength', label: '字段长度', visible: false, width: '100px'},
  { key: 'isNullable', label: '可为空', visible: false, width: '80px'},
  { key: 'columnDefault', label: '默认值', visible: false, width: '120px'},
  { key: 'columnComment', label: '字段注释', visible: true, width: '200px'},
  { key: 'isPrimaryKey', label: '主键', visible: true, width: '80px'},
  { key: 'javaFieldName', label: 'Java字段名', visible: true, width: '150px'},
  { key: 'javaType', label: 'Java类型', visible: true, width: '120px'},
  { key: 'isIgnored', label: '是否忽略', visible: true, width: '100px'},
  { key: 'fieldLabel', label: '显示名称', visible: true, width: '150px'},
  { key: 'fieldDescription', label: '字段描述', visible: false, width: '200px'},
  { key: 'sortOrder', label: '排序', visible: true, width: '80px'},
  { key: 'formType', label: '表单类型', visible: true, width: '120px'},
  { key: 'isRequired', label: '必填', visible: true, width: '80px'},
  { key: 'isReadonly', label: '只读', visible: false, width: '80px'},
  { key: 'minLength', label: '最小长度', visible: true, width: '100px'},
  { key: 'maxLength', label: '最大长度', visible: true, width: '100px'},
  { key: 'minValue', label: '最小值', visible: true, width: '100px'},
  { key: 'maxValue', label: '最大值', visible: true, width: '100px'},
  { key: 'regexPattern', label: '正则表达式', visible: false, width: '150px'},
  { key: 'validationMessage', label: '验证消息', visible: false, width: '150px'},
  { key: 'isQueryField', label: '查询字段', visible: true, width: '100px'},
  { key: 'queryType', label: '查询类型', visible: true, width: '120px'},
  { key: 'isListShow', label: '列表显示', visible: true, width: '100px'},
  { key: 'listWidth', label: '列表宽度', visible: false, width: '100px'},
  { key: 'isSortable', label: '可排序', visible: false, width: '80px'},
  { key: 'dictCode', label: '字典编码', visible: false, width: '120px'},
  { key: 'customOptions', label: '自定义选项', visible: false, width: '150px'},
  { key: 'optionsApiUrl', label: '选项API', visible: false, width: '150px'},
  { key: 'optionLabelField', label: '选项标签字段', visible: false, width: '120px'},
  { key: 'optionValueField', label: '选项值字段', visible: false, width: '120px'},
]

export function ColumnConfigSimpleList({ 
  tableConfigId,
  onEdit, 
  onDelete, 
  onAdd
}: ColumnConfigSimpleListProps) {
  // 构建查询参数 - 只查询指定表配置的字段，不分页
  const queryParams = {
    configId: tableConfigId,
  }

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useColumnConfigTableData(queryParams)

  // 从React Query结果中提取数据
  const data = queryResult?.data || []

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])
  
  // 编辑状态管理
  const [editingCells, setEditingCells] = useState<Record<string, any>>({})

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

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<DevColumnConfig>()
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

  // 内联编辑操作
  const handleCellEdit = (recordId: number, field: string, value: any) => {
    const cellKey = `${recordId}-${field}`
    setEditingCells(prev => ({
      ...prev,
      [cellKey]: value
    }))
  }

  const handleCellSave = async (record: DevColumnConfig, field: string) => {
    const cellKey = `${record.id}-${field}`
    const newValue = editingCells[cellKey]
    
    if (newValue === undefined) {
      return
    }
    
    if (newValue === record[field as keyof DevColumnConfig]) {
      setEditingCells(prev => {
        const { [cellKey]: _, ...rest } = prev
        return rest
      })
      return
    }

    try {
      const updateData: ColumnConfigUpdateDto = {
        ...record,
        [field]: newValue,
        version: record.version,
      }
      
      await updateMutation.mutateAsync(updateData)
      
      setEditingCells(prev => {
        const { [cellKey]: _, ...rest } = prev
        return rest
      })
      
      toast.success('更新成功')
    } catch (error) {
      setEditingCells(prev => {
        const { [cellKey]: _, ...rest } = prev
        return rest
      })
    }
  }

  const handleCellCancel = (recordId: number, field: string) => {
    const cellKey = `${recordId}-${field}`
    setEditingCells(prev => {
      const { [cellKey]: _, ...rest } = prev
      return rest
    })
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
        const createData = {
          ...data,
          configId: tableConfigId
        } as ColumnConfigCreateDto
        await createMutation.mutateAsync(createData)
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
    setBatchDeleteDialogOpen(true)
  }

  const confirmBatchDelete = async () => {
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  // 渲染可编辑单元格
  const renderEditableCell = (record: DevColumnConfig, columnKey: string) => {
    const cellKey = `${record.id}-${columnKey}`
    const isEditing = cellKey in editingCells
    const currentValue = isEditing ? editingCells[cellKey] : record[columnKey as keyof DevColumnConfig]

    // 不可编辑的字段
    const readOnlyFields = ['id', 'configId', 'columnName', 'columnType', 'columnLength', 'isNullable', 'columnDefault', 'columnComment', 'isPrimaryKey', 'javaFieldName']
    
    if (readOnlyFields.includes(columnKey)) {
      return renderCell(record, columnKey)
    }

    // 可编辑字段
    switch (columnKey) {
      case 'formType':
        return (
          <div className="flex items-center gap-1">
            <Select
              value={currentValue || ''}
              onValueChange={(value) => {
                handleCellEdit(record.id, columnKey, value)
              }}
            >
              <SelectTrigger className="h-8 text-xs w-24 border-green-300 focus:border-green-500 [&>svg]:hidden">
                <SelectValue placeholder="选择类型" />
              </SelectTrigger>
              <SelectContent>
                {FORM_TYPE_OPTIONS.map(option => (
                  <SelectItem key={option.value} value={option.value}>
                    {option.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            {isEditing && (
              <>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-green-600" onClick={() => handleCellSave(record, columnKey)}>
                  ✓
                </Button>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-red-600" onClick={() => handleCellCancel(record.id, columnKey)}>
                  ✕
                </Button>
              </>
            )}
          </div>
        )
      
      case 'javaType':
        return (
          <div className="flex items-center gap-1">
            <Select
              value={currentValue || ''}
              onValueChange={(value) => {
                handleCellEdit(record.id, columnKey, value)
              }}
            >
              <SelectTrigger className="h-8 text-xs w-28 border-green-300 focus:border-green-500 [&>svg]:hidden">
                <SelectValue placeholder="Java类型" />
              </SelectTrigger>
              <SelectContent>
                {JAVA_TYPE_OPTIONS.map(option => (
                  <SelectItem key={option.value} value={option.value}>
                    {option.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            {isEditing && (
              <>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-green-600" onClick={() => handleCellSave(record, columnKey)}>
                  ✓
                </Button>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-red-600" onClick={() => handleCellCancel(record.id, columnKey)}>
                  ✕
                </Button>
              </>
            )}
          </div>
        )
      
      case 'queryType':
        return (
          <div className="flex items-center gap-1">
            <Select
              value={currentValue || ''}
              onValueChange={(value) => {
                handleCellEdit(record.id, columnKey, value)
              }}
            >
              <SelectTrigger className="h-8 text-xs w-24 border-green-300 focus:border-green-500 [&>svg]:hidden">
                <SelectValue placeholder="查询类型" />
              </SelectTrigger>
              <SelectContent>
                {QUERY_TYPE_OPTIONS.map(option => (
                  <SelectItem key={option.value} value={option.value}>
                    {option.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            {isEditing && (
              <>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-green-600" onClick={() => handleCellSave(record, columnKey)}>
                  ✓
                </Button>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-red-600" onClick={() => handleCellCancel(record.id, columnKey)}>
                  ✕
                </Button>
              </>
            )}
          </div>
        )

      case 'isQueryField':
      case 'isRequired':
      case 'isReadonly':
      case 'isListShow':
      case 'isSortable':
      case 'isIgnored':
        return (
          <div className="flex items-center gap-1">
            <DictSelect
              dictCode="YES_NO"
              value={currentValue}
              onValueChange={(value) => {
                handleCellEdit(record.id, columnKey, Number(value))
              }}
              className="h-8 text-xs w-16 border-green-300 focus:border-green-500 [&>svg]:hidden"
            />
            {isEditing && (
              <>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-green-600" onClick={() => handleCellSave(record, columnKey)}>
                  ✓
                </Button>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-red-600" onClick={() => handleCellCancel(record.id, columnKey)}>
                  ✕
                </Button>
              </>
            )}
          </div>
        )

      case 'sortOrder':
      case 'minLength':
      case 'maxLength':
      case 'minValue':
      case 'maxValue':
      case 'listWidth':
        return (
          <div className="flex items-center gap-1">
            <Input
              type="number"
              value={currentValue || ''}
              onChange={(e) => {
                const value = e.target.value ? Number(e.target.value) : null
                handleCellEdit(record.id, columnKey, value)
              }}
              className="h-8 text-xs w-20 border-green-300 focus:border-green-500"
              placeholder="数字"
            />
            {isEditing && (
              <>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-green-600" onClick={() => handleCellSave(record, columnKey)}>
                  ✓
                </Button>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-red-600" onClick={() => handleCellCancel(record.id, columnKey)}>
                  ✕
                </Button>
              </>
            )}
          </div>
        )

      case 'fieldLabel':
      case 'fieldDescription':
        return (
          <div className="flex items-center gap-1">
            <Input
              value={currentValue || ''}
              onChange={(e) => handleCellEdit(record.id, columnKey, e.target.value)}
              className="h-8 text-xs w-32 border-green-300 focus:border-green-500"
              placeholder={`输入${defaultColumns.find(col => col.key === columnKey)?.label}`}
            />
            {isEditing && (
              <>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-green-600" onClick={() => handleCellSave(record, columnKey)}>
                  ✓
                </Button>
                <Button size="sm" variant="ghost" className="h-6 w-6 p-0 text-red-600" onClick={() => handleCellCancel(record.id, columnKey)}>
                  ✕
                </Button>
              </>
            )}
          </div>
        )

      default:
        return renderCell(record, columnKey)
    }
  }

  // 渲染单元格内容
  const renderCell = (record: DevColumnConfig, columnKey: string) => {
    switch (columnKey) {
      case 'isPrimaryKey':
      case 'isNullable':
      case 'isRequired':
      case 'isReadonly':
      case 'isQueryField':
      case 'isListShow':
      case 'isSortable':
      case 'isIgnored':
        return record[columnKey as keyof DevColumnConfig] === 1 ? '是' : '否'
      case 'formType':
        const formTypeOption = FORM_TYPE_OPTIONS.find(opt => opt.value === record.formType)
        return formTypeOption?.label || record.formType || '-'
      case 'queryType':
        const queryTypeOption = QUERY_TYPE_OPTIONS.find(opt => opt.value === record.queryType)
        return queryTypeOption?.label || record.queryType || '-'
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
    <div className="space-y-3">
      {/* 工具栏 */}
      <div className="flex items-center justify-between">
        <div className="text-sm text-gray-600">
          共 {data.length} 个字段配置 | 修改后点击 ✓ 保存，点击 ✕ 取消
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
        <SimpleDataTable
          data={data || []}
          columns={visibleColumns}
          loading={loading}
          error={error}
          selectedIds={selectedIds}
          onSelectAll={handleSelectAll}
          onSelectOne={handleSelectOne}
          getRowId={(record) => record.id}
          renderCell={renderEditableCell}
          renderActions={renderActions}
        />
      </div>

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {/* 表单对话框 */}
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

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevColumnConfig) => {
          return item?.columnName || `ID: ${item?.id}`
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