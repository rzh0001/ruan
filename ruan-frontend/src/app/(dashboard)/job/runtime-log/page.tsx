import { Suspense } from 'react'
import { RuntimeLogPage } from '@/modules/job/runtimeLog/RuntimeLogPage'

export default function RuntimeLogRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <RuntimeLogPage />
    </Suspense>
  )
}
