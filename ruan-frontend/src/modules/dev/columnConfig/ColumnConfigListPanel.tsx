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
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { ColumnConfigForm } from './ColumnConfigForm'
import type { DevColumnConfig, ColumnConfigQueryDto, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './columnConfig.types'

interface ColumnConfigListPanelProps {
  selectedColumnConfigId?: number | null
  onEdit?: (columnConfig: DevColumnConfig) => void
  onDelete?: (columnConfig: DevColumnConfig) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'configId',
    label: '配置ID',
    type: 'text',
    placeholder: '请输入配置ID',
  },
  {
    key: 'columnName',
    label: '数据库字段名',
    type: 'text',
    placeholder: '请输入数据库字段名',
  },
  {
    key: 'columnType',
    label: '数据库字段类型',
    type: 'text',
    placeholder: '请输入数据库字段类型',
  },
  {
    key: 'columnLength',
    label: '字段长度',
    type: 'text',
    placeholder: '请输入字段长度',
  },
  {
    key: 'isNullable',
    label: '是否可为空',
    type: 'text',
    placeholder: '请输入是否可为空',
  },
  {
    key: 'columnDefault',
    label: '默认值',
    type: 'text',
    placeholder: '请输入默认值',
  },
  {
    key: 'columnComment',
    label: '字段注释',
    type: 'text',
    placeholder: '请输入字段注释',
  },
  {
    key: 'isPrimaryKey',
    label: '是否主键',
    type: 'text',
    placeholder: '请输入是否主键',
  },
  {
    key: 'javaFieldName',
    label: 'Java字段名',
    type: 'text',
    placeholder: '请输入Java字段名',
  },
  {
    key: 'javaType',
    label: 'Java类型',
    type: 'text',
    placeholder: '请输入Java类型',
  },
  {
    key: 'fieldLabel',
    label: '字段显示名称',
    type: 'text',
    placeholder: '请输入字段显示名称',
  },
  {
    key: 'fieldDescription',
    label: '字段描述',
    type: 'text',
    placeholder: '请输入字段描述',
  },
  {
    key: 'sortOrder',
    label: '排序',
    type: 'text',
    placeholder: '请输入排序',
  },
  {
    key: 'formType',
    label: '表单类型',
    type: 'text',
    placeholder: '请输入表单类型',
  },
  {
    key: 'isRequired',
    label: '是否必填',
    type: 'text',
    placeholder: '请输入是否必填',
  },
  {
    key: 'isReadonly',
    label: '是否只读',
    type: 'text',
    placeholder: '请输入是否只读',
  },
  {
    key: 'placeholder',
    label: '占位符',
    type: 'text',
    placeholder: '请输入占位符',
  },
  {
    key: 'minLength',
    label: '最小长度',
    type: 'text',
    placeholder: '请输入最小长度',
  },
  {
    key: 'maxLength',
    label: '最大长度',
    type: 'text',
    placeholder: '请输入最大长度',
  },
  {
    key: 'minValue',
    label: '最小值',
    type: 'text',
    placeholder: '请输入最小值',
  },
  {
    key: 'maxValue',
    label: '最大值',
    type: 'text',
    placeholder: '请输入最大值',
  },
  {
    key: 'regexPattern',
    label: '正则表达式',
    type: 'text',
    placeholder: '请输入正则表达式',
  },
  {
    key: 'validationMessage',
    label: '验证失败消息',
    type: 'text',
    placeholder: '请输入验证失败消息',
  },
  {
    key: 'isQueryField',
    label: '是否查询字段',
    type: 'text',
    placeholder: '请输入是否查询字段',
  },
  {
    key: 'queryType',
    label: '查询类型',
    type: 'text',
    placeholder: '请输入查询类型',
  },
  {
    key: 'isListShow',
    label: '是否在列表显示',
    type: 'text',
    placeholder: '请输入是否在列表显示',
  },
  {
    key: 'listWidth',
    label: '列表列宽度',
    type: 'text',
    placeholder: '请输入列表列宽度',
  },
  {
    key: 'isSortable',
    label: '是否可排序',
    type: 'text',
    placeholder: '请输入是否可排序',
  },
  {
    key: 'dictCode',
    label: '数据字典编码',
    type: 'text',
    placeholder: '请输入数据字典编码',
  },
  {
    key: 'customOptions',
    label: '自定义选项JSON',
    type: 'text',
    placeholder: '请输入自定义选项JSON',
  },
  {
    key: 'optionsApiUrl',
    label: '选项数据API地址',
    type: 'text',
    placeholder: '请输入选项数据API地址',
  },
  {
    key: 'optionLabelField',
    label: '选项标签字段',
    type: 'text',
    placeholder: '请输入选项标签字段',
  },
  {
    key: 'optionValueField',
    label: '选项值字段',
    type: 'text',
    placeholder: '请输入选项值字段',
  },
  {
    key: 'isIgnored',
    label: '是否忽略',
    type: 'select',
    placeholder: '请选择是否忽略',
    options: [
      { label: '否', value: 0 },
      { label: '是', value: 1 }
    ]
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'configId', label: '配置ID', visible: true, width: ''},
  { key: 'columnName', label: '数据库字段名', visible: true, width: ''},
  { key: 'columnType', label: '数据库字段类型', visible: true, width: ''},
  { key: 'columnLength', label: '字段长度', visible: true, width: ''},
  { key: 'isNullable', label: '是否可为空', visible: true, width: ''},
  { key: 'columnDefault', label: '默认值', visible: true, width: ''},
  { key: 'columnComment', label: '字段注释', visible: true, width: ''},
  { key: 'isPrimaryKey', label: '是否主键', visible: true, width: ''},
  { key: 'javaFieldName', label: 'Java字段名', visible: true, width: ''},
  { key: 'javaType', label: 'Java类型', visible: true, width: ''},
  { key: 'fieldLabel', label: '字段显示名称', visible: true, width: ''},
  { key: 'fieldDescription', label: '字段描述', visible: true, width: ''},
  { key: 'sortOrder', label: '排序', visible: true, width: ''},
  { key: 'formType', label: '表单类型', visible: true, width: ''},
  { key: 'isRequired', label: '是否必填', visible: true, width: ''},
  { key: 'isReadonly', label: '是否只读', visible: true, width: ''},
  { key: 'placeholder', label: '占位符', visible: true, width: ''},
  { key: 'minLength', label: '最小长度', visible: true, width: ''},
  { key: 'maxLength', label: '最大长度', visible: true, width: ''},
  { key: 'minValue', label: '最小值', visible: true, width: ''},
  { key: 'maxValue', label: '最大值', visible: true, width: ''},
  { key: 'regexPattern', label: '正则表达式', visible: true, width: ''},
  { key: 'validationMessage', label: '验证失败消息', visible: true, width: ''},
  { key: 'isQueryField', label: '是否查询字段', visible: true, width: ''},
  { key: 'queryType', label: '查询类型', visible: true, width: ''},
  { key: 'isListShow', label: '是否在列表显示', visible: true, width: ''},
  { key: 'listWidth', label: '列表列宽度', visible: true, width: ''},
  { key: 'isSortable', label: '是否可排序', visible: true, width: ''},
  { key: 'dictCode', label: '数据字典编码', visible: true, width: ''},
  { key: 'customOptions', label: '自定义选项JSON', visible: true, width: ''},
  { key: 'optionsApiUrl', label: '选项数据API地址', visible: true, width: ''},
  { key: 'optionLabelField', label: '选项标签字段', visible: true, width: ''},
  { key: 'optionValueField', label: '选项值字段', visible: true, width: ''},
  { key: 'isIgnored', label: '是否忽略', visible: true, width: ''},
]

// 创建专用的删除对话框
const ColumnConfigDeleteDialog = createDeleteDialog<DevColumnConfig>('default')

export function ColumnConfigListPanel({ 
  selectedColumnConfigId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: ColumnConfigListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedColumnConfigId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedColumnConfigId || undefined,
      })
    }
  }, [selectedColumnConfigId])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useColumnConfigTableData(queryParams as any)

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
        await createMutation.mutateAsync(data as ColumnConfigCreateDto)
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

  // 获取父开发工具字段配置名称
  const getParentColumnConfigName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级开发工具字段配置'
    if (!data) return '-'
    
    const parent = data.find((item: DevColumnConfig) => item.id === parentId)
    return parent ? parent.fieldLabel : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: DevColumnConfig, columnKey: string) => {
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

  // 获取当前选中开发工具字段配置的名称（用于显示过滤状态）
  const getSelectedColumnConfigName = () => {
    if (!selectedColumnConfigId || !data) return null
    
    const selectedColumnConfig = data.find((item: DevColumnConfig) => item.id === selectedColumnConfigId)
    return selectedColumnConfig ? selectedColumnConfig.fieldLabel : `开发工具字段配置ID: ${selectedColumnConfigId}`
  }

  return (
    <div className="space-y-6">
      {/* 过滤状态提示 */}
      {selectedColumnConfigId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedColumnConfigName()} 下的子开发工具字段配置
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有开发工具字段配置
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有开发工具字段配置
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的开发工具字段配置）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedColumnConfigId && { parentId: selectedColumnConfigId })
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

      {/* 分页 */}
      <div>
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
                {editingItem ? '编辑开发工具字段配置' : '新增开发工具字段配置'}
              </DialogTitle>
            </DialogHeader>
            
            <ColumnConfigForm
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
            <DialogTitle>开发工具字段配置详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">主键ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">配置ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.configId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">数据库字段名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">数据库字段类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字段长度</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnLength || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否可为空</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isNullable || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">默认值</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnDefault || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字段注释</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.columnComment || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否主键</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isPrimaryKey || '-'}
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
                  <label className="text-sm font-medium text-gray-500">字段显示名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.fieldLabel || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字段描述</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.fieldDescription || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">排序</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.sortOrder || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">表单类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.formType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否必填</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isRequired || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否只读</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isReadonly || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">占位符</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.placeholder || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">最小长度</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.minLength || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">最大长度</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.maxLength || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">最小值</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.minValue || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">最大值</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.maxValue || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">正则表达式</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.regexPattern || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">验证失败消息</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.validationMessage || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否查询字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isQueryField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">查询类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.queryType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否在列表显示</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isListShow || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">列表列宽度</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.listWidth || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否可排序</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isSortable || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">数据字典编码</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">自定义选项JSON</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.customOptions || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">选项数据API地址</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.optionsApiUrl || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">选项标签字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.optionLabelField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">选项值字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.optionValueField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否忽略</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isIgnored === 1 ? '是' : detailItem.isIgnored === 0 ? '否' : '-'}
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
              确定要删除选中的 {selectedIds.length} 个开发工具字段配置吗？此操作无法撤销。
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