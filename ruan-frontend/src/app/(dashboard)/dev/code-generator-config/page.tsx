import { Suspense } from 'react'
import { CodeGeneratorConfigPage } from '@/modules/dev/codeGenerator'

export default function CodeGeneratorConfigPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <CodeGeneratorConfigPage />
    </Suspense>
  )
}