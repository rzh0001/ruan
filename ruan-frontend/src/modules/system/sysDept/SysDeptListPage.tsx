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

// 使用部门专用的 hooks
import { useSysDeptTableData, useCreateSysDept, useUpdateSysDept, useDeleteSysDept, useBatchDeleteSysDepts, useImportSysDepts } from './sysDept.hooks'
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

import { sysDeptApi } from './sysDept.api'
import { SysDeptForm } from './SysDeptForm'
import type { SysDept, SysDeptQueryDto, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'

/**
 * 部门管理页面
 */

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'deptName',
    label: '部门名称',
    type: 'text',
    placeholder: '请输入部门名称',
  },
  {
    key: 'deptCode',
    label: '部门编码',
    type: 'text',
    placeholder: '请输入部门编码',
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
  { key: 'id', label: '部门ID', visible: true, width: '80px'},
  { key: 'deptName', label: '部门名称', visible: true, width: ''},
  { key: 'parentId', label: '父部门ID', visible: true, width: ''},
  { key: 'deptCode', label: '部门编码', visible: true, width: ''},
  { key: 'deptLevel', label: '部门层级', visible: true, width: ''},
  { key: 'deptPath', label: '部门路径', visible: true, width: ''},
  { key: 'leaderAccountId', label: '部门主管账户ID', visible: true, width: ''},
  { key: 'phone', label: '联系电话', visible: true, width: ''},
]

// 创建专用的删除对话框
const SysDeptDeleteDialog = createDeleteDialog<SysDept>('default')

export function SysDeptListPage() {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams<SysDeptQueryDto>({
    pageNum: 1,
    pageSize: 10,
  })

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
  } = useSysDeptTableData(queryParams)

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Partial<SysDeptQueryDto>) => {
    updateParams(newParams)
    updateTableParams(newParams)
  }

  // CRUD 操作
  const createMutation = useCreateSysDept()
  const updateMutation = useUpdateSysDept()
  const deleteMutation = useDeleteSysDept()
  const batchDeleteMutation = useBatchDeleteSysDepts()
  const importMutation = useImportSysDepts()

  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDept | null>(null)
  const [isImportOpen, setIsImportOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysDept | null>(null)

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

  const openEditDialog = (record: SysDept) => {
    setEditingItem(record)
    setIsFormOpen(true)
  }

  const openDetailDialog = (record: SysDept) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: SysDeptCreateDto | SysDeptUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as SysDeptUpdateDto)
      } else {
        await createMutation.mutateAsync(data as SysDeptCreateDto)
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

  const handleDelete = async (record: SysDept) => {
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
  const renderCell = (record: SysDept, columnKey: string) => {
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
  const renderActions = (record: SysDept) => (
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
      const response = await sysDeptApi.export(queryParams)
      const filename = generateTimestampFilename('部门数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 下载模板
  const handleDownloadTemplate = async () => {
    try {
      const response = await sysDeptApi.downloadTemplate()
      downloadExcel(response.data, '部门导入模板.xlsx')
      toast.success('模板下载成功')
    } catch (error) {
      toast.error('模板下载失败')
    }
  }

  return (
    <div className="space-y-4">
      {/* 页面标题和操作按钮 */}
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">部门管理</h1>
        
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
          onSearch={handleParamsUpdate}
          onReset={() => handleParamsUpdate({ pageNum: 1, pageSize: queryParams.pageSize })}
          loading={loading}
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

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
      />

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

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑部门' : '新增部门'}
            </DialogTitle>
          </DialogHeader>
          
          <SysDeptForm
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
            <DialogTitle>部门详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">部门ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">部门名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">父部门ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.parentId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">部门编码</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">部门层级</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptLevel || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">部门路径</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptPath || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">部门主管账户ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.leaderAccountId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">联系电话</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.phone || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">邮箱</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.email || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">状态</label>
                  <p className="mt-1 text-sm text-gray-900">
                    <StatusBadge 
                      status={detailItem.status || 0} 
                      options={commonStatusOptions.enableDisable}
                    />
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
        title="导入部门"
        description="请选择要导入的Excel文件"
      />

      {/* 删除确认对话框 */}
      <SysDeptDeleteDialog
        open={false}
        onOpenChange={() => {}}
        target={null}
        onConfirm={() => {}}
      />
    </div>
  )
}