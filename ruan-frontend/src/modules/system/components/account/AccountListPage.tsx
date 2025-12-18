'use client'

import { useState } from 'react'
import { Plus, Search, MoreHorizontal, Edit, Trash2, Eye, Download, Upload, RefreshCw } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Card, CardContent } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'

import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { useAccounts } from '../../hooks/useAccounts'
import { PageLoading } from '@/modules/commons/components/Loading'
import { Breadcrumb } from '@/modules/commons/components/Breadcrumb'
import { ColumnControl, type ColumnConfig } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import type { SysAccountQueryDto } from '../../types/account'

const defaultQuery: SysAccountQueryDto = {
  pageNum: 1,
  pageSize: 10,
  loginName: '',
  nickname: '',
  realName: '',
}

// 默认列配置
const defaultColumns: ColumnConfig[] = [
  { key: 'loginName', label: '登录名', visible: true },
  { key: 'nickname', label: '昵称', visible: true },
  { key: 'realName', label: '真实姓名', visible: true },
  { key: 'email', label: '邮箱', visible: true },
  { key: 'mobile', label: '手机号', visible: true },
  { key: 'status', label: '状态', visible: true },
  { key: 'created', label: '创建时间', visible: true },
]

export function AccountListPage() {
  const { params, updateParams } = useUrlSearchParams(defaultQuery)
  const { data, isLoading, error } = useAccounts(params)
  
  const [searchForm, setSearchForm] = useState({
    loginName: params.loginName || '',
    nickname: params.nickname || '',
    realName: params.realName || '',
  })

  // 列控制状态
  const [columns, setColumns] = useState<ColumnConfig[]>(defaultColumns)
  
  // 选中状态
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  const handleSearch = () => {
    updateParams({
      ...searchForm,
      pageNum: 1, // 重置到第一页
    })
  }

  const handleReset = () => {
    const resetForm = { loginName: '', nickname: '', realName: '' }
    setSearchForm(resetForm)
    updateParams({
      ...resetForm,
      pageNum: 1,
    })
  }

  const handlePageChange = (page: number) => {
    updateParams({ pageNum: page })
  }

  const handlePageSizeChange = (pageSize: number) => {
    updateParams({ pageSize, pageNum: 1 })
  }

  // 处理全选
  const handleSelectAll = (checked: boolean) => {
    if (checked) {
      setSelectedIds(accounts.map(account => account.id))
    } else {
      setSelectedIds([])
    }
  }

  // 处理单选
  const handleSelectOne = (id: number, checked: boolean) => {
    if (checked) {
      setSelectedIds(prev => [...prev, id])
    } else {
      setSelectedIds(prev => prev.filter(selectedId => selectedId !== id))
    }
  }

  // 批量操作
  const handleBatchDelete = () => {
    if (selectedIds.length === 0) return
    // TODO: 实现批量删除逻辑
    console.log('批量删除:', selectedIds)
  }

  const handleExport = () => {
    // TODO: 实现导出逻辑
    console.log('导出数据')
  }

  const handleImport = () => {
    // TODO: 实现导入逻辑
    console.log('导入数据')
  }

  const handleRefresh = () => {
    window.location.reload()
  }

  if (isLoading) {
    return <PageLoading text="加载账户列表..." />
  }

  if (error) {
    return (
      <div className="text-center py-12">
        <p className="text-red-600">加载失败: {error.message}</p>
        <Button 
          onClick={() => window.location.reload()} 
          className="mt-4"
        >
          重新加载
        </Button>
      </div>
    )
  }

  const accounts = data?.data?.records || []
  const total = data?.data?.total || 0
  const currentPage = data?.data?.current || 1
  const currentPageSize = data?.data?.size || 10

  // 检查是否应该全选
  const shouldSelectAll = accounts.length > 0 && selectedIds.length === accounts.length

  return (
    <div className="space-y-3">
      {/* 面包屑导航 */}
      <div className="mb-3">
        <Breadcrumb 
          items={[
            { label: '系统管理', href: '/dashboard/system' },
            { label: '账户管理' }
          ]} 
        />
      </div>

      {/* 搜索表单 */}
      <div className="flex items-center gap-4 flex-wrap py-2 px-4 bg-white rounded-lg">
        <Input
          placeholder="登录名"
          value={searchForm.loginName}
          onChange={(e) => setSearchForm(prev => ({ ...prev, loginName: e.target.value }))}
          className="w-40 bg-white"
        />
        <Input
          placeholder="昵称"
          value={searchForm.nickname}
          onChange={(e) => setSearchForm(prev => ({ ...prev, nickname: e.target.value }))}
          className="w-40 bg-white"
        />
        <Input
          placeholder="真实姓名"
          value={searchForm.realName}
          onChange={(e) => setSearchForm(prev => ({ ...prev, realName: e.target.value }))}
          className="w-40 bg-white"
        />
        <Button onClick={handleSearch}>
          <Search className="mr-2 h-4 w-4" />
          搜索
        </Button>
        <Button variant="outline" onClick={handleReset}>
          重置
        </Button>
      </div>

      {/* 功能按钮区域 */}
      <div className="flex items-center justify-between py-2">
        <div className="flex items-center gap-2">
          <Button>
            <Plus className="mr-2 h-4 w-4" />
            新增账户
          </Button>
          <Button 
            variant="outline" 
            onClick={handleBatchDelete}
            disabled={selectedIds.length === 0}
          >
            <Trash2 className="mr-2 h-4 w-4" />
            批量删除
          </Button>
          <Button variant="outline" onClick={handleExport}>
            <Download className="mr-2 h-4 w-4" />
            导出
          </Button>
          <Button variant="outline" onClick={handleImport}>
            <Upload className="mr-2 h-4 w-4" />
            导入
          </Button>
          <Button variant="outline" onClick={handleRefresh}>
            <RefreshCw className="mr-2 h-4 w-4" />
            刷新
          </Button>
        </div>
        
        <div className="flex items-center gap-2">
          <ColumnControl 
            columns={columns} 
            onColumnChange={setColumns} 
          />
        </div>
      </div>

      {/* 数据表格 */}
      <Card>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead className="w-12 pl-6">
                  <Checkbox
                    checked={shouldSelectAll}
                    onCheckedChange={handleSelectAll}
                  />
                </TableHead>
                {columns.filter(col => col.visible).map(column => (
                  <TableHead key={column.key}>
                    {column.label}
                  </TableHead>
                ))}
                <TableHead className="text-right pr-6 w-24">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {accounts.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={columns.filter(col => col.visible).length + 2} className="text-center py-12 text-gray-500">
                    暂无数据
                  </TableCell>
                </TableRow>
              ) : (
                accounts.map((account) => (
                  <TableRow key={account.id}>
                    <TableCell className="pl-6">
                      <Checkbox
                        checked={selectedIds.includes(account.id)}
                        onCheckedChange={(checked) => handleSelectOne(account.id, checked as boolean)}
                      />
                    </TableCell>
                    
                    {columns.filter(col => col.visible).map(column => (
                      <TableCell key={column.key}>
                        {column.key === 'loginName' && (
                          <span className="font-medium">{account.loginName}</span>
                        )}
                        {column.key === 'nickname' && (account.nickname || '-')}
                        {column.key === 'realName' && (account.realName || '-')}
                        {column.key === 'email' && (account.email || '-')}
                        {column.key === 'mobile' && (account.mobile || '-')}
                        {column.key === 'status' && (
                          <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
                            account.status === 1 
                              ? 'bg-green-100 text-green-800' 
                              : 'bg-red-100 text-red-800'
                          }`}>
                            {account.status === 1 ? '启用' : '禁用'}
                          </span>
                        )}
                        {column.key === 'created' && (account.created || '-')}
                      </TableCell>
                    ))}
                    
                    <TableCell className="text-right pr-6">
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild>
                          <Button variant="ghost" className="h-8 w-8 p-0">
                            <MoreHorizontal className="h-4 w-4" />
                          </Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem>
                            <Eye className="mr-2 h-4 w-4" />
                            查看详情
                          </DropdownMenuItem>
                          <DropdownMenuItem>
                            <Edit className="mr-2 h-4 w-4" />
                            编辑
                          </DropdownMenuItem>
                          <DropdownMenuItem className="text-red-600">
                            <Trash2 className="mr-2 h-4 w-4" />
                            删除
                          </DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>

        </CardContent>
      </Card>

      {/* 分页器 */}
      <Pagination
        current={currentPage}
        total={total}
        pageSize={currentPageSize}
        onPageChange={handlePageChange}
        onPageSizeChange={handlePageSizeChange}
        selectedCount={selectedIds.length}
      />
    </div>
  )
}