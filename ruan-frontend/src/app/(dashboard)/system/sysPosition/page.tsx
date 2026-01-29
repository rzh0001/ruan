import { Suspense } from 'react'
import { SysPositionPage } from '@/modules/system/sysPosition'

export default function SysPositionPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysPositionPage />
    </Suspense>
  )
}
