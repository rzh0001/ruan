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

import { useMenuTableData, useCreateMenu, useUpdateMenu, useDeleteMenu, useBatchDeleteMenus } from './menu.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { MenuForm } from './MenuForm'
import type { SysMenu, MenuQueryDto, MenuCreateDto, MenuUpdateDto } from './menu.types'

interface MenuListPanelProps {
  selectedMenuId?: number | null
  onEdit?: (menu: SysMenu) => void
  onDelete?: (menu: SysMenu) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'parentId',
    label: '上级菜单',
    type: 'text',
    placeholder: '',
  },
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
    options: commonStatusOptions.enableDisable,
    placeholder: '请选择状态',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: '菜单ID', visible: true, width: '80px'},
  { key: 'menuName', label: '菜单名称', visible: true, width: ''},
  { key: 'menuCode', label: '菜单编码', visible: true, width: ''},
  { key: 'parentMenuName', label: '上级菜单', visible: true, width: '150px'},
  { key: 'menuType', label: '菜单类型', visible: true, width: '100px'},
  { key: 'path', label: '路由路径', visible: true, width: ''},
  { key: 'component', label: '组件路径', visible: false, width: ''},
  { key: 'icon', label: '图标', visible: true, width: '80px'},
  { key: 'title', label: '菜单标题', visible: true, width: ''},
  { key: 'permissionCode', label: '权限标识', visible: true, width: ''},
  { key: 'sortOrder', label: '显示顺序', visible: true, width: '100px'},
  { key: 'status', label: '状态', visible: true, width: '80px'},
  { key: 'created', label: '创建时间', visible: false, width: ''},
]



export function MenuListPanel({ 
  selectedMenuId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: MenuListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedMenuId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedMenuId || undefined,
      })
    }
  }, [selectedMenuId])

  // 表格数据管理
  const {
    data,
    total,
    loading,
    error,
    updateParams: updateTableParams,
  } = useMenuTableData(queryParams as any)

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Record<string, any>) => {
    ;(updateParams as any)(newParams)
    ;(updateTableParams as any)(newParams)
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
  const createMutation = useCreateMenu()
  const updateMutation = useUpdateMenu()
  const deleteMutation = useDeleteMenu()
  const batchDeleteMutation = useBatchDeleteMenus()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysMenu | null>(null)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysMenu>()
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysMenu | null>(null)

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

  const openEditDialog = (record: SysMenu) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: SysMenu) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: MenuCreateDto | MenuUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as MenuUpdateDto)
      } else {
        await createMutation.mutateAsync(data as MenuCreateDto)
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

  const handleDelete = async (record: SysMenu) => {
    if (onDelete) {
      onDelete(record)
    } else {
      deleteDialog.openDialog(record)
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    setBatchDeleteDialogOpen(true)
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

  // 获取父菜单名称
  const getParentMenuName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级菜单'
    if (!data) return '-'
    
    const parent = data.find((menu: SysMenu) => menu.id === parentId)
    return parent ? parent.menuName : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: SysMenu, columnKey: string) => {
    switch (columnKey) {
      case 'menuType':
        const typeMap = { 1: '目录', 2: '菜单', 3: '按钮' }
        return (
          <span className={`inline-flex items-center px-2 py-1 rounded-full text-xs font-medium ${
            record.menuType === 1 ? 'bg-blue-100 text-blue-800' :
            record.menuType === 2 ? 'bg-green-100 text-green-800' :
            record.menuType === 3 ? 'bg-purple-100 text-purple-800' :
            'bg-gray-100 text-gray-800'
          }`}>
            {typeMap[record.menuType as keyof typeof typeMap] || '未知'}
          </span>
        )
      case 'status':
        return (
          <StatusBadge 
            status={record.status || 0} 
            options={commonStatusOptions.enableDisable}
          />
        )
      case 'icon':
        return record.icon ? (
          <div className="flex items-center gap-2">
            <span className="text-gray-500">{record.icon}</span>
          </div>
        ) : '-'
      case 'parentMenuName':
        return getParentMenuName(record.parentId)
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

  // 获取当前选中菜单的名称（用于显示过滤状态）
  const getSelectedMenuName = () => {
    if (!selectedMenuId || !data) return null
    
    const selectedMenu = data.find((menu: SysMenu) => menu.id === selectedMenuId)
    return selectedMenu ? selectedMenu.menuName : `菜单ID: ${selectedMenuId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedMenuId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedMenuName()} 下的子菜单
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有菜单
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有菜单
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
            // 重置时只保留分页参数和parentId（如果有选中的菜单）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedMenuId && { parentId: selectedMenuId })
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
                {editingItem ? '编辑菜单' : '新增菜单'}
              </DialogTitle>
            </DialogHeader>
            
            <MenuForm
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
            <DialogTitle>菜单详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">菜单ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">菜单名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.menuName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">菜单编码</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.menuCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">父菜单ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.parentId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">菜单类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.menuType === 1 ? '目录' : 
                     detailItem.menuType === 2 ? '菜单' : 
                     detailItem.menuType === 3 ? '按钮' : '未知'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">路由路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.path || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">组件路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.component || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">图标</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.icon || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">菜单标题</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.title || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">权限标识</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.permissionCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">显示顺序</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.sortOrder || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">状态</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.status === 1 ? '正常' : '停用'}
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
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysMenu) => item?.menuName || `ID: ${item?.id}`}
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