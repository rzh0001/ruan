import { Suspense } from 'react'
import { ShareManagePage } from '@/modules/file'

export default function ShareManageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <ShareManagePage />
    </Suspense>
  )
}
