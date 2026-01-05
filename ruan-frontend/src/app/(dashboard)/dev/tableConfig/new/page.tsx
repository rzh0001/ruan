import { Suspense } from 'react'
import { TableConfigFormPage } from '@/modules/dev/tableConfig/TableConfigFormPage'

export default function NewTableConfigPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <TableConfigFormPage />
    </Suspense>
  )
}