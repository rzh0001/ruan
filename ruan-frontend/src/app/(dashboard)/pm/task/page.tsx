import { Suspense } from 'react'
import { TaskPage } from '@/modules/pm/task/TaskPage'

export default function PmTaskRoute() {
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <TaskPage />
    </Suspense>
  )
}
