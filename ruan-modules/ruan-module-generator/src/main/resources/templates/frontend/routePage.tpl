import { Suspense } from 'react'
import { #(frontendComponentName)Page } from '@/modules/#(moduleName)/#(frontendEntityName)'

export default function #(frontendComponentName)PageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <#(frontendComponentName)Page />
    </Suspense>
  )
}