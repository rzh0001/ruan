'use client'

import React from 'react'
import { ArrowDown, ArrowUp, ArrowUpDown } from 'lucide-react'
import { TableHead } from '@/components/ui/table'
import { cn } from '@/lib/utils'

export interface TableSortState {
  key: string
  direction: 'asc' | 'desc'
}

/** 表头排序按钮：升序 → 降序 → 取消，三态循环。 */
export function nextSortState(current: TableSortState | null, key: string): TableSortState | null {
  if (current?.key !== key) return { key, direction: 'asc' }
  if (current.direction === 'asc') return { key, direction: 'desc' }
  return null
}

function compareValues(a: unknown, b: unknown): number {
  if (a === b) return 0
  if (a === undefined || a === null) return 1
  if (b === undefined || b === null) return -1
  if (typeof a === 'number' && typeof b === 'number') return a - b
  return String(a).localeCompare(String(b), 'zh-CN', { numeric: true })
}

/** 对当前页的平铺数据做客户端排序，不修改原数组。 */
export function sortRowsByKey<T>(rows: T[], sort: TableSortState | null): T[] {
  if (!sort) return rows
  return [...rows].sort((a, b) => {
    const result = compareValues(
      (a as Record<string, unknown>)[sort.key],
      (b as Record<string, unknown>)[sort.key],
    )
    return sort.direction === 'asc' ? result : -result
  })
}

/** 对树形数据逐层排序，保持父子层级关系，不修改原数组。 */
export function sortTreeByKey<T>(nodes: T[], sort: TableSortState | null): T[] {
  if (!sort) return nodes
  return [...nodes]
    .map(node => {
      const children = (node as Record<string, unknown>).children
      if (!Array.isArray(children)) return node
      return { ...node, children: sortTreeByKey(children, sort) } as T
    })
    .sort((a, b) => {
      const result = compareValues(
        (a as Record<string, unknown>)[sort.key],
        (b as Record<string, unknown>)[sort.key],
      )
      return sort.direction === 'asc' ? result : -result
    })
}

interface SortableTableHeadProps {
  children: React.ReactNode
  sortKey?: string
  sort?: TableSortState | null
  onSort?: (key: string) => void
  className?: string
  style?: React.CSSProperties
}

/**
 * 统一表头：文字居中、列间分隔线、可排序列显示三态排序按钮。
 * 不传 sortKey/onSort 时用于选择列、操作列等不可排序表头。
 */
export function SortableTableHead({
  children,
  sortKey,
  sort,
  onSort,
  className,
  style,
}: SortableTableHeadProps) {
  const active = Boolean(sortKey && sort?.key === sortKey)
  const direction = active ? sort!.direction : null
  const Icon = direction === 'asc' ? ArrowUp : direction === 'desc' ? ArrowDown : ArrowUpDown

  return (
    <TableHead
      style={style}
      className={cn(
        'py-1.5 px-2.5 whitespace-nowrap text-center border-r border-border/60 last:border-r-0',
        className,
      )}
    >
      {sortKey && onSort ? (
        <button
          type="button"
          className="inline-flex items-center justify-center gap-1 hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          onClick={() => onSort(sortKey)}
          title={direction === 'asc' ? '点击降序' : direction === 'desc' ? '点击取消排序' : '点击升序'}
        >
          <span>{children}</span>
          <Icon className={cn('h-3 w-3 shrink-0', !active && 'opacity-40')} />
        </button>
      ) : (
        children
      )}
    </TableHead>
  )
}
