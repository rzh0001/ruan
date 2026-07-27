'use client'

import { Suspense } from 'react'
import { useSearchParams, useRouter } from 'next/navigation'
import { SysDictDataManagePage } from '@/modules/system/sysDictData/SysDictDataManagePage'
import { useEffect, useState } from 'react'

function DictDataPageContent() {
  const searchParams = useSearchParams()
  const router = useRouter()
  const [ready, setReady] = useState(false)

  const dictCode = searchParams.get('dictCode')
  const dictName = searchParams.get('dictName')

  useEffect(() => {
    if (!dictCode) {
      router.replace('/system/sysDict')
      return
    }
    setReady(true)
  }, [dictCode, router])

  if (!ready || !dictCode) {
    return null
  }

  return (
    <SysDictDataManagePage
      dictCode={dictCode}
      dictName={dictName ? decodeURIComponent(dictName) : dictCode}
    />
  )
}

export default function SysDictDataManagePageRoute() {
  return (
    <Suspense fallback={<div className="flex items-center justify-center h-full text-muted-foreground">加载中...</div>}>
      <DictDataPageContent />
    </Suspense>
  )
}
