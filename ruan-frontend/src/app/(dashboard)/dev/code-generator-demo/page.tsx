import { Suspense } from 'react'
import { CodeGeneratorConfigDemo } from '@/modules/dev/codeGenerator'

export default function CodeGeneratorConfigDemoPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <CodeGeneratorConfigDemo />
    </Suspense>
  )
}