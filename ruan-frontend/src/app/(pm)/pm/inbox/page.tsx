import { Suspense } from 'react'
import { InboxPage } from '@/modules/pm/inbox/InboxPage'

export default function PmInboxRoute() {
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <InboxPage />
    </Suspense>
  )
}
