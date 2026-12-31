'use client'

import { cn } from '@/lib/utils'
import { pmCodeLabel } from './pm.shared'

const PRIORITY_COLORS: Record<number, string> = {
  1: '#b42318',
  2: '#b54708',
  3: '#175cd3',
  4: '#475467',
  5: '#667085',
}

const PRIORITY_WEIGHTS: Record<number, number> = {
  1: 700,
  2: 700,
  3: 600,
  4: 500,
  5: 500,
}

export function PmPriorityLabel({
  priority,
  className,
}: {
  priority?: number | null
  className?: string
}) {
  if (priority === undefined || priority === null) {
    return <span className={cn('whitespace-nowrap text-[11px] text-muted-foreground', className)}>—</span>
  }
  return (
    <span
      title={`priority ${priority}：${pmCodeLabel('priority', priority)}`}
      className={cn('inline-block whitespace-nowrap text-[11px]', className)}
      style={{
        color: PRIORITY_COLORS[priority] ?? '#667085',
        fontWeight: PRIORITY_WEIGHTS[priority] ?? 500,
      }}
    >
      {pmCodeLabel('priority', priority)}
    </span>
  )
}
