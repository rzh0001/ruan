'use client'

import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { useAccounts } from '../../hooks/useAccounts'
import type { SysAccountQueryDto } from '../../types/account'

/**
 * 账户列表测试页面
 * 用于验证无缓存查询功能
 */
export function AccountListTestPage() {
  const [queryParams, setQueryParams] = useState<SysAccountQueryDto>({
    pageNum: 1,
    pageSize: 10,
    loginName: '',
    nickname: '',
    realName: '',
  })

  const { data, isLoading, error, refetch } = useAccounts(queryParams)

  const handleRefresh = () => {
    console.log('🔄 手动刷新 - 应该发送新的API请求')
    refetch()
  }

  const handleChangeParams = () => {
    console.log('📝 修改查询参数')
    setQueryParams(prev => ({
      ...prev,
      loginName: prev.loginName === 'test' ? '' : 'test'
    }))
  }

  return (
    <div className="p-6 space-y-4">
      <h1 className="text-2xl font-bold">账户列表无缓存测试</h1>
      
      <div className="space-y-2">
        <p><strong>测试说明：</strong></p>
        <ul className="list-disc list-inside space-y-1 text-sm text-gray-600">
          <li>每次点击"刷新数据"都应该发送新的API请求</li>
          <li>每次修改查询参数都应该发送新的API请求</li>
          <li>打开浏览器开发者工具的Network面板查看请求</li>
          <li>控制台会显示查询日志</li>
        </ul>
      </div>

      <div className="flex gap-4">
        <Button onClick={handleRefresh} disabled={isLoading}>
          {isLoading ? '查询中...' : '刷新数据'}
        </Button>
        <Button onClick={handleChangeParams} variant="outline">
          切换查询参数 (当前: {queryParams.loginName || '空'})
        </Button>
      </div>

      <div className="border rounded-lg p-4">
        <h3 className="font-semibold mb-2">查询状态：</h3>
        <div className="space-y-2 text-sm">
          <p>加载中: {isLoading ? '是' : '否'}</p>
          <p>错误: {error ? error.message : '无'}</p>
          <p>数据条数: {data?.data?.records?.length || 0}</p>
          <p>总数: {data?.data?.totalRow || 0}</p>
        </div>
      </div>

      {data?.data?.records && (
        <div className="border rounded-lg p-4">
          <h3 className="font-semibold mb-2">账户列表：</h3>
          <div className="space-y-1">
            {data.data.records.slice(0, 5).map((account: any) => (
              <div key={account.id} className="text-sm">
                {account.loginName} - {account.nickname || '无昵称'}
              </div>
            ))}
            {data.data.records.length > 5 && (
              <div className="text-sm text-gray-500">
                ... 还有 {data.data.records.length - 5} 条记录
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  )
}