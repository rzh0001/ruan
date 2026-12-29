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
 * table-layout: fixed 下整列宽度只由 `<colgroup><col>`（或首行单元格的 width）决定；
 * 单元格上的 max-width 会被浏览器忽略，且 w-full 时剩余空间按列比例放大，
 * 导致 48 / 64px 的选择列、操作列在宽屏下被拉宽。这里每列用 `<col>` 显式声明宽度，
 * 表格用 width:100% + minWidth（各列宽之和，见 DataTable 内 tableStyle）撑满父容器。
 * 存在未配置 width 的数据列时，剩余空间只分配给这些 auto 列；全部列都定宽时把最宽的
 * 可见数据列放开为 auto 吸收剩余空间（不插入空白占位列），选择列 48 / 操作列 64 始终精确。
 * 总和大于容器宽度时由外层 overflow-x-auto 横向滚动；固定列（48 / 64）始终精确。
 */
function colWidthStyle(width?: string): React.CSSProperties | undefined {
  return width ? { width } : undefined
}

/**
 * 表格布局声明：
 * - table-layout: fixed：列宽由 <colgroup><col> 决定，单元格内容不再撑宽列；
 * - width: 100%：表格撑满父容器（表格暂时按内容宽度收缩；列宽之和超过容器时由
 *   外层 overflow-x-auto 横向滚动，滚动范围由 minWidth 保证）。
 * - minWidth：各 <col> 宽度之和，避免窄屏下表格被压得比列宽总和还窄。
 *   固定列（选择列 48px、操作列 64px、显式配置 width 的数据列）保持精确宽度，
 *   剩余空间只由未配置 width 的列吸收；全部列都定宽时由最宽的可见数据列吸收。
 */
const TABLE_BASE_STYLE: React.CSSProperties = {
  tableLayout: 'fixed',
  width: '100%',
}

/**
 * 把列宽声明解析成像素数：支持 `"150"` / `"150px"`（与 normalizeColumnWidth 一致）
 * 以及百分数（按表格 width:100% 的容器宽度计算无法预知的，不参与 minWidth 求和），
 * 其它带单位值（rem/em 等）返回 null，由浏览器自行计算列宽。
 */
function parseColumnWidthPx(width?: string): number | null {
  const normalized = normalizeColumnWidth(width)
  if (!normalized) return null
  const pxMatch = /^(\d+(?:\.\d+)?)px$/.exec(normalized)
  if (pxMatch) return Number(pxMatch[1])
  if (/^\d+(\.\d+)?%$/.test(normalized)) return null
  return null
}

/**
 * 计算表格 minWidth：各 <col> 宽度之和（未配置或无法换算为像素的列不参与）。
 * 固定列 48 / 64 与显式 width 的数据列都计入，保证窄屏下它们不被压缩。
 */
function computeTableMinWidth(
  columns: TableColumn[],
  showSelection: boolean,
  showActions: boolean,
): number {
  const visibleColumns = columns.filter(col => col.visible)
  const widths: number[] = []
  if (showSelection) widths.push(SELECTION_COLUMN_WIDTH)
  visibleColumns.forEach(column => {
    const px = parseColumnWidthPx(column.width)
    if (px !== null) widths.push(px)
  })
  if (showActions) widths.push(ACTION_COLUMN_WIDTH)
  return widths.reduce((sum, width) => sum + width, 0)
}

/**
 * 选出吸收剩余空间的弹性数据列：
 * - 已有未配置 width 的可见列 → 返回 null（由这些 auto 列自然吸收）；
 * - 全部可见列都定宽 → 返回配置宽度最大的列 key（并列取第一个），该列不写 <col> 宽度，
 *   由 table-fixed 把剩余空间分配给它；不插入不可见占位列，避免出现"操作列左侧空白带"，
 *   操作列 64px 仍由 <col> 精确声明，不会被拉宽。
 */
function pickFlexColumnKey(columns: TableColumn[]): string | null {
  const visibleColumns = columns.filter(col => col.visible)
  if (visibleColumns.length === 0) return null
  if (visibleColumns.some(col => normalizeColumnWidth(col.width) === undefined)) return null
  let flexKey = visibleColumns[0].key
  let maxPx = -1
  for (const column of visibleColumns) {
    const px = parseColumnWidthPx(column.width) ?? 0
    if (px > maxPx) {
      maxPx = px
      flexKey = column.key
    }
  }
  return flexKey
}

/**
 * 列宽声明：<colgroup><col> 与表格列一一对应（选择列 48px → 可见数据列 → 操作列 64px）。
 * 未配置 width 的列与弹性列（flexColumnKey）不写 style，表格 width:100% 时吸收剩余空间。
 */
function DataTableColGroup({
  columns,
  showSelection,
  showActions,
  flexColumnKey,
}: {
  columns: TableColumn[]
  showSelection: boolean
  showActions: boolean
  flexColumnKey: string | null
}) {
  const visibleColumns = columns.filter(col => col.visible)
  return (
    <colgroup>
      {showSelection && <col style={{ width: SELECTION_COLUMN_WIDTH }} />}
      {visibleColumns.map(column => (
        <col
          key={column.key}
          style={column.key === flexColumnKey ? undefined : colWidthStyle(normalizeColumnWidth(column.width))}
        />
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
  // 全定宽表格由最宽的可见数据列吸收剩余空间，操作列 64px 仍由 <col> 精确固定
  const flexColumnKey = pickFlexColumnKey(columns)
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

  // 表格宽度声明：width:100% 撑满父容器；minWidth 为各列宽之和（选择列 48 → 可见列 → 操作列 64），
  // 列宽之和超过容器时由外层 overflow-x-auto 横向滚动，未配置 width 的列吸收剩余空间。
  const tableStyle: React.CSSProperties = {
    ...TABLE_BASE_STYLE,
    minWidth: computeTableMinWidth(columns, showSelection, showActions),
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
        {/* table-fixed + width:100% + minWidth（各 <col> 宽度之和）：表格撑满父容器，
            剩余空间由未配置 width 的列吸收；列宽之和超过容器时由外层 overflow-x-auto 横向滚动。 */}
        <Table
          className="table-fixed [&_tbody>tr:last-child]:border-b-0"
          style={tableStyle}
        >
          <DataTableColGroup
            columns={columns}
            showSelection={showSelection}
            showActions={showActions}
            flexColumnKey={flexColumnKey}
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
