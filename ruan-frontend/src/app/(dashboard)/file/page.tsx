import { Suspense } from 'react'
import { FilePage } from '@/modules/file'

export default function FilePageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <FilePage />
    </Suspense>
  )
}
