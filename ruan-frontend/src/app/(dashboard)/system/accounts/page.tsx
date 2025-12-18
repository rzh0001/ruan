import { Suspense } from 'react'
import { AccountListPage } from '@/modules/system/components/account/AccountListPage'
import { PageLoading } from '@/modules/commons/components/Loading'

export default function SystemAccountsPage() {
  return (
    <Suspense fallback={<PageLoading text="加载账户管理..." />}>
      <AccountListPage />
    </Suspense>
  )
}