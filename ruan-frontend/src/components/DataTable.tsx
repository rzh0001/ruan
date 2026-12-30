'use client'

import React, { ReactNode, memo, useCallback } from 'react'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Table,
  TableBody,
  TableCell,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { DictLabel } from '@/components/DictLabel'
import { TableDataState } from './DataState'
import {
  SortableTableHead,
  nextSortState,
  sortRowsByKey,
  type TableSortState,
} from './TableSortHead'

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

/** 选择列（复选框）固定宽度：48px，由 <colgroup><col> 声明，表头与行统一 */
const SELECTION_COLUMN_WIDTH = 48
/** 操作列固定宽度：64px */
const ACTION_COLUMN_WIDTH = 64
/** 未配置 width 的数据列在窄屏下的默认最小宽度，避免横向滚动时被压到不可读 */
const AUTO_COLUMN_MIN_WIDTH = 120

/**
 * 把调用方传入的列宽（`"150"` 或 `"150px"`，也兼容 `"10rem"` 等 CSS 长度）归一化成 CSS 宽度值。
 *
 * 列宽通过 <colgroup><col style={{width}}> 声明；无单位的纯数字（如 `"150"`）不是合法
 * CSS 长度，直接写进 style 会被浏览器忽略并回退为 auto，因此这里补上 `px`。
 */
export function normalizeColumnWidth(width?: string): string | undefined {
  const trimmed = width?.trim()
  if (!trimmed) return undefined
  if (/^\d+(\.\d+)?$/.test(trimmed)) return `${trimmed}px`
  return trimmed
}

/**
 * 表格 `<col>` 的宽度声明。
 *
 * table-layout: fixed 下整列宽度只由 `<colgroup><col>` 决定；单元格上的 max-width 会被
 * 浏览器忽略，且 w-full 时剩余空间按列比例放大，会导致 48 / 64px 的选择列、操作列在
 * 宽屏下被拉宽。这里每列用 `<col>` 显式声明宽度，表格用 width:100% + minWidth
 * 按用户屏幕宽度自适应：宽屏等比伸展铺满，窄屏维持设计宽度并横向滚动，操作列 sticky 吸附右侧。
 */
function colWidthStyle(width?: string): React.CSSProperties | undefined {
  return width ? { width } : undefined
}

/**
 * 表格布局声明：
 * - table-layout: fixed：列宽由 <colgroup><col> 决定，单元格内容不再撑宽列；
 * - width: 100%：表格撑满父容器；列宽之和超过容器时由外层 overflow-x-auto 横向滚动，
 *   滚动范围由 minWidth 保证。
 * - minWidth：选择列 48 + 各数据列最小宽度 + 操作列 64，保证窄屏下不被压缩。
 */
const TABLE_BASE_STYLE: React.CSSProperties = {
  tableLayout: 'fixed',
  width: '100%',
}

/**
 * 把列宽声明解析成像素数：支持 `"150"` / `"150px"`（与 normalizeColumnWidth 一致）；
 * 百分数、rem/em 等无法预知像素的列返回 null。
 */
function parseColumnWidthPx(width?: string): number | null {
  const normalized = normalizeColumnWidth(width)
  if (!normalized) return null
  const pxMatch = /^(\d+(?:\.\d+)?)px$/.exec(normalized)
  if (pxMatch) return Number(pxMatch[1])
  return null
}

/**
 * 按用户屏幕宽度自适应计算各数据列 <col> 宽度与表格 minWidth：
 * - 全部可见数据列都配置了可解析为 px 的宽度时，写纯百分比 `wᵢ / Σw × 100%`
 *   （Chrome 对 <col> 中的 calc() 百分比表达式会退化为均分，故不用 calc）：
 *   宽屏（容器 ≥ minWidth）时所有列等比伸展铺满；窄屏（容器 < minWidth）时
 *   minWidth 兜底，各列还原为配置宽度并触发横向滚动，操作列 sticky 吸附右侧。
 * - 存在未配置 width 的列时，定宽列保持配置值、auto 列不写宽度吸收剩余空间，
 *   minWidth 为每个 auto 列计入 AUTO_COLUMN_MIN_WIDTH 下限，避免窄屏被压扁。
 */
function computeColumnLayout(
  columns: TableColumn[],
  showSelection: boolean,
  showActions: boolean,
): { colWidths: Array<string | undefined>; minWidth: number } {
  const visibleColumns = columns.filter(col => col.visible)
  const parsedPx = visibleColumns.map(col => parseColumnWidthPx(col.width))
  const allPx = visibleColumns.length > 0 && parsedPx.every(px => px !== null)
  const totalPx = allPx ? parsedPx.reduce((sum, px) => sum + (px as number), 0) : 0

  const colWidths = visibleColumns.map((col, index) => {
    if (allPx && totalPx > 0) {
      return `${Number(((parsedPx[index] as number) / totalPx * 100).toFixed(4))}%`
    }
    return normalizeColumnWidth(col.width)
  })

  const dataMinWidth = visibleColumns.reduce((sum, col, index) => {
    if (allPx) return sum + (parsedPx[index] as number)
    const px = parsedPx[index]
    if (px !== null) return sum + px
    return sum + (normalizeColumnWidth(col.width) === undefined ? AUTO_COLUMN_MIN_WIDTH : 0)
  }, 0)

  const minWidth = (showSelection ? SELECTION_COLUMN_WIDTH : 0)
    + dataMinWidth
    + (showActions ? ACTION_COLUMN_WIDTH : 0)

  return { colWidths, minWidth }
}

/**
 * 列宽声明：<colgroup><col> 与表格列一一对应（选择列 48px → 可见数据列 → 操作列 64px）。
 * 全定宽表格的数据列按配置比例写百分比；未配置 width 的列不写 style，吸收剩余空间。
 */
function DataTableColGroup({
  columns,
  colWidths,
  showSelection,
  showActions,
}: {
  columns: TableColumn[]
  colWidths: Array<string | undefined>
  showSelection: boolean
  showActions: boolean
}) {
  const visibleColumns = columns.filter(col => col.visible)
  return (
    <colgroup>
      {showSelection && <col style={{ width: SELECTION_COLUMN_WIDTH }} />}
      {visibleColumns.map((column, index) => (
        <col key={column.key} style={colWidthStyle(colWidths[index])} />
      ))}
      {showActions && <col style={{ width: ACTION_COLUMN_WIDTH }} />}
    </colgroup>
  )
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
  stickyHeader,
  sort,
  onSort,
}: {
  columns: TableColumn[]
  showSelection: boolean
  showActions: boolean
  isAllSelected: boolean
  onSelectAll?: (checked: boolean) => void
  loading: boolean
  dataLength: number
  stickyHeader: boolean
  sort: TableSortState | null
  onSort: (key: string) => void
}) {
  const visibleColumns = columns.filter(col => col.visible)
  
  return (
    <TableHeader className={stickyHeader ? 'sticky top-0 z-20 bg-card' : undefined}>
      <TableRow>
        {/* 选择列：整列宽度由 <colgroup><col> 声明，表头只负责居中复选框 */}
        {showSelection && (
          <SortableTableHead className="p-0 text-center">
            <div className="flex items-center justify-center">
              <Checkbox
                checked={isAllSelected}
                onCheckedChange={onSelectAll}
                disabled={loading || dataLength === 0}
              />
            </div>
          </SortableTableHead>
        )}

        {/* 数据列：列宽由 <colgroup><col> 声明，表头不再重复写 width */}
        {visibleColumns.map(column => (
          <SortableTableHead
            key={column.key}
            sortKey={column.key}
            sort={sort}
            onSort={onSort}
          >
            {column.label}
          </SortableTableHead>
        ))}

        {/* 操作列 - 固定在右侧 */}
        {showActions && (
          <SortableTableHead className="sticky right-0 bg-card shadow-sm z-30 text-center">
            操作
          </SortableTableHead>
        )}
      </TableRow>
    </TableHeader>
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
  const { colWidths, minWidth } = computeColumnLayout(columns, showSelection, showActions)
  const [sort, setSort] = React.useState<TableSortState | null>(null)
  const handleSort = useCallback((key: string) => {
    setSort(current => nextSortState(current, key))
  }, [])
  const sortedData = React.useMemo(() => sortRowsByKey(data, sort), [data, sort])
  
  // 使用useMemo优化isAllSelected计算，避免不必要的重新渲染
  const isAllSelected = React.useMemo(() => {
    return sortedData.length > 0 && selectedIds.length === sortedData.length
  }, [sortedData.length, selectedIds.length])

  // 计算总列数（选择列 + 数据列 + 操作列）
  const totalColumns = (showSelection ? 1 : 0)
    + visibleColumns.length
    + (showActions ? 1 : 0)

  // 表格宽度声明：width:100% 按屏幕等比伸展；minWidth 为最小设计宽度之和，
  // 列宽之和超过容器时由外层 overflow-x-auto 横向滚动，操作列 sticky 吸附右侧。
  const tableStyle: React.CSSProperties = {
    ...TABLE_BASE_STYLE,
    minWidth,
  }

  // 根据滚动模式选择不同的容器样式
  const containerClassName = scrollMode === 'fixed'
    ? "data-table-scroll overflow-x-auto max-h-[calc(100vh-280px)] relative rounded-t-(--radius-ui-card)"
    : `data-table-scroll relative rounded-t-(--radius-ui-card) ${data.length > 10 ? 'pb-[38px]' : ''}`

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
        {/* table-fixed + width:100% + minWidth（各列最小宽度之和）：
            屏幕够宽时等比伸展铺满，不够宽时维持设计宽度并横向滚动，操作列 sticky 吸附右侧。 */}
        <Table
          className="table-fixed [&_tbody>tr:last-child]:border-b-0"
          style={tableStyle}
        >
          <DataTableColGroup
            columns={columns}
            colWidths={colWidths}
            showSelection={showSelection}
            showActions={showActions}
          />
          <DataTableHeader
            columns={columns}
            showSelection={showSelection}
            showActions={showActions}
            isAllSelected={isAllSelected}
            onSelectAll={onSelectAll}
            loading={loading || false}
            dataLength={data.length}
            stickyHeader={scrollMode === 'fixed'}
            sort={sort}
            onSort={handleSort}
          />
          
          <TableBody>
            <TableDataState
              colSpan={totalColumns}
              loading={loading}
              error={error}
              empty={sortedData.length === 0}
              emptyText={emptyText}
              loadingText={loadingText}
              onRetry={onRetry}
            >
              {sortedData.map((item) => {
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
                    {/* 选择列：列宽由 <colgroup><col> 声明，单元格不再重复写 width */}
                    {showSelection && (
                      <TableCell className="p-0 text-center border-r border-border/60">
                        <div className="flex items-center justify-center">
                          <Checkbox
                            checked={selectedIds.includes(rowId)}
                            onCheckedChange={(checked) => onSelectOne?.(rowId, checked as boolean)}
                          />
                        </div>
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
                          style={{ textAlign: column.align || 'center' }}
                          className="py-1.5 px-2.5 whitespace-nowrap overflow-hidden text-ellipsis border-r border-border/60 last:border-r-0"
                          title={titleText}
                        >
                          {cellContent}
                        </TableCell>
                      )
                    })}

                    
                    {/* 操作列 - 固定在右侧（宽度由 <colgroup><col> 声明为 64px） */}
                    {showActions && (
                      <TableCell className="text-center sticky right-0 bg-card shadow-sm z-10 whitespace-nowrap py-1 px-2">
                        <div className="flex items-center justify-center">
                          {renderActions?.(item)}
                        </div>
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
