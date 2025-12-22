import { Suspense } from 'react'
import { SysRoleListPage } from '@/modules/system/sysRole'

export default function SysRolePage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysRoleListPage />
    </Suspense>
  )
}