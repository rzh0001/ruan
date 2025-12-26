import { Suspense } from 'react'
import { AccountPage } from '@/modules/system/account'

export default function AccountPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <AccountPage />
    </Suspense>
  )
}