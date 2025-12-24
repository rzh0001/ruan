import { Suspense } from 'react'
import { SysRoleListPage } from '@/modules/system/sysRole/SysRoleListPage'

export default function SystemRolesPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysRoleListPage />
    </Suspense>
  )
}