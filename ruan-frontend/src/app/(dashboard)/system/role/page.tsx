import { Suspense } from 'react'
import { RolePage } from '@/modules/system/role/RolePage'

export default function RolePageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <RolePage />
    </Suspense>
  )
}