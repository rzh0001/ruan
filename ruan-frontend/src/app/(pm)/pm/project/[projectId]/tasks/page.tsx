import { Suspense } from 'react'
import { ProjectTasksView } from '@/modules/pm/project/ProjectTasksView'

export default async function PmProjectTasksRoute({
  params,
}: {
  params: Promise<{ projectId: string }>
}) {
  const { projectId } = await params
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <ProjectTasksView projectId={projectId} />
    </Suspense>
  )
}
