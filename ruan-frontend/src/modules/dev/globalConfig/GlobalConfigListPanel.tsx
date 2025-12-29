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

import { useGlobalConfigTableData, useCreateGlobalConfig, useUpdateGlobalConfig, useDeleteGlobalConfig, useBatchDeleteGlobalConfigs } from './globalConfig.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { GlobalConfigForm } from './GlobalConfigForm'
import type { DevGlobalConfig, GlobalConfigQueryDto, GlobalConfigCreateDto, GlobalConfigUpdateDto } from './globalConfig.types'

interface GlobalConfigListPanelProps {
  selectedGlobalConfigId?: number | null
  onEdit?: (globalConfig: DevGlobalConfig) => void
  onDelete?: (globalConfig: DevGlobalConfig) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'defaultAuthor',
    label: '默认作者',
    type: 'text',
    placeholder: '请输入默认作者',
  },
  {
    key: 'defaultVersion',
    label: '默认版本',
    type: 'text',
    placeholder: '请输入默认版本',
  },
  {
    key: 'backendBasePackage',
    label: '后端基础包名',
    type: 'text',
    placeholder: '请输入后端基础包名',
  },
  {
    key: 'backendBaseEntity',
    label: '后端基础实体类',
    type: 'text',
    placeholder: '请输入后端基础实体类',
  },
  {
    key: 'backendBaseController',
    label: '后端基础控制器类',
    type: 'text',
    placeholder: '请输入后端基础控制器类',
  },
  {
    key: 'backendBaseService',
    label: '后端基础服务类',
    type: 'text',
    placeholder: '请输入后端基础服务类',
  },
  {
    key: 'backendEnable',
    label: '启用后端代码生成',
    type: 'text',
    placeholder: '请输入启用后端代码生成',
  },
  {
    key: 'backendUseLombok',
    label: '后端使用Lombok',
    type: 'text',
    placeholder: '请输入后端使用Lombok',
  },
  {
    key: 'backendUseSwagger',
    label: '后端使用Swagger注解',
    type: 'text',
    placeholder: '请输入后端使用Swagger注解',
  },
  {
    key: 'backendUseValidation',
    label: '后端使用验证注解',
    type: 'text',
    placeholder: '请输入后端使用验证注解',
  },
  {
    key: 'backendUseRecordDto',
    label: '后端使用Record作为DTO（而非传统Class）',
    type: 'text',
    placeholder: '请输入后端使用Record作为DTO（而非传统Class）',
  },
  {
    key: 'backendModulesPath',
    label: '后端模块输出路径',
    type: 'text',
    placeholder: '请输入后端模块输出路径',
  },
  {
    key: 'frontendEnable',
    label: '启用前端代码生成',
    type: 'text',
    placeholder: '请输入启用前端代码生成',
  },
  {
    key: 'frontendModulesPath',
    label: '前端模块输出路径',
    type: 'text',
    placeholder: '请输入前端模块输出路径',
  },
  {
    key: 'frontendExcludeColumns',
    label: '前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）',
    type: 'text',
    placeholder: '请输入前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'defaultAuthor', label: '默认作者', visible: true, width: ''},
  { key: 'defaultVersion', label: '默认版本', visible: true, width: ''},
  { key: 'backendBasePackage', label: '后端基础包名', visible: true, width: ''},
  { key: 'backendBaseEntity', label: '后端基础实体类', visible: true, width: ''},
  { key: 'backendBaseController', label: '后端基础控制器类', visible: true, width: ''},
  { key: 'backendBaseService', label: '后端基础服务类', visible: true, width: ''},
  { key: 'backendEnable', label: '启用后端代码生成', visible: true, width: ''},
  { key: 'backendUseLombok', label: '后端使用Lombok', visible: true, width: ''},
  { key: 'backendUseSwagger', label: '后端使用Swagger注解', visible: true, width: ''},
  { key: 'backendUseValidation', label: '后端使用验证注解', visible: true, width: ''},
  { key: 'backendUseRecordDto', label: '后端使用Record作为DTO（而非传统Class）', visible: true, width: ''},
  { key: 'backendModulesPath', label: '后端模块输出路径', visible: true, width: ''},
  { key: 'frontendEnable', label: '启用前端代码生成', visible: true, width: ''},
  { key: 'frontendModulesPath', label: '前端模块输出路径', visible: true, width: ''},
  { key: 'frontendExcludeColumns', label: '前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）', visible: true, width: ''},
]

// 创建专用的删除对话框
const GlobalConfigDeleteDialog = createDeleteDialog<DevGlobalConfig>('default')

export function GlobalConfigListPanel({ 
  selectedGlobalConfigId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: GlobalConfigListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedGlobalConfigId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedGlobalConfigId || undefined,
      })
    }
  }, [selectedGlobalConfigId])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useGlobalConfigTableData(queryParams as any)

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
  const createMutation = useCreateGlobalConfig()
  const updateMutation = useUpdateGlobalConfig()
  const deleteMutation = useDeleteGlobalConfig()
  const batchDeleteMutation = useBatchDeleteGlobalConfigs()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevGlobalConfig | null>(null)

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{type: 'single', record: DevGlobalConfig} | null>(null)
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<DevGlobalConfig | null>(null)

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

  const openEditDialog = (record: DevGlobalConfig) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: DevGlobalConfig) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: GlobalConfigCreateDto | GlobalConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as GlobalConfigUpdateDto)
      } else {
        await createMutation.mutateAsync(data as GlobalConfigCreateDto)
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

  const handleDelete = async (record: DevGlobalConfig) => {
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

  // 获取父开发工具全局配置名称
  const getParentGlobalConfigName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级开发工具全局配置'
    if (!data) return '-'
    
    const parent = data.find((item: DevGlobalConfig) => item.id === parentId)
    return parent ? parent.name : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: DevGlobalConfig, columnKey: string) => {
    switch (columnKey) {
      case 'status':
        return (
          <StatusBadge 
            status={record.status || 0} 
            options={commonStatusOptions.enableDisable}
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
  const renderActions = (record: DevGlobalConfig) => (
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

  // 获取当前选中开发工具全局配置的名称（用于显示过滤状态）
  const getSelectedGlobalConfigName = () => {
    if (!selectedGlobalConfigId || !data) return null
    
    const selectedGlobalConfig = data.find((item: DevGlobalConfig) => item.id === selectedGlobalConfigId)
    return selectedGlobalConfig ? selectedGlobalConfig.name : `开发工具全局配置ID: ${selectedGlobalConfigId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedGlobalConfigId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedGlobalConfigName()} 下的子开发工具全局配置
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有开发工具全局配置
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有开发工具全局配置
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的开发工具全局配置）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedGlobalConfigId && { parentId: selectedGlobalConfigId })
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

      {/* 表单对话框 - 仅在没有外部处理时显示 */}
      {!onEdit && !onAdd && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent className="max-w-2xl">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑开发工具全局配置' : '新增开发工具全局配置'}
              </DialogTitle>
            </DialogHeader>
            
            <GlobalConfigForm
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
            <DialogTitle>开发工具全局配置详情</DialogTitle>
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
                  <label className="text-sm font-medium text-gray-500">默认作者</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.defaultAuthor || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">默认版本</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.defaultVersion || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端基础包名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendBasePackage || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端基础实体类</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendBaseEntity || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端基础控制器类</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendBaseController || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端基础服务类</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendBaseService || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">启用后端代码生成</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendEnable || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端使用Lombok</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendUseLombok || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端使用Swagger注解</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendUseSwagger || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端使用验证注解</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendUseValidation || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端使用Record作为DTO（而非传统Class）</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendUseRecordDto || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端模块输出路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendModulesPath || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">启用前端代码生成</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.frontendEnable || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">前端模块输出路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.frontendModulesPath || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.frontendExcludeColumns || '-'}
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
      <GlobalConfigDeleteDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        target={deleteTarget}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevGlobalConfig) => {
          return `ID: ${item?.id}` // 如果没有找到名称字段，使用ID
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
              确定要删除选中的 {selectedIds.length} 个开发工具全局配置吗？此操作无法撤销。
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