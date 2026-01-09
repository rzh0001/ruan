import { Suspense } from 'react'
import { CodePreviewPage } from '@/modules/dev/codeGenerator/CodePreviewPage'

export default function CodePreviewPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <CodePreviewPage />
    </Suspense>
  )
}