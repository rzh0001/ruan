'use client'

import React, { ReactNode } from 'react'
import { DataTable, type TableColumn } from '@/components/DataTable'

/**
 * 简化的数据表格组件
 * 
 * 基于 DataTable 组件，提供更简单的接口
 * 主要特点：
 * - 无分页功能，显示所有数据
 * - 列配置更简单
 * - 适合数据量较小的场景
 * - 支持内联编辑等高级功能
 */

export interface SimpleTableColumn {
  key: string
  label: string
  visible: boolean
  width?: string
  align?: 'left' | 'center' | 'right'
}

interface SimpleDataTableProps<T> {
  // 数据
  data: T[]
  columns: SimpleTableColumn[]
  loading?: boolean
  error?: Error | null
  loadingText?: string
  
  // 选择功能
  selectedIds?: number[]
  onSelectAll?: (checked: boolean) => void
  onSelectOne?: (id: number, checked: boolean) => void
  getRowId: (item: T) => number
  
  // 渲染函数
  renderCell: (item: T, columnKey: string) => ReactNode
  renderActions?: (item: T) => ReactNode
  
  // 其他配置
  showSelection?: boolean
  showActions?: boolean
  emptyText?: string
  onRetry?: () => void
  
  // 滚动模式配置
  scrollMode?: 'fixed' | 'auto'
}

export function SimpleDataTable<T>({
  data,
  columns,
  loading,
  error,
  loadingText = '加载中...',
  selectedIds = [],
  onSelectAll,
  onSelectOne,
  getRowId,
  renderCell,
  renderActions,
  showSelection = true,
  showActions = true,
  emptyText = '暂无数据',
  onRetry,
  scrollMode = 'auto', // 简单表格默认使用自适应高度
}: SimpleDataTableProps<T>) {
  // 将 SimpleTableColumn 转换为 TableColumn
  const tableColumns: TableColumn[] = columns.map(col => ({
    key: col.key,
    label: col.label,
    visible: col.visible,
    width: col.width,
    align: col.align,
  }))

  return (
    <DataTable
      data={data}
      columns={tableColumns}
      loading={loading}
      error={error}
      loadingText={loadingText}
      selectedIds={selectedIds}
      onSelectAll={onSelectAll}
      onSelectOne={onSelectOne}
      getRowId={getRowId}
      renderCell={renderCell}
      renderActions={renderActions}
      showSelection={showSelection}
      showActions={showActions}
      emptyText={emptyText}
      onRetry={onRetry}
      scrollMode={scrollMode}
    />
  )
}