'use client'

import { useState, useEffect } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { useDictData, getGlobalDictStatus, refreshGlobalDictData } from '@/hooks/useDictData'
import type { SysDictDataSimple } from '@/modules/system/sysDictData/sysDictData.types'
import { DictLabel } from '@/components/DictLabel'
import { toast } from 'sonner'

export default function DictPerformanceTestPage() {
  const [status, setStatus] = useState(getGlobalDictStatus())

  // 测试几个常用字典数据加载
  const { data: menuTypeData, isLoading: menuTypeLoading } = useDictData('sys_menu_menu_type')
  const { data: accountStatusData, isLoading: accountStatusLoading } = useDictData('sys_account_status')
  const { data: yesNoData, isLoading: yesNoLoading } = useDictData('YES_NO')

  // 定时更新状态
  useEffect(() => {
    const interval = setInterval(() => {
      setStatus(getGlobalDictStatus())
    }, 1000)

    return () => clearInterval(interval)
  }, [])

  // 手动刷新字典数据
  const handleRefreshDict = async () => {
    try {
      toast.info('正在刷新字典数据...')
      await refreshGlobalDictData()
      setStatus(getGlobalDictStatus())
      toast.success('字典数据刷新成功')
    } catch (error) {
      console.error('刷新字典数据失败:', error)
      toast.error('字典数据刷新失败')
    }
  }

  // 显示字典数据详情
  const showDictDetails = (dictCode: string, data: SysDictDataSimple[]) => {
    console.log(`字典 ${dictCode} 数据:`, data)
    toast.success(`字典 ${dictCode} 包含 ${data?.length || 0} 条数据，详情已输出到控制台`)
  }

  return (
    <div className="container mx-auto p-6 space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">字典数据性能测试</h1>
        <Button onClick={handleRefreshDict} variant="outline">
          刷新字典数据
        </Button>
      </div>

      {/* 全局状态卡片 */}
      <Card>
        <CardHeader>
          <CardTitle>全局字典状态</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="flex items-center gap-4">
            <Badge variant={status.isLoaded ? "default" : "secondary"}>
              {status.isLoaded ? "已加载" : "未加载"}
            </Badge>
            <span>字典类型数量: {status.dictCount}</span>
          </div>
          
          <div>
            <h4 className="font-medium mb-2">已加载的字典类型:</h4>
            <div className="flex flex-wrap gap-2">
              {status.dictCodes.map(code => (
                <Badge key={code} variant="outline" className="text-xs">
                  {code}
                </Badge>
              ))}
            </div>
          </div>
        </CardContent>
      </Card>

      {/* 字典数据测试 */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Card>
          <CardHeader>
            <CardTitle className="text-lg">菜单类型字典</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="flex items-center gap-2">
              <Badge variant={menuTypeLoading ? "secondary" : "default"}>
                {menuTypeLoading ? "加载中" : "已加载"}
              </Badge>
              <span className="text-sm">数量: {menuTypeData?.length || 0}</span>
            </div>
            
            <div className="space-y-2">
              <h5 className="font-medium">数据展示:</h5>
              <div className="space-y-1">
                <div>目录: <DictLabel dictCode="sys_menu_menu_type" value="1" /></div>
                <div>菜单: <DictLabel dictCode="sys_menu_menu_type" value="2" /></div>
                <div>按钮: <DictLabel dictCode="sys_menu_menu_type" value="3" /></div>
              </div>
            </div>
            
            <Button 
              size="sm" 
              variant="outline" 
              onClick={() => showDictDetails('sys_menu_menu_type', menuTypeData || [])}
            >
              查看详情
            </Button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-lg">账户状态字典</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="flex items-center gap-2">
              <Badge variant={accountStatusLoading ? "secondary" : "default"}>
                {accountStatusLoading ? "加载中" : "已加载"}
              </Badge>
              <span className="text-sm">数量: {accountStatusData?.length || 0}</span>
            </div>
            
            <div className="space-y-2">
              <h5 className="font-medium">数据展示:</h5>
              <div className="space-y-1">
                <div>正常: <DictLabel dictCode="sys_account_status" value="1" /></div>
                <div>冻结: <DictLabel dictCode="sys_account_status" value="-1" /></div>
              </div>
            </div>
            
            <Button 
              size="sm" 
              variant="outline" 
              onClick={() => showDictDetails('sys_account_status', accountStatusData || [])}
            >
              查看详情
            </Button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-lg">是否字典</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="flex items-center gap-2">
              <Badge variant={yesNoLoading ? "secondary" : "default"}>
                {yesNoLoading ? "加载中" : "已加载"}
              </Badge>
              <span className="text-sm">数量: {yesNoData?.length || 0}</span>
            </div>
            
            <div className="space-y-2">
              <h5 className="font-medium">数据展示:</h5>
              <div className="space-y-1">
                <div>是: <DictLabel dictCode="YES_NO" value="1" /></div>
                <div>否: <DictLabel dictCode="YES_NO" value="0" /></div>
              </div>
            </div>
            
            <Button 
              size="sm" 
              variant="outline" 
              onClick={() => showDictDetails('YES_NO', yesNoData || [])}
            >
              查看详情
            </Button>
          </CardContent>
        </Card>
      </div>

      {/* 字典组件测试 */}
      <Card>
        <CardHeader>
          <CardTitle>字典组件测试</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="space-y-2">
              <h5 className="font-medium">DictLabel 组件测试:</h5>
              <div className="space-y-1">
                <div>菜单类型 - 目录: <DictLabel dictCode="sys_menu_menu_type" value="1" /></div>
                <div>菜单类型 - 菜单: <DictLabel dictCode="sys_menu_menu_type" value="2" mode="badge" /></div>
                <div>账户状态 - 正常: <DictLabel dictCode="sys_account_status" value="1" mode="badge" useTagColor /></div>
                <div>是否 - 是: <DictLabel dictCode="YES_NO" value="1" /></div>
                <div>是否 - 否: <DictLabel dictCode="YES_NO" value="0" /></div>
              </div>
            </div>
            
            <div className="space-y-2">
              <h5 className="font-medium">数据结构验证:</h5>
              <div className="text-xs space-y-1">
                <div>菜单类型数据: {JSON.stringify(menuTypeData?.slice(0, 1), null, 2)}</div>
                <div>账户状态数据: {JSON.stringify(accountStatusData?.slice(0, 1), null, 2)}</div>
              </div>
            </div>
          </div>
        </CardContent>
      </Card>
      <Card>
        <CardHeader>
          <CardTitle>优化说明</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          <div className="text-sm space-y-2">
            <p><strong>设计原则:</strong></p>
            <ul className="list-disc list-inside ml-4 space-y-1">
              <li>页面加载时一次性下载全部字典数据</li>
              <li>使用字典的地方直接从本地内存获取</li>
              <li>字典数据永不过期，减少不必要的网络请求</li>
              <li>前端不定义字典编码，完全由后端数据驱动</li>
            </ul>
            <p><strong>性能优势:</strong></p>
            <ul className="list-disc list-inside ml-4 space-y-1">
              <li>减少HTTP请求数量，只有一次初始化请求</li>
              <li>组件使用字典数据时无网络延迟</li>
              <li>简化前端代码，无需管理复杂的缓存策略</li>
              <li>支持手动刷新，管理员更新字典后可立即生效</li>
            </ul>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}