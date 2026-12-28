import { Suspense } from 'react'
import { BadCasePage } from '@/modules/pm/badCase/BadCasePage'

export default function PmBadCaseRoute() {
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <BadCasePage />
    </Suspense>
  )
}
