import type { ReactNode } from 'react'

import { Card } from '@/components/ui/card'
import { cn } from '@/lib/utils'

interface ProfileSectionProps {
  step: string
  title: string
  description?: string
  className?: string
  children: ReactNode
}

/** 个人设置分区：主题色编号徽章 + 标题，强调色走 primary token */
export function ProfileSection({ step, title, description, className, children }: ProfileSectionProps) {
  return (
    <Card className={cn('overflow-hidden py-0', className)}>
      <div className="flex items-center gap-3 border-b border-border bg-muted/30 px-5 py-3">
        <span className="flex size-7 shrink-0 items-center justify-center rounded-(--radius-ui-btn) border border-primary/20 bg-primary/5 text-[11px] font-bold text-primary">
          {step}
        </span>
        <h2 className="text-base font-semibold text-foreground">{title}</h2>
        {description ? <span className="ml-auto text-xs text-muted-foreground">{description}</span> : null}
      </div>
      <div className="px-5 py-4">{children}</div>
    </Card>
  )
}
