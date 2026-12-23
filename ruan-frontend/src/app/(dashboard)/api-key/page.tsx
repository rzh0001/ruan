import { Suspense } from 'react'
import { ApiKeyPage } from '@/modules/user/apiKey/ApiKeyPage'

export default function ApiKeyRoutePage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <ApiKeyPage />
    </Suspense>
  )
}
