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
import { DictLabel } from '@/components/DictLabel'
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
  /**
   * 声明该列为字典列：DataTable 会用 DictLabel 自动把原始码值渲染为字典标签，
   * 页面无需再在 renderCell 里写 switch 分支。
   * 优先传 DICT 常量（带类型提示）。
   */
  dictCode?: string
  /** 字典列渲染模式：text 普通文本 / badge 标签（默认 badge）。 */
  dictMode?: 'text' | 'badge'
}

// 将表头提取为独立组件，使用memo防止重新渲染
const DataTableHeader = memo(function DataTableHeader({
  columns,
  showSelection,
  showActions,
  isAllSelected,
  onSelectAll,
  loading,
  dataLength,
  stickyHeader
}: {
  columns: TableColumn[]
  showSelection: boolean
  showActions: boolean
  isAllSelected: boolean
  onSelectAll?: (checked: boolean) => void
  loading: boolean
  dataLength: number
  stickyHeader: boolean
}) {
  const visibleColumns = columns.filter(col => col.visible)
  
  return (
    <TableHeader className={stickyHeader ? 'sticky top-0 z-20 bg-card' : undefined}>
      <TableRow>
        {/* 选择列 */}
        {showSelection && (
          <TableHead className="w-12 pl-4 py-1.5">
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
            className="py-1.5 px-2.5 whitespace-nowrap"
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
          <TableHead className="text-center py-1.5 sticky right-0 bg-card border-l shadow-sm z-30 w-16 whitespace-nowrap">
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
    prevProps.onSelectAll === nextProps.onSelectAll &&
    prevProps.stickyHeader === nextProps.stickyHeader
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
  selectedIds?: string[]
  onSelectAll?: (checked: boolean) => void
  onSelectOne?: (id: string, checked: boolean) => void
  getRowId: (item: T) => string
  
  // 渲染函数
  renderCell: (item: T, columnKey: string) => ReactNode
  renderActions?: (item: T) => ReactNode
  
  // 其他配置
  showSelection?: boolean
  showActions?: boolean
  emptyText?: string
  onRetry?: () => void
  onRowDoubleClick?: (item: T) => void
  
  // 滚动模式配置
  scrollMode?: 'fixed' | 'auto' // 'fixed' 为固定高度内部滚动，'auto' 为自适应高度页面滚动

  /** 表格底部内容（如分页），会与表格合并为同一张卡片 */
  footer?: ReactNode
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
  onRowDoubleClick,
  scrollMode = 'fixed', // 默认使用固定高度模式
  footer,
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
    ? "data-table-scroll overflow-x-auto max-h-[calc(100vh-280px)] relative rounded-t-(--radius-ui-card)"
    : `data-table-scroll overflow-x-auto relative rounded-t-(--radius-ui-card) ${data.length > 10 ? 'pb-[38px]' : ''}`

  return (
    <div className="border bg-card relative flex flex-col rounded-(--radius-ui-card)">
      {/* 加载遮罩 */}
      {loading && (
        <div className="absolute inset-0 bg-card/75 flex items-center justify-center z-40">
          <div className="flex items-center space-x-2">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-primary"></div>
            <span className="text-muted-foreground">{loadingText}</span>
          </div>
        </div>
      )}
      
      {/* 表格容器 - 根据滚动模式调整样式 */}
      <div className={containerClassName} data-scroll-mode={scrollMode}>
        <Table className="w-full [&_tbody>tr:last-child]:border-b-0">
          <DataTableHeader
            columns={columns}
            showSelection={showSelection}
            showActions={showActions}
            isAllSelected={isAllSelected}
            onSelectAll={onSelectAll}
            loading={loading || false}
            dataLength={data.length}
            stickyHeader={scrollMode === 'fixed'}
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
                  <TableRow
                    key={rowId}
                    className="h-8 hover:bg-muted/50"
                    onDoubleClick={(event) => {
                      const target = event.target as HTMLElement
                      // 双击复选框、操作按钮或链接时不应查看详情
                      if (target.closest('button, input, a')) return
                      onRowDoubleClick?.(item)
                    }}
                  >
                    {/* 选择列 */}
                    {showSelection && (
                      <TableCell className="pl-4 py-1.5 w-12">
                        <Checkbox
                          checked={selectedIds.includes(rowId)}
                          onCheckedChange={(checked) => onSelectOne?.(rowId, checked as boolean)}
                        />
                      </TableCell>
                    )}
                    
                    {/* 数据列：声明了 dictCode 的列由 DictLabel 统一渲染，其余走页面 renderCell */}
                    {visibleColumns.map(column => {
                      const rawValue = (item as Record<string, unknown>)[column.key] as
                        | string | number | undefined | null
                      const isDictColumn = Boolean(column.dictCode)
                      const cellContent = isDictColumn ? (
                        <DictLabel
                          dictCode={column.dictCode as string}
                          value={rawValue}
                          mode={column.dictMode ?? 'badge'}
                          useTagColor={true}
                        />
                      ) : (
                        renderCell(item, column.key)
                      )
                      const titleText = isDictColumn
                        ? rawValue === undefined || rawValue === null ? '' : String(rawValue)
                        : String(renderCell(item, column.key))
                      return (
                        <TableCell
                          key={column.key}
                          style={{
                            textAlign: column.align || 'left',
                            width: column.width,
                            minWidth: column.width || '100px'
                          }}
                          className="py-1.5 px-2.5 whitespace-nowrap overflow-hidden text-ellipsis"
                          title={titleText}
                        >
                          {cellContent}
                        </TableCell>
                      )
                    })}
                    
                    {/* 操作列 - 固定在右侧 */}
                    {showActions && (
                      <TableCell className="text-center sticky right-0 bg-card border-l shadow-sm z-10 w-16 whitespace-nowrap">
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
      {footer}
    </div>
  )
}
