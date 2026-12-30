import { Suspense } from 'react'
import { ProjectOverviewView } from '@/modules/pm/project/ProjectOverviewView'

export default async function PmProjectOverviewRoute({
  params,
}: {
  params: Promise<{ projectId: string }>
}) {
  const { projectId } = await params
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <ProjectOverviewView projectId={projectId} />
    </Suspense>
  )
}
