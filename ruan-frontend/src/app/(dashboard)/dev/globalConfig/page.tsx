import { Suspense } from 'react'
import { GlobalConfigPage } from '@/modules/dev/globalConfig'

export default function GlobalConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <GlobalConfigPage />
    </Suspense>
  )
}