'use client'

import React, { ReactNode, memo } from 'react'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { TableDataState } from './DataState'

/**
 * 通用数据表格组件
 * 
 * 封装常见的表格功能：
 * - 列显示控制
 * - 行选择
 * - 加载状态
 * - 空数据状态
 * - 错误状态
 */

export interface TableColumn {
  key: string
  label: string
  visible: boolean
  width?: string
  align?: 'left' | 'center' | 'right'
}

// 将表头提取为独立组件，使用memo防止重新渲染
const DataTableHeader = memo(function DataTableHeader({
  columns,
  showSelection,
  showActions,
  isAllSelected,
  onSelectAll,
  loading,
  dataLength
}: {
  columns: TableColumn[]
  showSelection: boolean
  showActions: boolean
  isAllSelected: boolean
  onSelectAll?: (checked: boolean) => void
  loading: boolean
  dataLength: number
}) {
  const visibleColumns = columns.filter(col => col.visible)
  
  return (
    <TableHeader>
      <TableRow className="h-10">
        {/* 选择列 */}
        {showSelection && (
          <TableHead className="w-12 pl-6 py-2">
            <Checkbox
              checked={isAllSelected}
              onCheckedChange={onSelectAll}
              disabled={loading || dataLength === 0}
            />
          </TableHead>
        )}
        
        {/* 数据列 */}
        {visibleColumns.map(column => (
          <TableHead 
            key={column.key} 
            className="py-2 px-3 whitespace-nowrap"
            style={{ 
              width: column.width,
              textAlign: column.align || 'left'
            }}
          >
            {column.label}
          </TableHead>
        ))}
        
        {/* 操作列 - 固定在右侧 */}
        {showActions && (
          <TableHead className="text-center py-2 sticky right-0 bg-white border-l shadow-lg z-10 w-16 whitespace-nowrap">
            操作
          </TableHead>
        )}
      </TableRow>
    </TableHeader>
  )
}, (prevProps, nextProps) => {
  // 自定义比较函数：只有当列配置真正改变时才重新渲染
  // 忽略loading和dataLength的变化，避免因为数据加载导致表头重新渲染
  return (
    JSON.stringify(prevProps.columns) === JSON.stringify(nextProps.columns) &&
    prevProps.showSelection === nextProps.showSelection &&
    prevProps.showActions === nextProps.showActions &&
    prevProps.isAllSelected === nextProps.isAllSelected &&
    prevProps.onSelectAll === nextProps.onSelectAll
  )
})

interface DataTableProps<T> {
  // 数据
  data: T[]
  columns: TableColumn[]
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
  scrollMode?: 'fixed' | 'auto' // 'fixed' 为固定高度内部滚动，'auto' 为自适应高度页面滚动
}

export function DataTable<T>({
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
  scrollMode = 'fixed', // 默认使用固定高度模式
}: DataTableProps<T>) {
  const visibleColumns = columns.filter(col => col.visible)
  
  // 使用useMemo优化isAllSelected计算，避免不必要的重新渲染
  const isAllSelected = React.useMemo(() => {
    return data.length > 0 && selectedIds.length === data.length
  }, [data.length, selectedIds.length])

  // 计算总列数（选择列 + 数据列 + 操作列）
  const totalColumns = (showSelection ? 1 : 0) + visibleColumns.length + (showActions ? 1 : 0)

  // 根据滚动模式选择不同的容器样式
  const containerClassName = scrollMode === 'fixed' 
    ? "overflow-x-auto max-h-[calc(100vh-280px)] min-h-[400px] relative"
    : "overflow-x-auto relative"

  return (
    <div className="border rounded-lg bg-white overflow-hidden relative">
      {/* 加载遮罩 */}
      {loading && (
        <div className="absolute inset-0 bg-white bg-opacity-75 flex items-center justify-center z-20">
          <div className="flex items-center space-x-2">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600"></div>
            <span className="text-gray-600">{loadingText}</span>
          </div>
        </div>
      )}
      
      {/* 表格容器 - 根据滚动模式调整样式 */}
      <div className={containerClassName}>
        <Table className="[&_tr]:h-12 w-full">
          <DataTableHeader
            columns={columns}
            showSelection={showSelection}
            showActions={showActions}
            isAllSelected={isAllSelected}
            onSelectAll={onSelectAll}
            loading={loading || false}
            dataLength={data.length}
          />
          
          <TableBody>
            <TableDataState
              colSpan={totalColumns}
              loading={loading}
              error={error}
              empty={data.length === 0}
              emptyText={emptyText}
              loadingText={loadingText}
              onRetry={onRetry}
            >
              {data.map((item) => {
                const rowId = getRowId(item)
                return (
                  <TableRow key={rowId} className="h-12 hover:bg-gray-50">
                    {/* 选择列 */}
                    {showSelection && (
                      <TableCell className="pl-6 py-2 w-12">
                        <Checkbox
                          checked={selectedIds.includes(rowId)}
                          onCheckedChange={(checked) => onSelectOne?.(rowId, checked as boolean)}
                        />
                      </TableCell>
                    )}
                    
                    {/* 数据列 */}
                    {visibleColumns.map(column => (
                      <TableCell 
                        key={column.key}
                        style={{ 
                          textAlign: column.align || 'left',
                          width: column.width,
                          minWidth: column.width || '100px'
                        }}
                        className="py-2 px-3 whitespace-nowrap overflow-hidden text-ellipsis"
                        title={String(renderCell(item, column.key))}
                      >
                        {renderCell(item, column.key)}
                      </TableCell>
                    ))}
                    
                    {/* 操作列 - 固定在右侧 */}
                    {showActions && (
                      <TableCell className="text-center py-2 sticky right-0 bg-white border-l shadow-lg z-10 w-16 whitespace-nowrap h-12">
                        {renderActions?.(item)}
                      </TableCell>
                    )}
                  </TableRow>
                )
              })}
            </TableDataState>
          </TableBody>
        </Table>
      </div>
    </div>
  )
}