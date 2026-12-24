import { Suspense } from 'react'
import { ProjectPage } from '@/modules/pm/project/ProjectPage'

export default function PmProjectRoute() {
  return (
    <Suspense fallback={<div className="p-4 text-sm text-muted-foreground">加载中...</div>}>
      <ProjectPage />
    </Suspense>
  )
}
