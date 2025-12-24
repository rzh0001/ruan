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
import { 
  downloadExcel, 
  generateTimestampFilename,
} from '@/modules/commons/utils/import-export'

import { useSysDeptTableData, useCreateSysDept, useUpdateSysDept, useDeleteSysDept, useBatchDeleteSysDepts, useImportSysDepts, useDeptTree } from './sysDept.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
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
    key: 'parentId',
    label: '上级部门',
    type: 'text',
    placeholder: '',
  },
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
  { key: 'deptCode', label: '部门编码', visible: true, width: ''},
  { key: 'parentDeptName', label: '上级部门', visible: true, width: '150px'},
  { key: 'deptLevel', label: '层级', visible: true, width: '80px'},
  { key: 'status', label: '状态', visible: true, width: '', align: 'center'},
  { key: 'sortOrder', label: '显示顺序', visible: true, width: ''},
  { key: 'phone', label: '联系电话', visible: true, width: '120px'},
  { key: 'email', label: '邮箱', visible: true, width: '150px'},
  { key: 'created', label: '创建时间', visible: true, width: '160px'},
]

// 创建专用的删除对话框
const SysDeptDeleteDialog = createDeleteDialog<SysDept>('default')

interface SysDeptListPageProps {
  selectedDeptId?: number | null
  onEdit?: (dept: SysDept) => void
  onDelete?: (dept: SysDept) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void // 添加清除选择的回调
}

export function SysDeptListPage({ 
  selectedDeptId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: SysDeptListPageProps) {
  // 定义默认查询参数
  const defaultQueryParams: SysDeptQueryDto = {
    pageNum: 1,
    pageSize: 10,
    parentId: undefined,
    deptName: '',
    deptCode: '',
    status: undefined,
  }

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(defaultQueryParams)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedDeptId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedDeptId || undefined,
      })
    }
  }, [selectedDeptId])

  // 表格数据管理
  const {
    data,
    total,
    loading,
    error,
    updateParams: updateTableParams,
  } = useSysDeptTableData(queryParams)

  // 获取树数据用于查找部门名称
  const { data: treeData } = useDeptTree()

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Partial<SysDeptQueryDto>) => {
    updateParams(newParams)
    updateTableParams(newParams)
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

  // 获取父部门名称
  const getParentDeptName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级部门'
    if (!data) return '-'
    
    const parent = data.find((dept: SysDept) => dept.id === parentId)
    return parent ? parent.deptName : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: SysDept, columnKey: string) => {
    switch (columnKey) {
      case 'id':
        return <span className="font-mono text-sm">{record.id}</span>
      case 'deptName':
        return (
          <div className="flex items-center space-x-2">
            <span className="font-medium">{record.deptName}</span>
            {record.deptCode && (
              <span className="px-1.5 py-0.5 text-xs bg-gray-100 text-gray-600 rounded">
                {record.deptCode}
              </span>
            )}
          </div>
        )
      case 'parentDeptName':
        return getParentDeptName(record.parentId)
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
      case 'email':
        return (
          <span className="max-w-[150px] truncate block" title={record.email}>
            {record.email || '-'}
          </span>
        )
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: SysDept) => (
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

  // 获取当前选中部门的名称（用于显示过滤状态）
  const getSelectedDeptName = () => {
    if (!selectedDeptId || !treeData) return null
    
    // 从树数据中递归查找部门名称
    const findDeptName = (depts: any[], targetId: number): string | null => {
      for (const dept of depts) {
        if (dept.id === targetId) {
          return dept.deptName
        }
        if (dept.children && dept.children.length > 0) {
          const childName = findDeptName(dept.children, targetId)
          if (childName) return childName
        }
      }
      return null
    }
    
    return findDeptName(treeData, selectedDeptId) || `部门ID: ${selectedDeptId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedDeptId && (
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-1 mb-4">
          <div className="flex items-center justify-between ml-2">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
                当前查看：{getSelectedDeptName()} 下的子部门
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有部门
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有部门
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams} // 传递URL参数作为初始值
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时清空所有搜索字段，只保留分页参数和parentId（如果有选中的部门）
            const resetParams = {
              pageNum: 1,
              pageSize: queryParams.pageSize,
              parentId: selectedDeptId || undefined,
              deptName: '',
              deptCode: '',
              status: undefined,
            }
            handleParamsUpdate(resetParams)
          }}
          loading={loading}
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
      </div>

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
                  <label className="text-sm font-medium text-gray-500">部门编码</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptCode || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">上级部门</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {getParentDeptName(detailItem.parentId)}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">部门层级</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptLevel || '-'}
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
                <div>
                  <label className="text-sm font-medium text-gray-500">显示顺序</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.sortOrder || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">联系电话</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.phone || '-'}
                  </p>
                </div>
                <div className="col-span-2">
                  <label className="text-sm font-medium text-gray-500">邮箱</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.email || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">创建时间</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.created ? new Date(detailItem.created).toLocaleString() : '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">创建人</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.createdBy || '-'}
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