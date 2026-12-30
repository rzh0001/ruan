'use client'

import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { cn } from '@/lib/utils'

export interface PmSelectOption {
  value: string
  label: string
}

interface PmSelectProps {
  value: string
  onValueChange: (value: string) => void
  options: PmSelectOption[]
  ariaLabel: string
  /** 空值选项文本；提供时把 '' 映射为哨兵值，保持外部筛选/表单状态不变 */
  emptyLabel?: string
  className?: string
  disabled?: boolean
}

// Radix Select 不允许 value="" 的 SelectItem，用哨兵值承载「全部 / 默认」语义
const EMPTY_SENTINEL = '__pm_select_empty__'

/** PM 统一下拉：基于 shadcn Select，避免浏览器原生蓝底弹层 */
export function PmSelect({
  value,
  onValueChange,
  options,
  ariaLabel,
  emptyLabel,
  className,
  disabled,
}: PmSelectProps) {
  return (
    <Select
      value={value || (emptyLabel ? EMPTY_SENTINEL : undefined)}
      disabled={disabled}
      onValueChange={(next) => onValueChange(next === EMPTY_SENTINEL ? '' : next)}
    >
      <SelectTrigger
        aria-label={ariaLabel}
        size="sm"
        className={cn('h-6 w-auto min-w-[110px] gap-1 px-2 text-[11.5px]', className)}
      >
        <SelectValue placeholder={emptyLabel} />
      </SelectTrigger>
      <SelectContent>
        {emptyLabel && <SelectItem value={EMPTY_SENTINEL}>{emptyLabel}</SelectItem>}
        {options.map((option) => (
          <SelectItem key={option.value} value={option.value}>
            {option.label}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}
