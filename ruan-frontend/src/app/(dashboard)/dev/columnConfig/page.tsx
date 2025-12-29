import { Suspense } from 'react'
import { ColumnConfigPage } from '@/modules/dev/columnConfig'

export default function ColumnConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <ColumnConfigPage />
    </Suspense>
  )
}