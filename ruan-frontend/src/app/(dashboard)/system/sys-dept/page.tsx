import { Suspense } from 'react'
import { SysDeptListPage } from '@/modules/system/sysDept'

export default function SysDeptPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysDeptListPage />
    </Suspense>
  )
}