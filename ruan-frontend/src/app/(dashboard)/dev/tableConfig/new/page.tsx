import { Suspense } from 'react'
import { TableConfigTabbedPage } from '@/modules/dev/tableConfig/TableConfigTabbedPage'

export default function NewTableConfigPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <TableConfigTabbedPage />
    </Suspense>
  )
}