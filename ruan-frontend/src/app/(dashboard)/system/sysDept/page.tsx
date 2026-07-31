import { Suspense } from 'react'
import { SysDeptPage } from '@/modules/system/sysDept/SysDeptPage'

export default function SysDeptPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysDeptPage />
    </Suspense>
  )
}
