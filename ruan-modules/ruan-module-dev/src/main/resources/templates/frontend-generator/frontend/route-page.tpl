import { Suspense } from 'react'
import { #(className)Page } from '@/modules/#(moduleName)/#(entityName)'

export default function #(className)PageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <#(className)Page />
    </Suspense>
  )
}
