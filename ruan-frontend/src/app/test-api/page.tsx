'use client'

import { useState } from 'react'
import { apiClient } from '@/modules/commons/lib/api/client'

/**
 * API测试页面
 * 用于验证跨域问题是否解决
 */
export default function TestApiPage() {
  const [result, setResult] = useState<string>('')
  const [loading, setLoading] = useState(false)

  const testApi = async () => {
    setLoading(true)
    setResult('')
    
    try {
      console.log('开始测试API调用...')
      
      // 测试获取账户列表
      const response = await apiClient.get('/sysAccount/page', {
        params: { pageNum: 1, pageSize: 10 }
      })
      
      console.log('API调用成功:', response)
      setResult(`✅ API调用成功！\n响应数据: ${JSON.stringify(response.data, null, 2)}`)
      
    } catch (error: any) {
      console.error('API调用失败:', error)
      setResult(`❌ API调用失败！\n错误信息: ${error.message}\n错误详情: ${JSON.stringify(error.response?.data || error, null, 2)}`)
    } finally {
      setLoading(false)
    }
  }

  const testBatchDelete = async () => {
    setLoading(true)
    setResult('')
    
    try {
      console.log('开始测试批量删除API...')
      
      // 测试批量删除（使用空数组，应该返回错误）
      const response = await apiClient.delete('/sysAccount/batch', { 
        data: [] 
      })
      
      console.log('批量删除API调用结果:', response)
      setResult(`✅ 批量删除API调用成功！\n响应数据: ${JSON.stringify(response.data, null, 2)}`)
      
    } catch (error: any) {
      console.error('批量删除API调用失败:', error)
      
      // 如果是业务错误（请选择要删除的数据），说明API调用成功
      if (error.message?.includes('请选择要删除的数据')) {
        setResult(`✅ 批量删除API调用成功！\n业务验证正常: ${error.message}`)
      } else {
        setResult(`❌ 批量删除API调用失败！\n错误信息: ${error.message}\n错误详情: ${JSON.stringify(error.response?.data || error, null, 2)}`)
      }
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="container mx-auto p-6">
      <h1 className="text-3xl font-bold mb-6">API跨域测试</h1>
      
      <div className="space-y-4">
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-4">
          <h3 className="font-semibold text-blue-900 mb-2">测试说明</h3>
          <div className="text-sm text-blue-800 space-y-1">
            <p>• 前端使用相对路径 /api 调用后端接口</p>
            <p>• Next.js代理将请求转发到 {process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'}</p>
            <p>• 如果调用成功，说明跨域问题已解决</p>
          </div>
        </div>

        <div className="space-x-4">
          <button
            onClick={testApi}
            disabled={loading}
            className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 disabled:opacity-50"
          >
            {loading ? '测试中...' : '测试获取账户列表'}
          </button>
          
          <button
            onClick={testBatchDelete}
            disabled={loading}
            className="px-4 py-2 bg-green-600 text-white rounded hover:bg-green-700 disabled:opacity-50"
          >
            {loading ? '测试中...' : '测试批量删除接口'}
          </button>
        </div>

        {result && (
          <div className="bg-gray-50 border rounded-lg p-4">
            <h3 className="font-semibold mb-2">测试结果</h3>
            <pre className="text-sm whitespace-pre-wrap overflow-auto">
              {result}
            </pre>
          </div>
        )}

        <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4">
          <h3 className="font-semibold text-yellow-900 mb-2">配置信息</h3>
          <div className="text-sm text-yellow-800 space-y-1">
            <p>• API Base URL: /api (相对路径)</p>
            <p>• 代理目标: {process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'}</p>
            <p>• 当前环境: {process.env.NODE_ENV}</p>
          </div>
        </div>
      </div>
    </div>
  )
}