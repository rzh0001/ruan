import { Suspense } from 'react'
import { SysDictPage } from '@/modules/system/sysDict/SysDictPage'

export default function SysDictPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysDictPage />
    </Suspense>
  )
}
