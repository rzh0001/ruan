import { Suspense } from 'react'
import { DictDataListPage } from '@/modules/system/dictData'

export default function DictDataPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <DictDataListPage />
    </Suspense>
  )
}