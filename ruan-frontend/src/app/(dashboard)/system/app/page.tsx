import { Suspense } from 'react'
import { SysAppPage } from '@/modules/system/sysApp/SysAppPage'

export default function SysAppRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysAppPage />
    </Suspense>
  )
}
