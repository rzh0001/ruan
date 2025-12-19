'use client'

import { useState, useEffect } from 'react'
import { apiClient } from '@/modules/commons/lib/api/client'

/**
 * 分页调试页面
 * 用于调试分页参数传递问题
 */
export default function DebugPaginationPage() {
  const [result, setResult] = useState<string>('')
  const [loading, setLoading] = useState(false)

  const testPagination = async (pageNum: number, pageSize: number) => {
    setLoading(true)
    setResult('')
    
    try {
      console.log(`测试分页参数: pageNum=${pageNum}, pageSize=${pageSize}`)
      
      const params = {
        pageNum,
        pageSize,
        loginName: '', // 空字符串测试
        nickname: '',
        realName: ''
      }
      
      console.log('发送的参数:', params)
      
      const response = await apiClient.get('/sysAccount/page', { params })
      
      console.log('API响应:', response)
      
      const { records, total, current, size } = response.data
      
      setResult(`✅ 分页测试成功！
请求参数: pageNum=${pageNum}, pageSize=${pageSize}
响应数据:
- 总记录数: ${total}
- 当前页码: ${current}
- 每页大小: ${size}
- 返回记录数: ${records?.length || 0}
- 记录详情: ${JSON.stringify(records?.slice(0, 2) || [], null, 2)}`)
      
    } catch (error: any) {
      console.error('分页测试失败:', error)
      setResult(`❌ 分页测试失败！
错误信息: ${error.message}
错误详情: ${JSON.stringify(error.response?.data || error, null, 2)}`)
    } finally {
      setLoading(false)
    }
  }

  const testDifferentPages = async () => {
    setLoading(true)
    setResult('')
    
    try {
      const tests = [
        { pageNum: 1, pageSize: 5 },
        { pageNum: 2, pageSize: 5 },
        { pageNum: 1, pageSize: 10 },
        { pageNum: 2, pageSize: 10 }
      ]
      
      const results = []
      
      for (const test of tests) {
        console.log(`测试: pageNum=${test.pageNum}, pageSize=${test.pageSize}`)
        
        const response = await apiClient.get('/sysAccount/page', { 
          params: test 
        })
        
        const { records, total, current, size } = response.data
        
        results.push({
          request: test,
          response: {
            total,
            current,
            size,
            recordCount: records?.length || 0,
            firstRecord: records?.[0]?.loginName || 'N/A'
          }
        })
      }
      
      setResult(`✅ 多页面测试完成！
${results.map((r, i) => `
测试 ${i + 1}:
  请求: pageNum=${r.request.pageNum}, pageSize=${r.request.pageSize}
  响应: total=${r.response.total}, current=${r.response.current}, size=${r.response.size}
  记录数: ${r.response.recordCount}, 首条记录: ${r.response.firstRecord}
`).join('')}`)
      
    } catch (error: any) {
      console.error('多页面测试失败:', error)
      setResult(`❌ 多页面测试失败！
错误信息: ${error.message}`)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="container mx-auto p-6">
      <h1 className="text-3xl font-bold mb-6">分页调试工具</h1>
      
      <div className="space-y-4">
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-4">
          <h3 className="font-semibold text-blue-900 mb-2">调试说明</h3>
          <div className="text-sm text-blue-800 space-y-1">
            <p>• 测试不同的分页参数组合</p>
            <p>• 检查后端是否正确处理分页参数</p>
            <p>• 验证返回的分页数据结构</p>
          </div>
        </div>

        <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
          <button
            onClick={() => testPagination(1, 5)}
            disabled={loading}
            className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 disabled:opacity-50"
          >
            第1页，5条
          </button>
          
          <button
            onClick={() => testPagination(2, 5)}
            disabled={loading}
            className="px-4 py-2 bg-green-600 text-white rounded hover:bg-green-700 disabled:opacity-50"
          >
            第2页，5条
          </button>
          
          <button
            onClick={() => testPagination(1, 10)}
            disabled={loading}
            className="px-4 py-2 bg-purple-600 text-white rounded hover:bg-purple-700 disabled:opacity-50"
          >
            第1页，10条
          </button>
          
          <button
            onClick={() => testPagination(3, 3)}
            disabled={loading}
            className="px-4 py-2 bg-orange-600 text-white rounded hover:bg-orange-700 disabled:opacity-50"
          >
            第3页，3条
          </button>
        </div>

        <div className="text-center">
          <button
            onClick={testDifferentPages}
            disabled={loading}
            className="px-6 py-3 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50"
          >
            {loading ? '测试中...' : '批量测试多种分页'}
          </button>
        </div>

        {result && (
          <div className="bg-gray-50 border rounded-lg p-4">
            <h3 className="font-semibold mb-2">测试结果</h3>
            <pre className="text-sm whitespace-pre-wrap overflow-auto max-h-96">
              {result}
            </pre>
          </div>
        )}

        <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4">
          <h3 className="font-semibold text-yellow-900 mb-2">预期行为</h3>
          <div className="text-sm text-yellow-800 space-y-1">
            <p>• 第1页，5条：应返回前5条记录</p>
            <p>• 第2页，5条：应返回第6-10条记录</p>
            <p>• current 应该等于请求的 pageNum</p>
            <p>• size 应该等于请求的 pageSize</p>
            <p>• records 数组长度应该等于 pageSize（或剩余记录数）</p>
          </div>
        </div>
      </div>
    </div>
  )
}