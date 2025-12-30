import { Suspense } from 'react'
import { TableConfigPage } from '@/modules/system/tableConfig/TableConfigPage'

export default function TableConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <TableConfigPage />
    </Suspense>
  )
}