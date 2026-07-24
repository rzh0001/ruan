'use client'

import React, { useState } from 'react'
import { Button } from '@/components/ui/button'

import { useSysMenuTableData, useDeleteSysMenu, useBatchDeleteSysMenus } from './sysMenu.hooks'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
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
import { useTreeNodeSelection } from '@/hooks/useTreeNodeSelection'
import { useSelection } from '@/hooks/useSelection'
import { useTableActions } from '@/hooks/useTableActions'
import { useDictData } from '@/hooks/useDictData'
import { DictLabel } from '@/components/DictLabel'

import type { SysMenu } from './sysMenu.types'

interface SysMenuListPanelProps {
  selectedNodeId?: number | null
  onEdit?: (item: SysMenu) => void
  onDelete?: (item: SysMenu) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

export function SysMenuListPanel({ 
  selectedNodeId, 
  onEdit, 
  onDelete,
  onClearSelection
}: SysMenuListPanelProps) {
  // 加载字典数据
  const { data: menuTypeOptions } = useDictData('sys_menu_menu_type')

  // 构建搜索字段配置（动态加载字典选项）
  const searchFields: SearchField[] = React.useMemo(() => [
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
      options: menuTypeOptions?.map(item => ({
        label: item.dictLabel,
        value: item.dictValue
      })) || [],
    },
    {
      key: 'permissionCode',
      label: '权限标识',
      type: 'text',
      placeholder: '请输入权限标识',
    },
  ], [menuTypeOptions])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
    { key: 'id', label: '菜单ID', visible: true, width: '80'},
    { key: 'menuName', label: '菜单名称', visible: true, width: '150'},
    { key: 'menuCode', label: '菜单编码', visible: true, width: '150'},
    { key: 'parentId', label: '上级菜单', visible: true, width: '150'},
    { key: 'menuType', label: '菜单类型', visible: true, width: '100'},
    { key: 'path', label: '路由路径', visible: true, width: '151'},
    { key: 'component', label: '组件路径', visible: true, width: '150'},
    { key: 'redirect', label: '重定向路径', visible: true, width: '150'},
    { key: 'icon', label: '图标', visible: true, width: '50'},
    { key: 'permissionCode', label: '权限标识', visible: true, width: '150'},
    { key: 'sortOrder', label: '显示顺序', visible: true, width: '150'},
  ]

  // 强制刷新机制
  const { trigger: forceRefreshTrigger, forceRefresh } = useForceRefresh()

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  
  // 参数更新处理
  const { handleParamsUpdate, handleSystemParamsUpdate } = useParamsUpdate(updateParams, forceRefresh)

  // 树节点选择处理
  useTreeNodeSelection(selectedNodeId, handleSystemParamsUpdate, 'parentId')

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysMenuTableData(queryParams, forceRefreshTrigger)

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
  const deleteMutation = useDeleteSysMenu()
  const batchDeleteMutation = useBatchDeleteSysMenus()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysMenu>()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 表格操作处理
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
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
  const renderCell = (record: SysMenu, columnKey: string) => {
    switch (columnKey) {
      case 'menuType':
        return (
          <DictLabel 
            dictCode="sys_menu_menu_type" 
            value={record.menuType}
            mode="badge"
            useTagColor={true}
          />
        )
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
    return selectedNode ? `ID: ${selectedNode.id}` : `ID: ${selectedNodeId}`
  }

  return (
    <div className="h-full flex flex-col overflow-hidden bg-white">
      {/* 过滤状态提示 */}
      {selectedNodeId && (
        <div className="px-2 pt-2 shrink-0">
          <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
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
                  // 清除过滤，显示所有数据（不强制刷新，让缓存处理）
                  handleSystemParamsUpdate({ pageNum: 1, parentId: undefined })
                  // 通知父组件清除选择状态
                  onClearSelection?.()
                }}
                className="text-blue-600 hover:text-blue-800"
              >
                显示所有数据
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 搜索表单 */}
      <div className="px-2 pb-4 shrink-0" style={{ paddingTop: selectedNodeId ? '0' : '8px' }}>
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
              ...(selectedNodeId && { parentId: selectedNodeId })
            }
            handleParamsUpdate(resetParams) // 使用 handleParamsUpdate 确保触发刷新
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
        getRecordName={(item: SysMenu) => {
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