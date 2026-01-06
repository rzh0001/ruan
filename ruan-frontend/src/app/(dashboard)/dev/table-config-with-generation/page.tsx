import { TableConfigWithGeneration } from '@/modules/dev/tableConfig'
import { Suspense } from 'react'

function TableConfigWithGenerationContent() {
  return <TableConfigWithGeneration />
}

export default function TableConfigWithGenerationPage() {
  return (
    <Suspense fallback={<div>Loading...</div>}>
      <TableConfigWithGenerationContent />
    </Suspense>
  )
}