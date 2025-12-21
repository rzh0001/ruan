'use client'

import { useState, useRef, useEffect } from 'react'
import { Plus, Search, MoreHorizontal, Edit, Trash2, Eye, Download, Upload, RefreshCw, RotateCcw } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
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
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'

import { 
  useAccounts,
  useCreateAccount,
  useUpdateAccount,
  useDeleteAccount,
  useBatchDeleteAccounts
} from '../hooks/useAccounts'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { ColumnControl, type ColumnConfig } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { AccountForm } from './AccountForm'
import type { SysAccountQueryDto, SysAccount, SysAccountCreateDto, SysAccountUpdateDto } from '../types/account'
import { TableDataState } from '@/modules/commons/components/DataState'
import { toast } from 'sonner'

const defaultQuery: SysAccountQueryDto = {
  pageNum: 1,
  pageSize: 10,
  loginName: '',
  nickname: '',
  realName: '',
  email: '',
  status: undefined,
  deptId: undefined,
}

// 默认列配置 - 包含所有可显示的字段
const defaultColumns: ColumnConfig[] = [
  { key: 'id', label: 'ID', visible: true },
  { key: 'loginName', label: '登录名', visible: true },
  { key: 'nickname', label: '昵称', visible: true },
  { key: 'realName', label: '真实姓名', visible: true },
  { key: 'email', label: '邮箱', visible: true },
  { key: 'mobile', label: '手机号', visible: true },
  { key: 'accountType', label: '账户类型', visible: false },
  { key: 'avatar', label: '头像', visible: false },
  { key: 'dataScope', label: '数据权限', visible: false },
  { key: 'status', label: '状态', visible: true },
  { key: 'remark', label: '备注', visible: false },
  { key: 'deptId', label: '部门ID', visible: false },
  { key: 'positionId', label: '职位ID', visible: false },
  { key: 'isDeptLeader', label: '部门主管', visible: false },
  { key: 'created', label: '创建时间', visible: true },
  { key: 'updated', label: '更新时间', visible: false },
  { key: 'createdBy', label: '创建人', visible: false },
  { key: 'updatedBy', label: '更新人', visible: false },
]

export function AccountListPage() {
  // 使用URL查询参数管理，支持页面刷新和直接访问
  const { params: queryParams, updateParams } = useUrlSearchParams<SysAccountQueryDto>(defaultQuery)
  
  // 使用TanStack Query（已禁用缓存）
  const { data, isLoading, error, refetch } = useAccounts(queryParams)
  
  // 错误处理 - 显示toast提示但不阻止页面渲染
  useEffect(() => {
    if (error) {
      toast.error(`数据加载失败: ${error.message}`)
    }
  }, [error])
  
  // 无缓存mutations
  const createAccountMutation = useCreateAccount()
  const updateAccountMutation = useUpdateAccount()
  const deleteAccountMutation = useDeleteAccount()
  const batchDeleteAccountsMutation = useBatchDeleteAccounts()
  
  // 搜索表单状态 - 从URL参数初始化
  const [searchForm, setSearchForm] = useState({
    loginName: queryParams.loginName || '',
    nickname: queryParams.nickname || '',
    realName: queryParams.realName || '',
    email: queryParams.email || '',
    status: queryParams.status?.[0] !== undefined ? queryParams.status[0] : undefined,
    deptId: queryParams.deptId?.[0] !== undefined ? queryParams.deptId[0] : undefined,
  })

  // 当URL参数变化时，同步更新搜索表单
  useEffect(() => {
    setSearchForm({
      loginName: queryParams.loginName || '',
      nickname: queryParams.nickname || '',
      realName: queryParams.realName || '',
      email: queryParams.email || '',
      status: queryParams.status?.[0] !== undefined ? queryParams.status[0] : undefined,
      deptId: queryParams.deptId?.[0] !== undefined ? queryParams.deptId[0] : undefined,
    })
  }, [queryParams.loginName, queryParams.nickname, queryParams.realName, queryParams.email, queryParams.status, queryParams.deptId])

  // 列控制状态
  const [columns, setColumns] = useState<ColumnConfig[]>(defaultColumns)
  
  // 选中状态
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 弹窗状态
  const [dialogOpen, setDialogOpen] = useState(false)
  const [dialogMode, setDialogMode] = useState<'create' | 'edit' | 'detail'>('create')
  const [currentAccount, setCurrentAccount] = useState<SysAccount | null>(null)
  const [loading, setLoading] = useState(false)

  // 确认删除对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{
    type: 'single' | 'batch'
    account?: SysAccount
    ids?: number[]
  } | null>(null)

  // 导入弹框状态
  const [importDialogOpen, setImportDialogOpen] = useState(false)
  const [selectedFile, setSelectedFile] = useState<File | null>(null)

  // 文件上传引用
  const fileInputRef = useRef<HTMLInputElement>(null)

  const handleSearch = () => {
    const searchParams: any = { pageNum: 1 }
    
    if (searchForm.loginName?.trim()) searchParams.loginName = searchForm.loginName.trim()
    if (searchForm.nickname?.trim()) searchParams.nickname = searchForm.nickname.trim()
    if (searchForm.realName?.trim()) searchParams.realName = searchForm.realName.trim()
    if (searchForm.email?.trim()) searchParams.email = searchForm.email.trim()
    if (searchForm.status !== undefined) searchParams.status = [searchForm.status]
    if (searchForm.deptId !== undefined) searchParams.deptId = [searchForm.deptId]
    
    updateParams(searchParams)
  }

  const handleReset = () => {
    setSearchForm({ 
      loginName: '', 
      nickname: '', 
      realName: '', 
      email: '', 
      status: undefined, 
      deptId: undefined 
    })
    
    // 直接跳转到清空参数的URL
    window.location.href = window.location.pathname + '?pageNum=1&pageSize=' + (queryParams.pageSize || 10)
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
    
    setDeleteTarget({
      type: 'batch',
      ids: selectedIds
    })
    setDeleteDialogOpen(true)
  }

  const confirmBatchDelete = async () => {
    if (!deleteTarget?.ids) return

    try {
      await batchDeleteAccountsMutation.mutateAsync(deleteTarget.ids)
      // 清空选中状态
      setSelectedIds([])
      // 刷新列表
      refetch()
    } finally {
      setDeleteDialogOpen(false)
      setDeleteTarget(null)
    }
  }

  const handleExport = () => {
    // TODO: 实现导出逻辑
    console.log('导出数据')
  }

  const handleImport = () => {
    setImportDialogOpen(true)
  }

  const handleFileSelect = () => {
    fileInputRef.current?.click()
  }

  const handleImportConfirm = () => {
    if (!selectedFile) {
      toast.error('请选择要导入的文件')
      return
    }
    
    // TODO: 实现文件上传逻辑
    console.log('导入文件:', selectedFile.name)
    toast.success('文件导入成功')
    
    // 关闭弹框并重置状态
    setImportDialogOpen(false)
    setSelectedFile(null)
  }

  // 弹窗处理函数
  const handleCreate = () => {
    setDialogMode('create')
    setCurrentAccount(null)
    setDialogOpen(true)
  }

  const handleDetail = (account: SysAccount) => {
    setDialogMode('detail')
    setCurrentAccount(account)
    setDialogOpen(true)
  }

  const handleEdit = (account: SysAccount) => {
    setDialogMode('edit')
    setCurrentAccount(account)
    setDialogOpen(true)
  }

  // 表单提交处理
  const handleFormSubmit = async (data: SysAccountCreateDto | SysAccountUpdateDto) => {
    setLoading(true)
    try {
      if (dialogMode === 'create') {
        await createAccountMutation.mutateAsync(data as SysAccountCreateDto)
      } else if (dialogMode === 'edit') {
        await updateAccountMutation.mutateAsync(data as SysAccountUpdateDto)
      }
      setDialogOpen(false)
      // 刷新列表
      refetch()
    } catch (error) {
      console.error('操作失败:', error)
    } finally {
      setLoading(false)
    }
  }

  const handleDelete = (account: SysAccount) => {
    setDeleteTarget({
      type: 'single',
      account: account
    })
    setDeleteDialogOpen(true)
  }

  const confirmSingleDelete = async () => {
    if (!deleteTarget?.account) return

    try {
      await deleteAccountMutation.mutateAsync(deleteTarget.account.id)
      // 刷新列表
      refetch()
    } finally {
      setDeleteDialogOpen(false)
      setDeleteTarget(null)
    }
  }

  const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (file) {
      setSelectedFile(file)
      console.log('选择的文件:', file.name)
    }
  }

  // 渲染单元格内容的统一函数
  const renderCellContent = (account: SysAccount, columnKey: string) => {
    switch (columnKey) {
      case 'id':
        return account.id
      case 'loginName':
        return account.loginName
      case 'nickname':
        return account.nickname || '-'
      case 'realName':
        return account.realName || '-'
      case 'email':
        return account.email || '-'
      case 'mobile':
        return account.mobile || '-'
      case 'accountType':
        return (
          <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
            account.accountType === 1 
              ? 'bg-purple-100 text-purple-800' 
              : 'bg-blue-100 text-blue-800'
          }`}>
            {account.accountType === 1 ? '管理员' : '普通用户'}
          </span>
        )
      case 'avatar':
        return account.avatar ? (
          <img src={account.avatar} alt="头像" className="w-8 h-8 rounded-full" />
        ) : '-'
      case 'dataScope':
        return account.dataScope !== undefined ? (
          account.dataScope === 1 ? '全部' : 
          account.dataScope === 2 ? '部门及下级' : 
          account.dataScope === 3 ? '仅本部门' : 
          account.dataScope === 4 ? '仅本人' : '-'
        ) : '-'
      case 'status':
        return (
          <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
            account.status === 1 
              ? 'bg-green-100 text-green-800' 
              : 'bg-red-100 text-red-800'
          }`}>
            {account.status === 1 ? '启用' : '禁用'}
          </span>
        )
      case 'remark':
        return (
          <span className="max-w-xs truncate block" title={account.remark}>
            {account.remark || '-'}
          </span>
        )
      case 'deptId':
        return account.deptId || '-'
      case 'positionId':
        return account.positionId || '-'
      case 'isDeptLeader':
        return account.isDeptLeader === 1 ? '是' : '否'
      case 'created':
        return account.created || '-'
      case 'updated':
        return account.updated || '-'
      case 'createdBy':
        return account.createdBy || '-'
      case 'updatedBy':
        return account.updatedBy || '-'
      default:
        return '-'
    }
  }

  const accounts: SysAccount[] = data?.data?.records || []
  const total = data?.data?.totalRow || 0  // 使用totalRow字段
  const currentPage = queryParams.pageNum || 1
  const currentPageSize = queryParams.pageSize || 10

  // 检查是否应该全选
  const shouldSelectAll = accounts.length > 0 && selectedIds.length === accounts.length

  // 检查是否有输入值（用于控制重置按钮显示）
  const hasSearchValues = searchForm.loginName || searchForm.nickname || searchForm.realName || 
                          searchForm.email || searchForm.status !== undefined || searchForm.deptId !== undefined

  return (
    <div className="space-y-4 relative">
      {/* 第一行：功能区 */}
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">账户管理</h1>
        <div className="flex items-center gap-2">
          <Button onClick={handleCreate}>
            <Plus className="mr-2 h-4 w-4" />
            新增
          </Button>
          <Button 
            variant="outline" 
            onClick={() => refetch()}
            disabled={isLoading}
          >
            <RefreshCw className={`mr-2 h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
            刷新
          </Button>
          <Button variant="outline" onClick={handleImport}>
            <Upload className="mr-2 h-4 w-4" />
            导入
          </Button>
          <Button variant="outline" onClick={handleExport}>
            <Download className="mr-2 h-4 w-4" />
            导出
          </Button>
        </div>
      </div>

      {/* 第二行：查询条件区 */}
      <div className="flex items-center justify-between gap-4">
        <form 
          onSubmit={(e) => {
            e.preventDefault()
            handleSearch()
          }}
          onReset={(e) => {
            e.preventDefault()
            handleReset()
          }}
          className="flex items-center gap-4 flex-wrap"
        >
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
          <Input
            placeholder="邮箱"
            value={searchForm.email}
            onChange={(e) => setSearchForm(prev => ({ ...prev, email: e.target.value }))}
            className="w-40 bg-white"
          />
          <Select
            value={searchForm.status !== undefined ? searchForm.status.toString() : 'all'}
            onValueChange={(value) => setSearchForm(prev => ({ 
              ...prev, 
              status: value === 'all' ? undefined : Number(value) 
            }))}
          >
            <SelectTrigger className="w-32 bg-white">
              <SelectValue>
                {searchForm.status === undefined ? '全部状态' : 
                 searchForm.status === 0 ? '禁用' : 
                 searchForm.status === 1 ? '启用' : '全部状态'}
              </SelectValue>
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all">全部状态</SelectItem>
              <SelectItem value="0">禁用</SelectItem>
              <SelectItem value="1">启用</SelectItem>
            </SelectContent>
          </Select>
          <Input
            type="number"
            placeholder="部门ID"
            value={searchForm.deptId !== undefined ? searchForm.deptId : ''}
            onChange={(e) => setSearchForm(prev => ({ 
              ...prev, 
              deptId: e.target.value === '' ? undefined : Number(e.target.value) 
            }))}
            className="w-32 bg-white"
          />
          <Button type="submit" disabled={isLoading}>
            <Search className={`mr-2 h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
            {isLoading ? '查询中...' : error ? '重试' : '搜索'}
          </Button>
          {hasSearchValues && (
            <Button type="reset" variant="outline" disabled={isLoading}>
              <RotateCcw className="mr-2 h-4 w-4" />
              重置
            </Button>
          )}
        </form>
        
        <div className="flex items-center gap-2">
          <ColumnControl 
            columns={columns} 
            onColumnChange={setColumns} 
          />
        </div>
      </div>

      {/* 数据表格 */}
      <div className="border rounded-lg bg-white overflow-hidden relative">
        {/* Loading遮罩层 */}
        {isLoading && (
          <div className="absolute inset-0 bg-white bg-opacity-75 flex items-center justify-center z-10">
            <div className="flex items-center space-x-2">
              <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600"></div>
              <span className="text-gray-600">查询中...</span>
            </div>
          </div>
        )}
        
        <Table className="[&_tr]:h-12">
          <TableHeader>
            <TableRow className="h-10">
              <TableHead className="w-12 pl-6 py-2">
                <Checkbox
                  checked={shouldSelectAll}
                  onCheckedChange={handleSelectAll}
                  disabled={isLoading}
                />
              </TableHead>
              {columns.filter(col => col.visible).map(column => (
                <TableHead key={column.key} className="py-2">
                  {column.label}
                </TableHead>
              ))}
              <TableHead className="text-right pr-6 w-24 py-2">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableDataState
              colSpan={columns.filter(col => col.visible).length + 2}
              loading={isLoading}
              error={error}
              empty={!data || accounts.length === 0}
              onRetry={() => refetch()}
            >
              {accounts.map((account) => (
                <TableRow key={account.id} className="h-12">
                  <TableCell className="pl-6 py-2">
                    <Checkbox
                      checked={selectedIds.includes(account.id)}
                      onCheckedChange={(checked) => handleSelectOne(account.id, checked as boolean)}
                    />
                  </TableCell>
                  
                  {columns.filter(col => col.visible).map(column => (
                    <TableCell key={column.key}>
                      {renderCellContent(account, column.key)}
                    </TableCell>
                  ))}
                  
                  <TableCell className="text-right pr-6 py-2">
                    <DropdownMenu>
                      <DropdownMenuTrigger asChild>
                        <Button variant="ghost" className="h-8 w-8 p-0">
                          <MoreHorizontal className="h-4 w-4" />
                        </Button>
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="end">
                        <DropdownMenuItem onClick={() => handleDetail(account)}>
                          <Eye className="mr-2 h-4 w-4" />
                          查看详情
                        </DropdownMenuItem>
                        <DropdownMenuItem onClick={() => handleEdit(account)}>
                          <Edit className="mr-2 h-4 w-4" />
                          编辑
                        </DropdownMenuItem>
                        <DropdownMenuItem 
                          className="text-red-600"
                          onClick={() => handleDelete(account)}
                        >
                          <Trash2 className="mr-2 h-4 w-4" />
                          删除
                        </DropdownMenuItem>
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </TableCell>
                </TableRow>
              ))}
            </TableDataState>
          </TableBody>
          </Table>
        </div>

      {/* 分页器 - 只在没有错误时显示 */}
      {!error && (
        <Pagination
          current={currentPage}
          total={total}
          pageSize={currentPageSize}
          onPageChange={handlePageChange}
          onPageSizeChange={handlePageSizeChange}
        />
      )}

      {/* 批量操作悬浮区域 - 仅在多选且无错误时显示 */}
      {selectedIds.length > 0 && !error && (
        <div className="fixed bottom-6 left-1/2 transform -translate-x-1/2 z-50">
          <div className="bg-white border border-gray-200 rounded-lg shadow-lg px-6 py-3 flex items-center gap-4">
            <span className="text-sm text-gray-600">
              已选择 {selectedIds.length} 项
            </span>
            <div className="flex items-center gap-2">
              <Button 
                variant="outline" 
                size="sm"
                onClick={handleBatchDelete}
              >
                <Trash2 className="mr-2 h-4 w-4" />
                批量删除
              </Button>
              <Button 
                variant="outline" 
                size="sm"
                onClick={() => setSelectedIds([])}
              >
                取消选择
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 隐藏的文件输入 */}
      <input
        type="file"
        ref={fileInputRef}
        onChange={handleFileChange}
        accept=".xlsx,.xls,.csv"
        style={{ display: 'none' }}
      />

      {/* 账户弹窗 */}
      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="sm:max-w-[500px] max-h-[85vh] overflow-y-auto mx-4 sm:mx-0">
          <DialogHeader>
            <DialogTitle>
              {dialogMode === 'create' && '新增账户'}
              {dialogMode === 'edit' && '编辑账户'}
              {dialogMode === 'detail' && '账户详情'}
            </DialogTitle>
          </DialogHeader>
          
          <AccountForm
            mode={dialogMode}
            initialData={currentAccount || undefined}
            loading={loading}
            onSubmit={handleFormSubmit}
            onCancel={() => setDialogOpen(false)}
          />
        </DialogContent>
      </Dialog>

      {/* 导入弹框 */}
      <Dialog open={importDialogOpen} onOpenChange={setImportDialogOpen}>
        <DialogContent className="sm:max-w-[425px] mx-4 sm:mx-0">
          <DialogHeader>
            <DialogTitle>导入账户</DialogTitle>
          </DialogHeader>
          
          <div className="grid gap-4 py-4">
            <div className="space-y-4">
              <div className="text-sm text-gray-600">
                请选择要导入的Excel文件（支持.xlsx、.xls格式）
              </div>
              
              <div className="border-2 border-dashed border-gray-300 rounded-lg p-6 text-center">
                {selectedFile ? (
                  <div className="space-y-2">
                    <div className="text-sm font-medium text-gray-900">
                      已选择文件: {selectedFile.name}
                    </div>
                    <div className="text-xs text-gray-500">
                      文件大小: {(selectedFile.size / 1024).toFixed(2)} KB
                    </div>
                    <Button variant="outline" size="sm" onClick={handleFileSelect}>
                      重新选择
                    </Button>
                  </div>
                ) : (
                  <div className="space-y-2">
                    <Upload className="mx-auto h-8 w-8 text-gray-400" />
                    <div className="text-sm text-gray-600">
                      点击选择文件
                    </div>
                    <Button variant="outline" onClick={handleFileSelect}>
                      选择文件
                    </Button>
                  </div>
                )}
              </div>
              
              <div className="text-xs text-gray-500">
                支持的文件格式：.xlsx, .xls, .csv
              </div>
            </div>
          </div>
          
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => {
              setImportDialogOpen(false)
              setSelectedFile(null)
            }}>
              取消
            </Button>
            <Button onClick={handleImportConfirm} disabled={!selectedFile}>
              确认导入
            </Button>
          </div>
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <AlertDialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
        <AlertDialogContent className="mx-4 sm:mx-0">
          <AlertDialogHeader>
            <AlertDialogTitle>确认删除</AlertDialogTitle>
            <AlertDialogDescription>
              {deleteTarget?.type === 'single' && deleteTarget.account && (
                `确定要删除账户 "${deleteTarget.account.loginName}" 吗？此操作不可撤销。`
              )}
              {deleteTarget?.type === 'batch' && deleteTarget.ids && (
                `确定要删除选中的 ${deleteTarget.ids.length} 个账户吗？此操作不可撤销。`
              )}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={() => {
              setDeleteDialogOpen(false)
              setDeleteTarget(null)
            }}>
              取消
            </AlertDialogCancel>
            <AlertDialogAction
              onClick={deleteTarget?.type === 'single' ? confirmSingleDelete : confirmBatchDelete}
              className="bg-red-600 hover:bg-red-700"
            >
              确认删除
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}