import { Suspense } from 'react'
import { SysMenuPage } from '@/modules/system/sysMenu'

export default function SysMenuPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysMenuPage />
    </Suspense>
  )
}
