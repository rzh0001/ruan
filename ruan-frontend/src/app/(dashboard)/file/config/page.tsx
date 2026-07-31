import { Suspense } from 'react'
import { FileConfigPage } from '@/modules/file'

export default function FileConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <FileConfigPage />
    </Suspense>
  )
}
