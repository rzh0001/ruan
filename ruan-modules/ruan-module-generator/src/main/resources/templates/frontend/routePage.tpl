import { Suspense } from 'react'
import { #(entityClassName)ListPage } from '@/modules/#(moduleName)/#(entityName)'

export default function #(entityClassName)Page() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <#(entityClassName)ListPage />
    </Suspense>
  )
}