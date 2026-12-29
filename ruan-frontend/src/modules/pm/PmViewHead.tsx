'use client'

import type { ReactNode } from 'react'

/** PM 各视图统一头部：标题 + 副标题 + 右侧操作区 */
export function PmViewHead({
  title,
  subtitle,
  actions,
}: {
  title: ReactNode
  subtitle?: ReactNode
  actions?: ReactNode
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 px-5 pt-4 pb-2">
      <div className="flex min-w-0 items-baseline gap-2">
        <h3 className="whitespace-nowrap text-[15px] font-semibold tracking-tight text-foreground">
          {title}
        </h3>
        {subtitle && <span className="truncate text-xs text-muted-foreground">{subtitle}</span>}
      </div>
      {actions && <div className="flex shrink-0 items-center gap-2">{actions}</div>}
    </div>
  )
}
