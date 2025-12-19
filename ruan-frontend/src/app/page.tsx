import Link from 'next/link'

export default function HomePage() {
  return (
    <div className="min-h-screen bg-gray-50 flex items-center justify-center">
      <div className="max-w-md w-full bg-white rounded-lg shadow-md p-6">
        <h1 className="text-2xl font-bold text-center mb-6">Ruan 管理系统</h1>
        
        <div className="space-y-4">
          <Link
            href="/dashboard/system/accounts"
            className="block w-full px-4 py-3 bg-blue-600 text-white text-center rounded-md hover:bg-blue-700 transition-colors"
          >
            📋 账户管理
          </Link>
          
          <div className="text-center text-sm text-gray-500">
            <p>基于 Next.js 15 + TypeScript 构建</p>
            <p>完全禁用缓存，确保数据实时性</p>
          </div>
        </div>
      </div>
    </div>
  )
}