'use client'

import { useState } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'

interface PaginationProps {
  current: number
  total: number
  pageSize: number
  onPageChange: (page: number) => void
  onPageSizeChange?: (pageSize: number) => void
  showSizeChanger?: boolean
  pageSizeOptions?: number[]
}

/** 方案 A：低高度、幽灵箭头、当前页下划线、内联跳页输入。 */
export function Pagination({
  current,
  total,
  pageSize,
  onPageChange,
  onPageSizeChange,
  showSizeChanger = true,
  pageSizeOptions = [10, 20, 50, 100]
}: PaginationProps) {
  const [jumpValue, setJumpValue] = useState('')
  const totalPages = Math.ceil(total / pageSize)
  const hasData = total > 0
  const startRecord = hasData ? (current - 1) * pageSize + 1 : 0
  const endRecord = Math.min(current * pageSize, total)

  // 最多平铺 7 个页码，超出部分用省略号收敛
  const getPageNumbers = () => {
    const pages: (number | string)[] = []
    const maxVisible = 7

    if (totalPages <= maxVisible) {
      for (let i = 1; i <= totalPages; i++) pages.push(i)
    } else if (current <= 4) {
      for (let i = 1; i <= 5; i++) pages.push(i)
      pages.push('...', totalPages)
    } else if (current >= totalPages - 3) {
      pages.push(1, '...')
      for (let i = totalPages - 4; i <= totalPages; i++) pages.push(i)
    } else {
      pages.push(1, '...')
      for (let i = current - 1; i <= current + 1; i++) pages.push(i)
      pages.push('...', totalPages)
    }

    return pages
  }

  const commitJump = () => {
    const parsed = Number.parseInt(jumpValue, 10)
    setJumpValue('')
    if (!Number.isFinite(parsed) || totalPages <= 1) return
    const page = Math.min(Math.max(parsed, 1), totalPages)
    if (page !== current) onPageChange(page)
  }

  const navBtn =
    'grid h-7 w-7 place-items-center rounded text-muted-foreground transition-colors ' +
    'enabled:hover:bg-muted enabled:hover:text-foreground disabled:opacity-40 ' +
    'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring'

  return (
    <div className="sticky bottom-0 z-20 flex min-h-[38px] items-center gap-4 rounded-b-(--radius-ui-card) border-t border-border bg-card px-3.5">
      {/* 范围提示 */}
      <span className="whitespace-nowrap text-xs tabular-nums text-muted-foreground">
        <span className="font-semibold text-foreground">
          {hasData ? `${startRecord}–${endRecord}` : '0'}
        </span>
        {' / 共 '}
        <span className="font-semibold text-foreground">{total}</span>
        {' 条'}
      </span>

      <div className="ml-auto flex items-center gap-4">
        {/* 每页条数 */}
        {showSizeChanger && onPageSizeChange && (
          <span className="inline-flex items-center gap-1.5 whitespace-nowrap text-xs text-muted-foreground">
            <Select
              value={pageSize.toString()}
              onValueChange={(value) => onPageSizeChange(Number.parseInt(value, 10))}
            >
              <SelectTrigger
                aria-label="每页显示条数"
                className="h-6 w-auto gap-1 rounded-none border-0 border-b border-dashed border-input bg-transparent px-0 text-xs text-foreground shadow-none focus:ring-0 focus:ring-offset-0 focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-0"
              >
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {pageSizeOptions.map((size) => (
                  <SelectItem key={size} value={size.toString()}>
                    {size} 条/页
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </span>
        )}

        {/* 上一页 / 页码 / 下一页 */}
        <div className="flex items-center gap-0.5">
          <button
            type="button"
            aria-label="上一页"
            className={navBtn}
            disabled={!hasData || current <= 1}
            onClick={() => onPageChange(current - 1)}
          >
            <ChevronLeft className="h-4 w-4" />
          </button>

          {hasData ? (
            getPageNumbers().map((page, index) =>
              page === '...' ? (
                <span key={`gap-${index}`} className="px-1 text-xs text-muted-foreground">…</span>
              ) : (
                <button
                  key={page}
                  type="button"
                  aria-label={`第 ${page} 页`}
                  aria-current={current === page ? 'page' : undefined}
                  disabled={current === page}
                  onClick={() => onPageChange(page as number)}
                  className={
                    'grid h-7 min-w-7 place-items-center rounded px-1 text-xs tabular-nums transition-colors ' +
                    'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring ' +
                    (current === page
                      ? 'rounded-none border-b-2 border-primary font-semibold text-primary'
                      : 'text-muted-foreground enabled:hover:bg-muted enabled:hover:text-foreground')
                  }
                >
                  {page}
                </button>
              )
            )
          ) : (
            <button type="button" disabled className="grid h-7 min-w-7 place-items-center text-xs text-muted-foreground opacity-40">1</button>
          )}

          <button
            type="button"
            aria-label="下一页"
            className={navBtn}
            disabled={!hasData || current >= totalPages}
            onClick={() => onPageChange(current + 1)}
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>

        {/* 跳页 */}
        <span className="inline-flex items-center gap-1.5 whitespace-nowrap text-xs text-muted-foreground">
          跳至
          <input
            type="text"
            inputMode="numeric"
            aria-label="跳至页码"
            value={jumpValue}
            disabled={totalPages <= 1}
            onChange={(event) => setJumpValue(event.target.value.replace(/[^\d]/g, ''))}
            onBlur={commitJump}
            onKeyDown={(event) => {
              if (event.key === 'Enter') {
                event.preventDefault()
                // 只触发 blur 提交，避免与 onBlur 重复调用 onPageChange
                event.currentTarget.blur()
              }
            }}
            placeholder={hasData ? String(current) : '—'}
            className="h-[26px] w-9 rounded-(--radius-ui-input) border border-input bg-background text-center text-xs tabular-nums text-foreground outline-none placeholder:text-muted-foreground/50 focus:border-primary focus:ring-2 focus:ring-primary/15 disabled:opacity-40"
          />
          页
        </span>
      </div>
    </div>
  )
}
