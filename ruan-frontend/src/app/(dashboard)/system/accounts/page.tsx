import { Suspense } from 'react'
import { AccountListPage } from '@/modules/system/account'

/**
 * 账户管理页面路由
 * 使用完整的通用组件套件，包含导入导出功能
 */
export default function SystemAccountsPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <AccountListPage />
    </Suspense>
  )
}