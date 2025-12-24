import { Suspense } from 'react'
import { MenuListPage } from '@/modules/system/menu'

export default function MenuPage() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <MenuListPage />
    </Suspense>
  )
}