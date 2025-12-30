import { Suspense } from 'react'
import { TableConfigPageNew } from '@/modules/dev/tableConfig/TableConfigPageNew'

export default function TableConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <TableConfigPageNew />
    </Suspense>
  )
}