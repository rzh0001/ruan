'use client'

import { useState, useMemo } from 'react'
import { Plus } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { useSysDeptTableData } from './sysDept.hooks'
import type { SysDept, SysDeptQueryDto } from './sysDept.types'

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'deptName',
    label: '部门名称',
    type: 'text',
    placeholder: '请输入部门名称',
    width: '160px',
  },
  {
    key: 'deptCode',
    label: '部门编码',
    type: 'text',
    placeholder: '请输入部门编码',
    width: '160px',
  },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    options: commonStatusOptions.enableDisable,
    placeholder: '请选择状态',
    width: '120px',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px' },
  { key: 'deptName', label: '部门名称', visible: true, width: '200px' },
  { key: 'deptCode', label: '部门编码', visible: true, width: '120px' },
  { key: 'parentDeptName', label: '上级部门', visible: true, width: '150px' },
  { key: 'deptLevel', label: '层级', visible: true, width: '80px' },
  { key: 'status', label: '状态', visible: true, width: '100px', align: 'center' },
  { key: 'sortOrder', label: '排序', visible: true, width: '80px' },
  { key: 'phone', label: '联系电话', visible: true, width: '120px' },
  { key: 'email', label: '邮箱', visible: true, width: '150px' },
  { key: 'created', label: '创建时间', visible: true, width: '150px' },
]

interface SysDeptListPanelProps {
  selectedDeptId: number | null
  onEdit?: (dept: SysDept) => void
  onDelete?: (dept: SysDept) => void
  onAdd?: (parentId?: number) => void
}

export function SysDeptListPanel({ 
  selectedDeptId, 
  onEdit, 
  onDelete, 
  onAdd 
}: SysDeptListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams<SysDeptQueryDto>({
    pageNum: 1,
    pageSize: 50, // 部门数据通常不会太多，使用较大的分页
  })

  // 表格数据管理
  const {
    data,
    loading,
    error,
    updateParams: updateTableParams,
  } = useSysDeptTableData(queryParams)

  // 同步URL参数和表格参数
  const handleParamsUpdate = (newParams: Partial<SysDeptQueryDto>) => {
    updateParams(newParams)
    updateTableParams(newParams)
  }

  // 列控制状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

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
        return record.created ? new Date(record.created).toLocaleDateString() : '-'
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
      onEdit={() => onEdit?.(record)}
      onDelete={() => onDelete?.(record)}
      showView={false} // 部门不需要查看详情
    />
  )

  return (
    <div className="h-full flex flex-col space-y-4">
      {/* 搜索表单和操作按钮 */}
      <div className="flex items-center justify-between gap-4 p-4 border-b border-gray-200">
        <SearchForm
          fields={searchFields}
          onSearch={handleParamsUpdate}
          onReset={() => handleParamsUpdate({ pageNum: 1, pageSize: queryParams.pageSize })}
          loading={loading}
        />
        
        <div className="flex items-center space-x-2">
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
          
          <Button 
            onClick={() => onAdd?.(0)}
            size="sm"
          >
            <Plus className="mr-2 h-4 w-4" />
            新增部门
          </Button>
        </div>
      </div>

      {/* 数据表格 */}
      <div className="flex-1 px-4">
        <DataTable
          data={data || []}
          columns={visibleColumns}
          loading={loading}
          error={error}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
          showSelection={false} // 部门管理不需要批量选择
          emptyText="暂无部门数据"
        />
      </div>

      {/* 底部统计信息 */}
      {data && data.length > 0 && (
        <div className="p-4 border-t border-gray-200 bg-gray-50">
          <div className="flex items-center justify-between text-sm text-gray-600">
            <span>共 {data.length} 个部门</span>
            <span>
              启用: {data.filter((d: SysDept) => d.status === 1).length} | 
              禁用: {data.filter((d: SysDept) => d.status === 0).length}
            </span>
          </div>
        </div>
      )}
    </div>
  )
}