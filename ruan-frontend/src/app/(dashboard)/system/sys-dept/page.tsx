import { Suspense } from 'react'
import { SysDeptTreeListPage } from '@/modules/system/sysDept'

export default function SysDeptPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysDeptTreeListPage />
    </Suspense>
  )
}