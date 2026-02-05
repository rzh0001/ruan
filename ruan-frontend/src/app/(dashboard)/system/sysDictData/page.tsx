import { Suspense } from 'react'
import { SysDictDataPage } from '@/modules/system/sysDictData'

export default function SysDictDataPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <SysDictDataPage />
    </Suspense>
  )
}
