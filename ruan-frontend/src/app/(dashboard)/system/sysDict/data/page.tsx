'use client'

import { Suspense } from 'react'
import { useSearchParams, useRouter } from 'next/navigation'
import { SysDictDataManagePage } from '@/modules/system/sysDictData/SysDictDataManagePage'
import { useEffect } from 'react'

function DictDataPageContent() {
  const searchParams = useSearchParams()
  const router = useRouter()

  const dictCode = searchParams.get('dictCode')
  const dictName = searchParams.get('dictName')

  // 缺少 dictCode 时重定向即可；ready 由 dictCode 直接派生，无需在 effect 中 setState
  useEffect(() => {
    if (!dictCode) {
      router.replace('/system/sysDict')
    }
  }, [dictCode, router])

  if (!dictCode) {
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
