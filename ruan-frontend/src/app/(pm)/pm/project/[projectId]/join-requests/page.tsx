import { Suspense } from 'react'
import { ProjectJoinRequestsView } from '@/modules/pm/project/ProjectWorkspaceViews'

export default async function PmProjectJoinRequestsRoute({
  params,
}: {
  params: Promise<{ projectId: string }>
}) {
  const { projectId } = await params
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <ProjectJoinRequestsView projectId={projectId} />
    </Suspense>
  )
}
