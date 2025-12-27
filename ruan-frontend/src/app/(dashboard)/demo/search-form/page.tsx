'use client'

import React, { useState } from 'react'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

// 演示用的搜索字段配置
const demoSearchFields: SearchField[] = [
  {
    key: 'name',
    label: '姓名',
    type: 'text',
    placeholder: '请输入姓名',
    width: '160px'
  },
  {
    key: 'email',
    label: '邮箱',
    type: 'text',
    placeholder: '请输入邮箱',
    width: '180px'
  },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    options: [
      { label: '启用', value: 1 },
      { label: '禁用', value: 0 }
    ],
    width: '100px'
  },
  {
    key: 'department',
    label: '部门',
    type: 'select',
    options: [
      { label: '技术部', value: 'tech' },
      { label: '销售部', value: 'sales' },
      { label: '人事部', value: 'hr' }
    ],
    width: '120px'
  },
  // 以下字段默认会被折叠
  {
    key: 'phone',
    label: '手机号',
    type: 'text',
    placeholder: '请输入手机号',
    width: '140px'
  },
  {
    key: 'age',
    label: '年龄',
    type: 'number',
    placeholder: '请输入年龄',
    width: '100px'
  },
  {
    key: 'address',
    label: '地址',
    type: 'text',
    placeholder: '请输入地址',
    width: '200px'
  },
  {
    key: 'createTime',
    label: '创建时间',
    type: 'text',
    placeholder: '请选择创建时间',
    width: '160px'
  },
  {
    key: 'remark',
    label: '备注',
    type: 'text',
    placeholder: '请输入备注',
    width: '160px'
  }
]

export default function SearchFormDemoPage() {
  const [searchParams, setSearchParams] = useState<Record<string, any>>({})
  const [loading, setLoading] = useState(false)

  const handleSearch = (params: Record<string, any>) => {
    console.log('搜索参数:', params)
    setSearchParams(params)
    
    // 模拟搜索加载
    setLoading(true)
    setTimeout(() => {
      setLoading(false)
    }, 1000)
  }

  const handleReset = () => {
    console.log('重置搜索')
    setSearchParams({})
  }

  return (
    <div className="container mx-auto p-6 space-y-6">
      <div className="space-y-2">
        <h1 className="text-3xl font-bold">SearchForm 折叠功能演示</h1>
        <p className="text-gray-600">
          演示 SearchForm 组件的查询条件折叠/展开功能
        </p>
      </div>

      <div className="grid gap-6">
        {/* 默认配置演示 */}
        <Card>
          <CardHeader>
            <CardTitle>默认配置（显示前4个字段）</CardTitle>
            <CardDescription>
              当字段数量超过4个时，多余字段会被折叠，用户可以点击"展开"按钮查看所有字段
            </CardDescription>
          </CardHeader>
          <CardContent>
            <SearchForm
              fields={demoSearchFields}
              initialValues={searchParams}
              onSearch={handleSearch}
              onReset={handleReset}
              loading={loading}
            />
          </CardContent>
        </Card>

        {/* 自定义显示数量演示 */}
        <Card>
          <CardHeader>
            <CardTitle>自定义显示数量（显示前2个字段）</CardTitle>
            <CardDescription>
              通过 defaultVisibleCount 属性可以自定义默认显示的字段数量
            </CardDescription>
          </CardHeader>
          <CardContent>
            <SearchForm
              fields={demoSearchFields}
              initialValues={searchParams}
              onSearch={handleSearch}
              onReset={handleReset}
              loading={loading}
              defaultVisibleCount={2}
            />
          </CardContent>
        </Card>

        {/* 禁用折叠演示 */}
        <Card>
          <CardHeader>
            <CardTitle>禁用折叠功能</CardTitle>
            <CardDescription>
              通过 disableCollapse 属性可以禁用折叠功能，始终显示所有字段
            </CardDescription>
          </CardHeader>
          <CardContent>
            <SearchForm
              fields={demoSearchFields}
              initialValues={searchParams}
              onSearch={handleSearch}
              onReset={handleReset}
              loading={loading}
              disableCollapse={true}
            />
          </CardContent>
        </Card>

        {/* 少量字段演示 */}
        <Card>
          <CardHeader>
            <CardTitle>少量字段（不会折叠）</CardTitle>
            <CardDescription>
              当字段数量不超过阈值时，不会显示折叠功能
            </CardDescription>
          </CardHeader>
          <CardContent>
            <SearchForm
              fields={demoSearchFields.slice(0, 3)}
              initialValues={searchParams}
              onSearch={handleSearch}
              onReset={handleReset}
              loading={loading}
            />
          </CardContent>
        </Card>

        {/* 搜索结果显示 */}
        {Object.keys(searchParams).length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle>当前搜索参数</CardTitle>
            </CardHeader>
            <CardContent>
              <pre className="bg-gray-100 p-4 rounded-lg text-sm overflow-x-auto">
                {JSON.stringify(searchParams, null, 2)}
              </pre>
            </CardContent>
          </Card>
        )}
      </div>
    </div>
  )
}