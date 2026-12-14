import type { ReactNode } from 'react'

import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'

interface ProfileSectionProps {
  step: string
  title: string
  description?: string
  className?: string
  children: ReactNode
}

/** 个人设置分区：编号 + 青绿竖条标题，保持与详情头同一套视觉语言 */
export function ProfileSection({ step, title, description, className, children }: ProfileSectionProps) {
  return (
    <Card className={cn('overflow-hidden', className)}>
      <div className="flex items-center gap-3 border-b border-border bg-muted/30 px-5 py-3.5">
        <span
          className="h-6 w-1 shrink-0 rounded-full bg-gradient-to-b from-teal-300 to-teal-700"
          aria-hidden="true"
        />
        <span className="text-xs font-semibold tracking-wider text-teal-700 dark:text-teal-300">{step}</span>
        <h2 className="text-base font-semibold text-foreground">{title}</h2>
        {description ? <span className="ml-auto text-xs text-muted-foreground">{description}</span> : null}
      </div>
      <CardContent className="px-5 py-5">{children}</CardContent>
    </Card>
  )
}
