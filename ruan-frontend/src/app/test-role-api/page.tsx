'use client'

import { useState } from 'react'
import { sysRoleApi } from '@/modules/system/sysRole/sysRole.api'

export default function TestRoleApiPage() {
  const [result, setResult] = useState<any>(null)
  const [loading, setLoading] = useState(false)

  const testApi = async () => {
    setLoading(true)
    try {
      const response = await sysRoleApi.getList({ pageNum: 1, pageSize: 10 })
      console.log('🔍 API 测试结果:', response)
      setResult(response)
    } catch (error) {
      console.error('❌ API 测试失败:', error)
      setResult({ error: error instanceof Error ? error.message : String(error) })
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="p-8">
      <h1 className="text-2xl font-bold mb-4">角色 API 测试</h1>
      
      <button 
        onClick={testApi}
        disabled={loading}
        className="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50"
      >
        {loading ? '测试中...' : '测试角色列表 API'}
      </button>

      {result && (
        <div className="mt-4">
          <h2 className="text-lg font-semibold mb-2">API 响应结果:</h2>
          <pre className="bg-gray-100 p-4 rounded overflow-auto text-sm">
            {JSON.stringify(result, null, 2)}
          </pre>
        </div>
      )}
    </div>
  )
}