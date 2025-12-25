'use client'

import { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'
import { 
  downloadExcel, 
  generateTimestampFilename,
} from '@/modules/commons/utils/import-export'

// 使用菜单专用的 hooks
import { useMenuTableData, useCreateMenu, useUpdateMenu, useDeleteMenu, useBatchDeleteMenus, useImportMenus } from './menu.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { ImportDialog, type ImportResult } from '@/modules/commons/components/ImportDialog'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { menuApi } from './menu.api'
import { MenuForm } from './MenuForm'
import type { SysMenu, MenuQueryDto, MenuCreateDto, MenuUpdateDto } from './menu.types'

/**
 * 菜单管理页面
 */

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
  { key: 'parentId', label: '父菜单ID', visible: false, width: ''},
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

// 创建专用的删除对话框
const MenuDeleteDialog = createDeleteDialog<SysMenu>('default')

export function MenuListPage() {
  // URL 参数管理 - 使用正确的默认参数类型
  const defaultQueryParams: MenuQueryDto = {
    pageNum: 1,
    pageSize: 10,
    menuName: '',
    menuCode: '',
    title: '',
    permissionCode: '',
    status: undefined,
  }
  
  const { params: queryParams, updateParams } = useUrlSearchParams(defaultQueryParams)

  // 表格数据管理
  const {
    data,
    total,
    loading,
    error,
    selectedIds,
    isAllSelected,
    loadData,
    updateParams: updateTableParams,
    selectAll,
    selectOne,
    clearSelection,
  } = useMenuTableData(queryParams)

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Partial<MenuQueryDto>) => {
    updateParams(newParams)
    updateTableParams(newParams)
  }

  // CRUD 操作
  const createMutation = useCreateMenu()
  const updateMutation = useUpdateMenu()
  const deleteMutation = useDeleteMenu()
  const batchDeleteMutation = useBatchDeleteMenus()
  const importMutation = useImportMenus()

  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysMenu | null>(null)
  const [isImportOpen, setIsImportOpen] = useState(false)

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
    setEditingItem(null)
    setIsFormOpen(true)
  }

  const openEditDialog = (record: SysMenu) => {
    setEditingItem(record)
    setIsFormOpen(true)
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
      loadData()
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: SysMenu) => {
    try {
      await deleteMutation.mutateAsync(record.id)
      loadData()
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      loadData()
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  const handleImport = async (file: File): Promise<ImportResult> => {
    try {
      const result = await importMutation.mutateAsync(file)
      return result.data
    } catch (error) {
      throw error
    }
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
      case 'isHidden':
        return record.isHidden === 1 ? '隐藏' : '显示'
      case 'isCache':
        return record.isCache === 1 ? '缓存' : '不缓存'
      case 'isAffix':
        return record.isAffix === 1 ? '固定' : '不固定'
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
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
    />
  )

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await menuApi.export(queryParams)
      const filename = generateTimestampFilename('菜单数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 下载模板
  const handleDownloadTemplate = async () => {
    try {
      const response = await menuApi.downloadTemplate()
      downloadExcel(response.data, '菜单导入模板.xlsx')
      toast.success('模板下载成功')
    } catch (error) {
      toast.error('模板下载失败')
    }
  }

  return (
    <div className="space-y-4">
      {/* 页面标题和操作按钮 */}
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">菜单管理</h1>
        
        <ActionButtons
          onAdd={openCreateDialog}
          onExport={handleExport}
          onImport={() => setIsImportOpen(true)}
          showImport={true}
          showExport={true}
        />
      </div>

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams} // 传递URL参数作为初始值
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            handleParamsUpdate({
              pageNum: 1,
              pageSize: queryParams.pageSize || 10,
              menuName: '',
              menuCode: '',
              title: '',
              permissionCode: '',
              status: undefined,
            })
          }}
          loading={false} // 搜索表单不应该显示数据加载状态
        />
        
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

      {/* 数据表格 */}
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

      {/* 分页 */}
      <Pagination
        current={queryParams.pageNum || 1}
        pageSize={queryParams.pageSize || 10}
        total={total}
        onPageChange={(pageNum: number) => 
          handleParamsUpdate({ pageNum })
        }
        onPageSizeChange={(pageSize: number) => 
          handleParamsUpdate({ pageNum: 1, pageSize })
        }
      />

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

      {/* 表单对话框 */}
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
                  <label className="text-sm font-medium text-gray-500">重定向路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.redirect || '-'}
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
                  <label className="text-sm font-medium text-gray-500">是否隐藏</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isHidden === 1 ? '隐藏' : '显示'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否缓存</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isCache === 1 ? '缓存' : '不缓存'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否固定</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.isAffix === 1 ? '固定' : '不固定'}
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

      {/* 导入对话框 */}
      <ImportDialog
        open={isImportOpen}
        onOpenChange={setIsImportOpen}
        onImport={handleImport}
        onDownloadTemplate={handleDownloadTemplate}
        title="导入菜单"
        description="请选择要导入的Excel文件"
      />

      {/* 删除确认对话框 */}
      <MenuDeleteDialog
        open={false}
        onOpenChange={() => {}}
        target={null}
        onConfirm={() => {}}
      />
    </div>
  )
}