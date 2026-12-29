import { Suspense } from 'react'
import { ProjectMembersView } from '@/modules/pm/project/ProjectWorkspaceViews'

export default async function PmProjectMembersRoute({
  params,
}: {
  params: Promise<{ projectId: string }>
}) {
  const { projectId } = await params
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <ProjectMembersView projectId={projectId} />
    </Suspense>
  )
}
