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

// 使用#(tableComment)专用的 hooks
import { use#(frontendComponentName)TableData, useCreate#(frontendComponentName), useUpdate#(frontendComponentName), useDelete#(frontendComponentName), useBatchDelete#(frontendComponentName)s, useImport#(frontendComponentName)s } from './#(frontendEntityName).hooks'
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

import { #(frontendEntityName)Api } from './#(frontendEntityName).api'
import { #(frontendComponentName)Form } from './#(frontendComponentName)Form'
import type { #(entityClassName), #(frontendComponentName)QueryDto, #(frontendComponentName)CreateDto, #(frontendComponentName)UpdateDto } from './#(frontendEntityName).types'

/**
 * #(tableComment)管理页面
 */

// 搜索字段配置
const searchFields: SearchField[] = [
#for(column : table.columns)
  #if(column.propertySimpleType == "String" && (column.property.contains("name") || column.property.contains("Name") || column.property.contains("code") || column.property.contains("Code") || column.property.contains("title") || column.property.contains("Title")))
  {
    key: '#(column.property)',
    label: '#(processColumnComment(column.comment))',
    type: 'text',
    placeholder: '请输入#(processColumnComment(column.comment))',
  },
  #end
#end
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
#for(column : table.columns)
  #if(for.index < 8)
  { key: '#(column.property)', label: '#(processColumnComment(column.comment))', visible: true, width: '#if(column.property == "id")80px#elseif(column.propertySimpleType == "LocalDateTime")160px#elseif(column.property.contains("description") || column.property.contains("remark"))200px#else120px#end'#if(column.property == "status"), align: 'center'#end },
  #end
#end
]

// 创建专用的删除对话框
const #(frontendComponentName)DeleteDialog = createDeleteDialog<#(entityClassName)>('default')

export function #(frontendComponentName)ListPage() {
  // 定义默认查询参数
  const defaultQueryParams: #(frontendComponentName)QueryDto = {
    pageNum: 1,
    pageSize: 10,
#for(column : table.columns)
  #if(column.propertySimpleType == "String" && (column.property.contains("name") || column.property.contains("Name") || column.property.contains("code") || column.property.contains("Code") || column.property.contains("title") || column.property.contains("Title")))
    #(column.property): '',
  #end
#end
    status: undefined,
  }

  // URL 参数管理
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
  } = use#(frontendComponentName)TableData(queryParams)

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Partial<#(frontendComponentName)QueryDto>) => {
    updateParams(newParams)
    updateTableParams(newParams)
  }

  // CRUD 操作
  const createMutation = useCreate#(frontendComponentName)()
  const updateMutation = useUpdate#(frontendComponentName)()
  const deleteMutation = useDelete#(frontendComponentName)()
  const batchDeleteMutation = useBatchDelete#(frontendComponentName)s()
  const importMutation = useImport#(frontendComponentName)s()

  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<#(entityClassName) | null>(null)
  const [isImportOpen, setIsImportOpen] = useState(false)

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
    setEditingItem(null)
    setIsFormOpen(true)
  }

  const openEditDialog = (record: #(entityClassName)) => {
    setEditingItem(record)
    setIsFormOpen(true)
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
      loadData()
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: #(entityClassName)) => {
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
  const renderCell = (record: #(entityClassName), columnKey: string) => {
    switch (columnKey) {
#for(column : table.columns)
  #if(column.property == "status")
      case 'status':
        return (
          <StatusBadge 
            status={record.status || 0} 
            options={commonStatusOptions.enableDisable}
          />
        )
  #elseif(column.propertySimpleType == "LocalDateTime")
      case '#(column.property)':
        return record.#(column.property) ? new Date(record.#(column.property)).toLocaleString() : '-'
  #end
#end
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: #(entityClassName)) => (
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
      const response = await #(frontendEntityName)Api.export(queryParams)
      const filename = generateTimestampFilename('#(tableComment)数据', 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      toast.error('导出失败')
    }
  }

  // 下载模板
  const handleDownloadTemplate = async () => {
    try {
      const response = await #(frontendEntityName)Api.downloadTemplate()
      downloadExcel(response.data, '#(tableComment)导入模板.xlsx')
      toast.success('模板下载成功')
    } catch (error) {
      toast.error('模板下载失败')
    }
  }

  return (
    <div className="space-y-4">
      {/* 页面标题和操作按钮 */}
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">#(tableComment)管理</h1>
        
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
            // 重置时清空所有搜索字段，只保留分页参数
            handleParamsUpdate({
              pageNum: 1,
              pageSize: queryParams.pageSize,
#for(column : table.columns)
  #if(column.propertySimpleType == "String" && (column.property.contains("name") || column.property.contains("Name") || column.property.contains("code") || column.property.contains("Code") || column.property.contains("title") || column.property.contains("Title")))
              #(column.property): '',
  #end
#end
              status: undefined,
            })
          }}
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
  #if(for.index < 10)
                <div#if(column.property.contains("description") || column.property.contains("remark") || column.property.contains("content")) className="col-span-2"#end>
                  <label className="text-sm font-medium text-gray-500">#(processColumnComment(column.comment))</label>
                  <p className="mt-1 text-sm text-gray-900">
    #if(column.property == "status")
                    <StatusBadge 
                      status={detailItem.status || 0} 
                      options={commonStatusOptions.enableDisable}
                    />
    #elseif(column.propertySimpleType == "LocalDateTime")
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

      {/* 导入对话框 */}
      <ImportDialog
        open={isImportOpen}
        onOpenChange={setIsImportOpen}
        onImport={handleImport}
        onDownloadTemplate={handleDownloadTemplate}
        title="导入#(tableComment)"
        description="请选择要导入的Excel文件"
      />

      {/* 删除确认对话框 */}
      <#(frontendComponentName)DeleteDialog
        open={false}
        onOpenChange={() => {}}
        target={null}
        onConfirm={() => {}}
      />
    </div>
  )
}