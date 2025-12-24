import { Suspense } from 'react'
import { SysMenuListPage } from '@/modules/system/sysMenu'

export default function SysMenuPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysMenuListPage />
    </Suspense>
  )
}