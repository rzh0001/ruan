import { Suspense } from 'react'
import { TableConfigPage } from '@/modules/dev/tableConfig'

export default function ColumnConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <TableConfigPage />
    </Suspense>
  )
}