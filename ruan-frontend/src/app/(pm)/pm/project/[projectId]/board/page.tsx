import { Suspense } from 'react'
import { ProjectBoardView } from '@/modules/pm/project/ProjectBoardView'

export default async function PmProjectBoardRoute({
  params,
}: {
  params: Promise<{ projectId: string }>
}) {
  const { projectId } = await params
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <ProjectBoardView projectId={projectId} />
    </Suspense>
  )
}
