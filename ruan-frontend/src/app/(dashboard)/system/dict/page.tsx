import { Suspense } from 'react'
import { DictListPage } from '@/modules/system/dict'

export default function DictPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <DictListPage />
    </Suspense>
  )
}