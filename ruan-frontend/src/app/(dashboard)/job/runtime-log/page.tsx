import { Suspense } from 'react'
import { RuntimeLogPage } from '@/modules/job/runtimeLog/RuntimeLogPage'

export default async function RuntimeLogRoute({
  searchParams,
}: {
  searchParams: Promise<{ traceId?: string }>
}) {
  const { traceId } = await searchParams

  return (
    <Suspense fallback={<div>加载中...</div>}>
      <RuntimeLogPage initialTraceId={traceId} />
    </Suspense>
  )
}
