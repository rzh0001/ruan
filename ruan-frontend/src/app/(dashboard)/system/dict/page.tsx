import { Suspense } from 'react'
import { DictPage } from '@/modules/system/dict'

export default function DictPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <DictPage />
    </Suspense>
  )
}