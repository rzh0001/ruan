import { Suspense } from 'react'
import { SysDeptTreeListPage } from '@/modules/system/sysDept/SysDeptTreeListPage'

export default function SystemDepartmentsPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysDeptTreeListPage />
    </Suspense>
  )
}