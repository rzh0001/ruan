import { Suspense } from 'react'
import { RolePage } from '@/modules/system/role'

export default function RolePageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <RolePage />
    </Suspense>
  )
}