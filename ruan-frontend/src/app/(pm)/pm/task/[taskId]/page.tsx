import { Suspense } from 'react'
import { TaskDetailPage } from '@/modules/pm/task/TaskDetailPage'

export default async function PmTaskDetailRoute({
  params,
}: {
  params: Promise<{ taskId: string }>
}) {
  const { taskId } = await params
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <TaskDetailPage taskId={taskId} />
    </Suspense>
  )
}
