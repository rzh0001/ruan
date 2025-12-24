import { Suspense } from 'react'
import { #(frontendComponentName)ListPage } from '@/modules/#(moduleName)/#(frontendEntityName)'

export default function #(frontendComponentName)Page() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <#(frontendComponentName)ListPage />
    </Suspense>
  )
}