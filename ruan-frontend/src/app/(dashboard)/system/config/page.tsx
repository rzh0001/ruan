import { Suspense } from 'react'
import { ConfigPage } from '@/modules/system/config/ConfigPage'

export default function ConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <ConfigPage />
    </Suspense>
  )
}