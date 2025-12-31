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

import { use#(frontendComponentName)TableData, useCreate#(frontendComponentName), useUpdate#(frontendComponentName), useDelete#(frontendComponentName), useBatchDelete#(frontendComponentName)s } from './#(frontendEntityName).hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
#for(column : table.columns)
#if(column.name == 'status')
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
#break
#end
#end
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { #(frontendComponentName)Form } from './#(frontendComponentName)Form'
import type { #(entityClassName), #(frontendComponentName)QueryDto, #(frontendComponentName)CreateDto, #(frontendComponentName)UpdateDto } from './#(frontendEntityName).types'

interface #(frontendComponentName)ListPanelProps {
#if(isTreeMode)
  selected#(frontendComponentName)Id?: number | null
  onEdit?: (#(frontendEntityName): #(entityClassName)) => void
  onDelete?: (#(frontendEntityName): #(entityClassName)) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
#else
  onEdit?: (#(frontendEntityName): #(entityClassName)) => void
  onDelete?: (#(frontendEntityName): #(entityClassName)) => void
  onAdd?: () => void
#end
}

// 搜索字段配置
const searchFields: SearchField[] = [
#for(column : table.columns)
#set(isCommonField = column.property == "id" || column.property == "created" || column.property == "createdBy" || column.property == "updated" || column.property == "updatedBy" || column.property == "version")
#if(!isCommonField)
  {
    key: '#(column.property)',
    label: '#(processColumnComment(column.comment))',
    type: #if(column.name == 'status')'select'#else'text'#end,
#if(column.name == 'status')
    options: commonStatusOptions.enableDisable,
#end
    placeholder: '请输入#(processColumnComment(column.comment))',
  },
#end
#end
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
#for(column : table.columns)
#if(column.name != 'id' && column.name != 'created_by' && column.name != 'updated_by' && column.name != 'version')
  { key: '#(column.property)', label: '#(processColumnComment(column.comment))', visible: #if(column.name == 'created' || column.name == 'updated')false#else true#end, width: #if(column.name == 'status')'80px'#else''#end},
#end
#end
]

// 创建专用的删除对话框
const #(frontendComponentName)DeleteDialog = createDeleteDialog<#(entityClassName)>('default')

export function #(frontendComponentName)ListPanel({ 
#if(isTreeMode)
  selected#(frontendComponentName)Id, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
#else
  onEdit, 
  onDelete, 
  onAdd
#end
}: #(frontendComponentName)ListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

#if(isTreeMode)
  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selected#(frontendComponentName)Id !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selected#(frontendComponentName)Id || undefined,
      })
    }
  }, [selected#(frontendComponentName)Id])
#end

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = use#(frontendComponentName)TableData(queryParams as any)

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
  const createMutation = useCreate#(frontendComponentName)()
  const updateMutation = useUpdate#(frontendComponentName)()
  const deleteMutation = useDelete#(frontendComponentName)()
  const batchDeleteMutation = useBatchDelete#(frontendComponentName)s()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<#(entityClassName) | null>(null)

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{type: 'single', record: #(entityClassName)} | null>(null)
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<#(entityClassName) | null>(null)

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
#if(isTreeMode)
      onAdd()
#else
      onAdd()
#end
    } else {
      setEditingItem(null)
      setIsFormOpen(true)
    }
  }

  const openEditDialog = (record: #(entityClassName)) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: #(entityClassName)) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: #(frontendComponentName)CreateDto | #(frontendComponentName)UpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as #(frontendComponentName)UpdateDto)
      } else {
        await createMutation.mutateAsync(data as #(frontendComponentName)CreateDto)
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

  const handleDelete = async (record: #(entityClassName)) => {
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

#if(isTreeMode)
  // 获取父#(tableComment)名称
  const getParent#(frontendComponentName)Name = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级#(tableComment)'
    if (!data) return '-'
    
    const parent = data.find((item: #(entityClassName)) => item.id === parentId)
    return parent ? parent.name : '-'
  }
#end

  // 渲染单元格内容
  const renderCell = (record: #(entityClassName), columnKey: string) => {
    switch (columnKey) {
#for(column : table.columns)
#if(column.name == 'status')
      case 'status':
        return (
          <StatusBadge 
            status={record.status || 0} 
            options={commonStatusOptions.enableDisable}
          />
        )
#end
#end
      case 'created':
        return record.created ? new Date(record.created).toLocaleString() : '-'
      case 'updated':
        return record.updated ? new Date(record.updated).toLocaleString() : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: #(entityClassName)) => (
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

#if(isTreeMode)
  // 获取当前选中#(tableComment)的名称（用于显示过滤状态）
  const getSelected#(frontendComponentName)Name = () => {
    if (!selected#(frontendComponentName)Id || !data) return null
    
    const selected#(frontendComponentName) = data.find((item: #(entityClassName)) => item.id === selected#(frontendComponentName)Id)
    return selected#(frontendComponentName) ? selected#(frontendComponentName).name : `#(tableComment)ID: ${selected#(frontendComponentName)Id}`
  }
#end

  return (
    <div className="h-full flex flex-col">
#if(isTreeMode)
      {/* 过滤状态提示 */}
      {selected#(frontendComponentName)Id && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelected#(frontendComponentName)Name()} 下的子#(tableComment)
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有#(tableComment)
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有#(tableComment)
            </Button>
          </div>
        </div>
      )}
#end

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
#if(isTreeMode)
            // 重置时只保留分页参数和parentId（如果有选中的#(tableComment)）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selected#(frontendComponentName)Id && { parentId: selected#(frontendComponentName)Id })
            }
#else
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
            }
#end
            handleParamsUpdate(resetParams)
          }}
          loading={false}
        />
        
        <div className="flex items-center gap-2">
#if(!isTreeMode)
          <Button onClick={openCreateDialog}>
            新增#(tableComment)
          </Button>
#end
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
                {editingItem ? '编辑#(tableComment)' : '新增#(tableComment)'}
              </DialogTitle>
            </DialogHeader>
            
            <#(frontendComponentName)Form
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
            <DialogTitle>#(tableComment)详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
#for(column : table.columns)
#if(column.name != 'created_by' && column.name != 'updated_by' && column.name != 'version')
                <div>
                  <label className="text-sm font-medium text-gray-500">#(processColumnComment(column.comment))</label>
                  <p className="mt-1 text-sm text-gray-900">
#if(column.name == 'status')
                    {detailItem.#(column.property) === 1 ? '正常' : '停用'}
#elseif(column.name == 'created' || column.name == 'updated')
                    {detailItem.#(column.property) ? new Date(detailItem.#(column.property)).toLocaleString() : '-'}
#else
                    {detailItem.#(column.property) || '-'}
#end
                  </p>
                </div>
#end
#end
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
      <#(frontendComponentName)DeleteDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        target={deleteTarget}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: #(entityClassName)) => {
#for(column : table.columns)
#if(column.name.contains("name") || column.name.contains("title") || column.name.contains("label"))
          return item?.#(column.property) || `ID: ${item?.id}`
#break
#end
#end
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
              确定要删除选中的 {selectedIds.length} 个#(tableComment)吗？此操作无法撤销。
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