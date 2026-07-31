import { Suspense } from 'react'
import { SysMenuPage } from '@/modules/system/sysMenu/SysMenuPage'

export default function MenuPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysMenuPage />
    </Suspense>
  )
}