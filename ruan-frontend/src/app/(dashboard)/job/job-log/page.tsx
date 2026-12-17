import { Suspense } from 'react'
import { JobLogPage } from '@/modules/job/jobLog/JobLogPage'

export default function JobLogRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <JobLogPage />
    </Suspense>
  )
}
