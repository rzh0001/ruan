'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Settings } from 'lucide-react'
import { toast } from 'sonner'
import { 
  downloadExcel, 
  generateTimestampFilename,
} from '@/modules/commons/utils/import-export'

// 使用字典专用的 hooks
import { useDictTableData, useCreateDict, useUpdateDict, useDeleteDict, useBatchDeleteDicts, useImportDicts } from './dict.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { ImportDialog, type ImportResult } from '@/modules/commons/components/ImportDialog'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { dictApi } from './dict.api'
import { DictForm } from './DictForm'
import type { SysDict, DictQueryDto, DictCreateDto, DictUpdateDto } from './dict.types'

/**
 * 字典管理页面
 */

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'dictName',
    label: '字典名称',
    type: 'text',
    placeholder: '请输入字典名称',
  },
  {
    key: 'dictCode',
    label: '字典标识',
    type: 'text',
    placeholder: '请输入字典标识',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: '字典ID', visible: true, width: '80px'},
  { key: 'dictName', label: '字典名称', visible: true, width: ''},
  { key: 'dictCode', label: '字典标识', visible: true, width: ''},
  { key: 'description', label: '字典描述', visible: true, width: '200px#else120px'},
  { key: 'created', label: '创建时间', visible: true, width: '160px'},
  { key: 'createdBy', label: '创建人ID', visible: true, width: ''},
  { key: 'updated', label: '更新时间', visible: true, width: '160px'},
]



export function DictListPage() {
  const router = useRouter()
  
  // URL 参数管理 - 使用明确的默认参数类型
  const defaultParams: DictQueryDto = {
    pageNum: 1,
    pageSize: 10,
    dictName: '',
    dictCode: '',
  }
  
  const { params: queryParams, updateParams } = useUrlSearchParams(defaultParams)

  // 表格数据管理
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useDictTableData(queryParams)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])
  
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

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Partial<DictQueryDto>) => {
    updateParams(newParams)
  }

  // CRUD 操作
  const createMutation = useCreateDict()
  const updateMutation = useUpdateDict()
  const deleteMutation = useDeleteDict()
  const batchDeleteMutation = useBatchDeleteDicts()
  const importMutation = useImportDicts()

  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysDict | null>(null)
  const [isImportOpen, setIsImportOpen] = useState(false)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysDict>()
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysDict | null>(null)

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

  const openEditDialog = (record: SysDict) => {
    setEditingItem(record)
    setIsFormOpen(true)
  }

  const openDetailDialog = (record: SysDict) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: DictCreateDto | DictUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as DictUpdateDto)
      } else {
        await createMutation.mutateAsync(data as DictCreateDto)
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

  const handleDelete = async (record: SysDict) => {
    deleteDialog.openDialog(record)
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
        // React Query 会自动刷新数据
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
      // React Query 会自动刷新数据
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
  const renderCell = (record: SysDict, columnKey: string) => {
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
  const renderActions = (record: SysDict) => (
    <ActionMenu
      record={record}
      onView={() => openDetailDialog(record)}
      onEdit={() => openEditDialog(record)}
      onDelete={() => handleDelete(record)}
      customActions={[
        {
          key: 'manage-data',
          label: '维护数据',
          icon: <Settings className="mr-2 h-4 w-4" />,
          onClick: () => handleManageDictData(record),
        }
      ]}
    />
  )

  // 维护字典数据
  const handleManageDictData = (dict: SysDict) => {
    // 在当前页面跳转到字典数据管理页面
    const url = `/system/dictData?dictCode=${encodeURIComponent(dict.dictCode)}`
    router.push(url)
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await dictApi.export(queryParams)
      const filename = generateTimestampFilename('字典数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 下载模板
  const handleDownloadTemplate = async () => {
    try {
      const response = await dictApi.downloadTemplate()
      downloadExcel(response.data, '字典导入模板.xlsx')
      toast.success('模板下载成功')
    } catch (error) {
      toast.error('模板下载失败')
    }
  }

  return (
    <div className="space-y-4">
      {/* 页面标题和操作按钮 */}
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">字典管理</h1>
        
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
              pageSize: queryParams.pageSize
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
              {editingItem ? '编辑字典' : '新增字典'}
            </DialogTitle>
          </DialogHeader>
          
          <DictForm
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
            <DialogTitle>字典详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-gray-500">字典ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典名称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">字典标识</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dictCode || '-'}
                  </p>
                </div>
                <div className="col-span-2">
                  <label className="text-sm font-medium text-gray-500">字典描述</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.description || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">创建时间</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.created ? new Date(detailItem.created).toLocaleString() : '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">创建人ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.createdBy || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">更新时间</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.updated ? new Date(detailItem.updated).toLocaleString() : '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">更新人ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.updatedBy || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">乐观锁版本号</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.version || '-'}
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
        title="导入字典"
        description="请选择要导入的Excel文件"
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDict) => item?.dictName || `ID: ${item?.id}`}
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