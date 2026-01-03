'use client'

import React, { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  LargeDialog,
  LargeDialogContent,
  LargeDialogHeader,
  LargeDialogTitle,
} from '@/components/ui/large-dialog'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'
import { Settings, Code } from 'lucide-react'

import { useTableConfigTableData, useCreateTableConfig, useUpdateTableConfig, useDeleteTableConfig, useBatchDeleteTableConfigs } from './tableConfig.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { CodeGeneratorConfigDialog } from '@/modules/dev/codeGenerator/CodeGeneratorConfigDialog'

import { TableConfigForm } from './TableConfigForm'
import type { DevTableConfig, TableConfigQueryDto, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'

interface TableConfigListPanelProps {
  selectedTableConfigId?: number | null
  onEdit?: (tableConfig: DevTableConfig) => void
  onDelete?: (tableConfig: DevTableConfig) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'tableName',
    label: '表名',
    type: 'text',
    placeholder: '请输入表名',
  },
  {
    key: 'tableComment',
    label: '表注释',
    type: 'text',
    placeholder: '请输入表注释',
  },
  {
    key: 'moduleName',
    label: '模块名称',
    type: 'text',
    placeholder: '请输入模块名称',
  },
  {
    key: 'packageName',
    label: '包名',
    type: 'text',
    placeholder: '请输入包名',
  },
  {
    key: 'className',
    label: '类名',
    type: 'text',
    placeholder: '请输入类名',
  },
  {
    key: 'functionName',
    label: '功能名称',
    type: 'text',
    placeholder: '请输入功能名称',
  },
  {
    key: 'author',
    label: '作者',
    type: 'text',
    placeholder: '请输入作者',
  },
  {
    key: 'genEntity',
    label: '是否生成实体类',
    type: 'text',
    placeholder: '请输入是否生成实体类',
  },
  {
    key: 'genController',
    label: '是否生成控制器',
    type: 'text',
    placeholder: '请输入是否生成控制器',
  },
  {
    key: 'genService',
    label: '是否生成服务层',
    type: 'text',
    placeholder: '请输入是否生成服务层',
  },
  {
    key: 'genMapper',
    label: '是否生成Mapper',
    type: 'text',
    placeholder: '请输入是否生成Mapper',
  },
  {
    key: 'genDto',
    label: '是否生成DTO',
    type: 'text',
    placeholder: '请输入是否生成DTO',
  },
  {
    key: 'genVo',
    label: '是否生成VO',
    type: 'text',
    placeholder: '请输入是否生成VO',
  },
  {
    key: 'genFrontend',
    label: '是否生成前端代码',
    type: 'text',
    placeholder: '请输入是否生成前端代码',
  },
  {
    key: 'backendPath',
    label: '后端代码路径',
    type: 'text',
    placeholder: '请输入后端代码路径',
  },
  {
    key: 'frontendPath',
    label: '前端代码路径',
    type: 'text',
    placeholder: '请输入前端代码路径',
  },
  {
    key: 'isTreeStructure',
    label: '是否树形结构',
    type: 'text',
    placeholder: '请输入是否树形结构',
  },
  {
    key: 'parentIdField',
    label: '父ID字段名',
    type: 'text',
    placeholder: '请输入父ID字段名',
  },
  {
    key: 'treeNameField',
    label: '树节点名称字段',
    type: 'text',
    placeholder: '请输入树节点名称字段',
  },
  {
    key: 'treeCodeField',
    label: '树节点编码字段',
    type: 'text',
    placeholder: '请输入树节点编码字段',
  },
  {
    key: 'treeSortField',
    label: '树节点排序字段',
    type: 'text',
    placeholder: '请输入树节点排序字段',
  },
  {
    key: 'treeLevelField',
    label: '树层级字段',
    type: 'text',
    placeholder: '请输入树层级字段',
  },
  {
    key: 'treePathField',
    label: '树路径字段',
    type: 'text',
    placeholder: '请输入树路径字段',
  },
  {
    key: 'configStatus',
    label: '配置状态',
    type: 'text',
    placeholder: '请输入配置状态',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'tableName', label: '表名', visible: true, width: ''},
  { key: 'tableComment', label: '表注释', visible: true, width: ''},
  { key: 'moduleName', label: '模块名称', visible: true, width: ''},
  { key: 'packageName', label: '包名', visible: true, width: ''},
  { key: 'className', label: '类名', visible: true, width: ''},
  { key: 'functionName', label: '功能名称', visible: true, width: ''},
  { key: 'author', label: '作者', visible: true, width: ''},
  { key: 'genEntity', label: '是否生成实体类', visible: true, width: ''},
  { key: 'genController', label: '是否生成控制器', visible: true, width: ''},
  { key: 'genService', label: '是否生成服务层', visible: true, width: ''},
  { key: 'genMapper', label: '是否生成Mapper', visible: true, width: ''},
  { key: 'genDto', label: '是否生成DTO', visible: true, width: ''},
  { key: 'genVo', label: '是否生成VO', visible: true, width: ''},
  { key: 'genFrontend', label: '是否生成前端代码', visible: true, width: ''},
  { key: 'backendPath', label: '后端代码路径', visible: true, width: ''},
  { key: 'frontendPath', label: '前端代码路径', visible: true, width: ''},
  { key: 'isTreeStructure', label: '是否树形结构', visible: true, width: ''},
  { key: 'parentIdField', label: '父ID字段名', visible: true, width: ''},
  { key: 'treeNameField', label: '树节点名称字段', visible: true, width: ''},
  { key: 'treeCodeField', label: '树节点编码字段', visible: true, width: ''},
  { key: 'treeSortField', label: '树节点排序字段', visible: true, width: ''},
  { key: 'treeLevelField', label: '树层级字段', visible: true, width: ''},
  { key: 'treePathField', label: '树路径字段', visible: true, width: ''},
  { key: 'configStatus', label: '配置状态', visible: true, width: ''},
]

// 创建专用的删除对话框
const TableConfigDeleteDialog = createDeleteDialog<DevTableConfig>('default')

export function TableConfigListPanel({ 
  selectedTableConfigId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: TableConfigListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedTableConfigId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedTableConfigId || undefined,
      })
    }
  }, [selectedTableConfigId])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useTableConfigTableData(queryParams as any)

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
  const createMutation = useCreateTableConfig()
  const updateMutation = useUpdateTableConfig()
  const deleteMutation = useDeleteTableConfig()
  const batchDeleteMutation = useBatchDeleteTableConfigs()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<DevTableConfig | null>(null)

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{type: 'single', record: DevTableConfig} | null>(null)
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<DevTableConfig | null>(null)

  // 代码生成对话框状态
  const [isGeneratorOpen, setIsGeneratorOpen] = useState(false)
  const [generatorTableConfig, setGeneratorTableConfig] = useState<DevTableConfig | null>(null)

  // 表格操作
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
  const openCreateDialog = () => {
    console.log('TableConfigListPanel - openCreateDialog被调用, onAdd存在:', !!onAdd)
    if (onAdd) {
      onAdd()
    } else {
      setEditingItem(null)
      setIsFormOpen(true)
    }
  }

  const openEditDialog = (record: DevTableConfig) => {
    console.log('TableConfigListPanel - openEditDialog被调用, onEdit存在:', !!onEdit)
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: DevTableConfig) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  // 打开代码生成对话框
  const openGeneratorDialog = (record: DevTableConfig) => {
    setGeneratorTableConfig(record)
    setIsGeneratorOpen(true)
  }

  // 处理代码生成
  const handleGenerate = async (config: any) => {
    try {
      // 这里可以调用代码生成API
      toast.success(`代码生成成功：${generatorTableConfig?.tableName}`)
    } catch (error) {
      toast.error('代码生成失败')
    }
  }

  const handleFormSubmit = async (data: TableConfigCreateDto | TableConfigUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as TableConfigUpdateDto)
      } else {
        await createMutation.mutateAsync(data as TableConfigCreateDto)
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

  const handleDelete = async (record: DevTableConfig) => {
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

  // 获取父开发工具表配置名称
  const getParentTableConfigName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级开发工具表配置'
    if (!data) return '-'
    
    const parent = data.find((item: DevTableConfig) => item.id === parentId)
    return parent ? parent.tableName : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: DevTableConfig, columnKey: string) => {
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
  const renderActions = (record: DevTableConfig) => (
    <div className="flex items-center gap-2">
      <Button
        size="sm"
        variant="outline"
        onClick={() => openGeneratorDialog(record)}
        className="flex items-center gap-1"
      >
        <Code className="h-3 w-3" />
        生成
      </Button>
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
    </div>
  )

  // 获取当前选中开发工具表配置的名称（用于显示过滤状态）
  const getSelectedTableConfigName = () => {
    if (!selectedTableConfigId || !data) return null
    
    const selectedTableConfig = data.find((item: DevTableConfig) => item.id === selectedTableConfigId)
    return selectedTableConfig ? selectedTableConfig.tableName : `开发工具表配置ID: ${selectedTableConfigId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedTableConfigId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedTableConfigName()} 下的子开发工具表配置
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有开发工具表配置
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有开发工具表配置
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
            // 重置时只保留分页参数和parentId（如果有选中的开发工具表配置）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedTableConfigId && { parentId: selectedTableConfigId })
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
      {(() => {
        const shouldShow = !onEdit && !onAdd
        console.log('TableConfigListPanel - 表单对话框显示条件:', { onEdit: !!onEdit, onAdd: !!onAdd, shouldShow, isFormOpen })
        return shouldShow
      })() && (
        <LargeDialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <LargeDialogContent>
            <LargeDialogHeader>
              <LargeDialogTitle>
                {editingItem ? '编辑开发工具表配置' : '新增开发工具表配置'}
              </LargeDialogTitle>
            </LargeDialogHeader>
            
            <TableConfigForm
              initialData={editingItem || undefined}
              onSubmit={handleFormSubmit}
              onCancel={handleFormCancel}
              loading={createMutation.isPending || updateMutation.isPending}
            />
          </LargeDialogContent>
        </LargeDialog>
      )}

      {/* 详情查看对话框 */}
      <Dialog open={isDetailOpen} onOpenChange={setIsDetailOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>开发工具表配置详情</DialogTitle>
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
                  <label className="text-sm font-medium text-gray-500">表名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.tableName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">表注释</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.tableComment || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">模块名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.moduleName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">包名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.packageName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">类名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.className || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">功能名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.functionName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">作者</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.author || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成实体类</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genEntity || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成控制器</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genController || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成服务层</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genService || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成Mapper</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genMapper || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成DTO</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genDto || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成VO</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genVo || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否生成前端代码</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.genFrontend || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">后端代码路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.backendPath || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">前端代码路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.frontendPath || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否树形结构</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isTreeStructure || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">父ID字段名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.parentIdField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">树节点名称字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.treeNameField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">树节点编码字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.treeCodeField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">树节点排序字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.treeSortField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">树层级字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.treeLevelField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">树路径字段</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.treePathField || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">配置状态</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.configStatus || '-'}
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

      {/* 代码生成配置对话框 */}
      <CodeGeneratorConfigDialog
        open={isGeneratorOpen}
        onOpenChange={setIsGeneratorOpen}
        tableConfig={generatorTableConfig || undefined}
        onGenerate={handleGenerate}
      />

      {/* 删除确认对话框 */}
      <TableConfigDeleteDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        target={deleteTarget}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: DevTableConfig) => {
          return item?.tableName || `ID: ${item?.id}`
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
              确定要删除选中的 {selectedIds.length} 个开发工具表配置吗？此操作无法撤销。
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