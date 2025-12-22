'use client'

import { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { toast } from 'sonner'
import { 
  downloadExcel, 
  generateTimestampFilename,
} from '@/modules/commons/utils/import-export'

// 使用完整的通用组件套件
import { useTableData } from '@/modules/commons/hooks/useTableData'
import { useCrudActions } from '@/modules/commons/hooks/useCrudActions'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { ImportDialog } from '@/modules/commons/components/ImportDialog'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'

import { #(entityName)Api } from './#(entityName).api'
import { #(entityClassName)Form } from './#(entityClassName)Form'
import type { #(entityClassName), #(entityClassName)QueryDto, #(entityClassName)CreateDto, #(entityClassName)UpdateDto } from './#(entityName).types'

/**
 * #(tableComment)管理页面
 * 
 * 完整的通用组件方案：
 * - 使用 DeleteConfirmDialog 简化删除确认逻辑
 * - 所有重复的 UI 逻辑都被封装
 * - 页面代码极简，只关注业务逻辑
 * - 包含完整的导入导出功能
 */

// 搜索字段配置
const searchFields: SearchField[] = [
#for(column : table.columns)
  #if(column.propertySimpleType == "String" && (column.property.contains("name") || column.property.contains("Name") || column.property.contains("code") || column.property.contains("Code") || column.property.contains("title") || column.property.contains("Title")))
  {
    key: '#(column.property)',
    label: '#(column.comment)',
    type: 'text',
    placeholder: '请输入#(column.comment)',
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
  { key: '#(column.property)', label: '#(column.comment)', visible: true, width: '#if(column.property == "id")80px#elseif(column.propertySimpleType == "LocalDateTime")160px#elseif(column.property.contains("description") || column.property.contains("remark"))200px#else120px#end'#if(column.property == "status"), align: 'center'#end },
  #end
#end
]

// 创建专用的删除对话框
const #(entityClassName)DeleteDialog = createDeleteDialog<#(entityClassName)>('default')

export function #(entityClassName)ListPage() {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams<#(entityClassName)QueryDto>({
    pageNum: 1,
    pageSize: 10,
  })

  // 表格数据管理
  const tableData = useTableData(#(entityName)Api.getList, queryParams)

  // CRUD 操作管理
  const crudActions = useCrudActions(
    {
      create: #(entityName)Api.create,
      update: #(entityName)Api.update,
      delete: #(entityName)Api.delete,
      batchDelete: #(entityName)Api.batchDelete,
    },
    tableData.refetch
  )

  // 渲染单元格内容
  const renderCell = (record: #(entityClassName), columnKey: string) => {
    switch (columnKey) {
#for(column : table.columns)
  #if(column.property == "status")
      case 'status':
        return (
          <StatusBadge 
            status={record.status} 
            options={commonStatusOptions.enableDisable}
          />
        )
  #elseif(column.propertySimpleType == "LocalDateTime")
      case '#(column.property)':
        return record.#(column.property) ? new Date(record.#(column.property)).toLocaleString() : '-'
  #end
#end
      default:
        return (record as any)[columnKey] || '-'
    }
  }

  // 渲染操作菜单
  const renderActions = (record: #(entityClassName)) => (
    <ActionMenu
      onEdit={() => crudActions.openEditDialog(record)}
      onDelete={() => crudActions.openDeleteDialog(record)}
    />
  )

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await #(entityName)Api.export(queryParams)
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
      const response = await #(entityName)Api.downloadTemplate()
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
          onAdd={crudActions.openCreateDialog}
          onExport={handleExport}
          onImport={crudActions.openImportDialog}
          onDownloadTemplate={handleDownloadTemplate}
        />
      </div>

      {/* 搜索表单 */}
      <SearchForm
        fields={searchFields}
        values={queryParams}
        onSearch={updateParams}
        loading={tableData.loading}
      />

      {/* 批量操作和列控制 */}
      <div className="flex items-center justify-between">
        <BatchActions
          selectedCount={tableData.selectedIds.length}
          onBatchDelete={() => crudActions.openBatchDeleteDialog(tableData.selectedIds)}
          loading={crudActions.batchDeleteMutation.isPending}
        />
        
        <ColumnControl
          columns={defaultColumns}
          visibleColumns={tableData.visibleColumns}
          onVisibleColumnsChange={tableData.setVisibleColumns}
        />
      </div>

      {/* 数据表格 */}
      <DataTable
        data={tableData.data?.records || []}
        columns={tableData.visibleColumns}
        loading={tableData.loading}
        error={tableData.error}
        selectedIds={tableData.selectedIds}
        onSelectAll={tableData.handleSelectAll}
        onSelectOne={tableData.handleSelectOne}
        getRowId={(record) => record.id}
        renderCell={renderCell}
        renderActions={renderActions}
      />

      {/* 分页 */}
      <Pagination
        current={queryParams.pageNum}
        pageSize={queryParams.pageSize}
        total={tableData.data?.total || 0}
        onChange={(pageNum, pageSize) => 
          updateParams({ pageNum, pageSize })
        }
      />

      {/* 表单对话框 */}
      <Dialog open={crudActions.isFormOpen} onOpenChange={crudActions.setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {crudActions.editingItem ? '编辑#(tableComment)' : '新增#(tableComment)'}
            </DialogTitle>
          </DialogHeader>
          
          <#(entityClassName)Form
            initialData={crudActions.editingItem}
            onSubmit={crudActions.handleFormSubmit}
            onCancel={crudActions.handleFormCancel}
            loading={crudActions.createMutation.isPending || crudActions.updateMutation.isPending}
          />
        </DialogContent>
      </Dialog>

      {/* 导入对话框 */}
      <ImportDialog
        open={crudActions.isImportOpen}
        onOpenChange={crudActions.setIsImportOpen}
        onImport={crudActions.handleImport}
        loading={crudActions.importMutation.isPending}
        title="导入#(tableComment)"
        description="请选择要导入的Excel文件"
      />

      {/* 删除确认对话框 */}
      <#(entityClassName)DeleteDialog />
    </div>
  )
}