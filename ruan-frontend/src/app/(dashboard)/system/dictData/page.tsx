import { Suspense } from 'react'
import { DictDataPage } from '@/modules/system/dictData'

export default function DictDataPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <DictDataPage />
    </Suspense>
  )
}