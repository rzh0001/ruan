import { Suspense } from 'react'
import { JobInfoPage } from '@/modules/job/jobInfo/JobInfoPage'

export default function JobInfoRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <JobInfoPage />
    </Suspense>
  )
}
