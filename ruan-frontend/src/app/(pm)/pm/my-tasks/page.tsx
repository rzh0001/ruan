import { Suspense } from 'react'
import { MyTasksPage } from '@/modules/pm/task/MyTasksPage'

export default function PmMyTasksRoute() {
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <MyTasksPage />
    </Suspense>
  )
}
