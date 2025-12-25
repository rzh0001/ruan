import { Suspense } from 'react'
import { MenuListPage } from '@/modules/system/menu'

export default function MenuTestPage() {
  return (
    <div className="space-y-4">
      <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4">
        <h2 className="text-lg font-semibold text-yellow-800 mb-2">测试页面说明</h2>
        <p className="text-yellow-700">
          这是原始的菜单列表页面，用于对比新的树形结构页面。
          新的菜单管理页面位于 /system/menu 路径。
        </p>
      </div>
      
      <Suspense fallback={<div>加载中...</div>}>
        <MenuListPage />
      </Suspense>
    </div>
  )
}