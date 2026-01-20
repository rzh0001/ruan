'use client'

import React, { useState } from 'react'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'

import { useSysMenuTableData, useCreateSysMenu, useUpdateSysMenu, useDeleteSysMenu, useBatchDeleteSysMenus } from './sysMenu.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import type { SysMenu, SysMenuQueryDto } from './sysMenu.types'

interface SysMenuListPanelProps {
  selectedNodeId?: number | null
  onEdit?: (item: SysMenu) => void
  onDelete?: (item: SysMenu) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'menuName',
    label: '菜单名称',
    type: 'text',
    placeholder: '请输入菜单名称',
  },
  {
    key: 'menuCode',
    label: '菜单编码',
    type: 'text',
    placeholder: '请输入菜单编码',
  },
  {
    key: 'parentId',
    label: '上级菜单',
    type: 'number',
    placeholder: '请输入上级菜单',
  },
  {
    key: 'menuType',
    label: '菜单类型',
    type: 'select',
    placeholder: '请选择菜单类型',
    options: [
      { label: '目录', value: 1 },
      { label: '菜单', value: 2 },
      { label: '按钮', value: 3 },
    ],
  },
  {
    key: 'title',
    label: '菜单标题',
    type: 'text',
    placeholder: '请输入菜单标题',
  },
  {
    key: 'permissionCode',
    label: '权限标识',
    type: 'text',
    placeholder: '请输入权限标识',
  },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    placeholder: '请选择状态',
    options: [
      { label: '正常', value: 1 },
      { label: '停用', value: 0 },
    ],
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: '菜单ID', visible: true, width: '80px', responsive: 'always', priority: 1 },
  { key: 'menuName', label: '菜单名称', visible: true, width: '120px', responsive: 'always', priority: 2 },
  { key: 'menuCode', label: '菜单编码', visible: true, width: '120px', responsive: 'md', priority: 3 },
  { key: 'parentId', label: '上级菜单', visible: false, width: '100px', responsive: 'lg', priority: 8 },
  { key: 'menuType', label: '菜单类型', visible: true, width: '100px', responsive: 'always', priority: 4 },
  { key: 'path', label: '路由路径', visible: true, width: '150px', responsive: 'md', priority: 5 },
  { key: 'component', label: '组件路径', visible: false, width: '150px', responsive: 'xl', priority: 10 },
  { key: 'redirect', label: '重定向路径', visible: false, width: '150px', responsive: 'xl', priority: 11 },
  { key: 'icon', label: '图标', visible: true, width: '80px', responsive: 'lg', priority: 6 },
  { key: 'title', label: '菜单标题', visible: true, width: '120px', responsive: 'md', priority: 7 },
  { key: 'isHidden', label: '是否隐藏', visible: false, width: '100px', responsive: 'xl', priority: 12 },
  { key: 'isCache', label: '是否缓存', visible: false, width: '100px', responsive: 'xl', priority: 13 },
  { key: 'isAffix', label: '是否固定', visible: false, width: '100px', responsive: 'xl', priority: 14 },
  { key: 'permissionCode', label: '权限标识', visible: false, width: '120px', responsive: 'lg', priority: 9 },
  { key: 'sortOrder', label: '显示顺序', visible: true, width: '100px', responsive: 'lg', priority: 8 },
  { key: 'status', label: '状态', visible: true, width: '80px', responsive: 'always', priority: 3 },
  { key: 'created', label: '创建时间', visible: true, width: '150px', responsive: 'lg', priority: 15 },
  { key: 'updated', label: '更新时间', visible: false, width: '150px', responsive: 'xl', priority: 16 },
]

export function SysMenuListPanel({ 
  selectedNodeId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: SysMenuListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 添加额外的参数（不在搜索表单中的）
  // 使用 ref 来跟踪上一次的 selectedNodeId，避免不必要的更新
  const prevSelectedNodeIdRef = React.useRef<number | null | undefined>(undefined)
  
  React.useEffect(() => {
    // 只在 selectedNodeId 真正变化时才更新
    if (prevSelectedNodeIdRef.current !== selectedNodeId) {
      prevSelectedNodeIdRef.current = selectedNodeId
      
      if (selectedNodeId !== undefined) {
        ;(updateParams as any)({
          pageNum: 1, // 重置到第一页
          parentId: selectedNodeId || undefined,
        })
      }
    }
  }, [selectedNodeId, updateParams])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysMenuTableData(queryParams as any)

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
  const deleteMutation = useDeleteSysMenu()
  const batchDeleteMutation = useBatchDeleteSysMenus()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysMenu>()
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
  const openCreateDialog = () => {
    if (onAdd) {
      onAdd(selectedNodeId || 0)
    }
  }

  const openEditDialog = (record: SysMenu) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const handleDelete = async (record: SysMenu) => {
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
  const renderCell = (record: SysMenu, columnKey: string) => {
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
  const renderActions = (record: SysMenu) => (
    <ActionMenu
      record={record}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )

  // 获取当前选中节点的名称（用于显示过滤状态）
  const getSelectedNodeName = () => {
    if (!selectedNodeId || !data) return null
    
    const selectedNode = data.find((item: SysMenu) => item.id === selectedNodeId)
    return selectedNode ? selectedNode.menuName : `ID: ${selectedNodeId}`
  }

  return (
    <div className="h-full flex flex-col overflow-hidden">
      {/* 过滤状态提示 */}
      {selectedNodeId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4 flex-shrink-0">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedNodeName()} 下的子项
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有数据
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有数据
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单 */}
      <div className="mb-4 flex-shrink-0">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedNodeId && { parentId: selectedNodeId })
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

      {/* 数据表格 - 固定高度，强制滚动 */}
      <div className="flex-1 min-h-0 w-full overflow-hidden">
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

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysMenu) => {
          return item?.menuName || `ID: ${item?.id}`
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