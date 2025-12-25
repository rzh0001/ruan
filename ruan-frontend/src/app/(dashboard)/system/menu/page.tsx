import { Suspense } from 'react'
import { MenuPage } from '@/modules/system/menu'

export default function MenuPageRoute() {
  return (
    <Suspense fallback={<div>加载中...</div>}>
      <MenuPage />
    </Suspense>
  )
}