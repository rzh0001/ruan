'use client'

import { useState, useRef, useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Plus, Search, MoreHorizontal, Edit, Trash2, Eye, Download, Upload, RefreshCw } from 'lucide-react'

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
  Dialog,
  DialogContent,
  DialogFooter,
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
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Form, FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'

import { 
  useAccounts,
  useCreateAccount,
  useUpdateAccount,
  useDeleteAccount,
  useBatchDeleteAccounts
} from '../../hooks/useAccounts'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { ColumnControl, type ColumnConfig } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import type { SysAccountQueryDto } from '../../types/account'
import { type SysAccount, type SysAccountCreateDto, type SysAccountUpdateDto } from '../../api/accounts'
import { toast } from 'sonner'

// Zod 验证 schema
const accountCreateSchema = z.object({
  loginName: z.string()
    .min(3, '登录名至少3个字符')
    .max(20, '登录名最多20个字符')
    .regex(/^[a-zA-Z0-9_]+$/, '登录名只能包含字母、数字和下划线'),
  password: z.string()
    .min(6, '密码至少6个字符')
    .max(20, '密码最多20个字符'),
  accountType: z.number().min(1).max(2),
  nickname: z.string().max(128, '昵称最多128个字符').optional(),
  mobile: z.string()
    .regex(/^1[3-9]\d{9}$/, '手机号格式不正确')
    .optional()
    .or(z.literal('')),
  email: z.string()
    .email('邮箱格式不正确')
    .max(64, '邮箱最多64个字符')
    .optional()
    .or(z.literal('')),
  realName: z.string().max(50, '真实姓名最多50个字符').optional(),
  status: z.number().min(0).max(1),
  remark: z.string().max(255, '备注最多255个字符').optional(),
})

const accountUpdateSchema = z.object({
  loginName: z.string()
    .min(3, '登录名至少3个字符')
    .max(20, '登录名最多20个字符')
    .regex(/^[a-zA-Z0-9_]+$/, '登录名只能包含字母、数字和下划线'),
  accountType: z.number().min(1).max(2),
  nickname: z.string().max(128, '昵称最多128个字符').optional(),
  mobile: z.string()
    .regex(/^1[3-9]\d{9}$/, '手机号格式不正确')
    .optional()
    .or(z.literal('')),
  email: z.string()
    .email('邮箱格式不正确')
    .max(64, '邮箱最多64个字符')
    .optional()
    .or(z.literal('')),
  realName: z.string().max(50, '真实姓名最多50个字符').optional(),
  status: z.number().min(0).max(1),
  remark: z.string().max(255, '备注最多255个字符').optional(),
})

type AccountCreateFormData = z.infer<typeof accountCreateSchema>
type AccountUpdateFormData = z.infer<typeof accountUpdateSchema>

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
]

export function AccountListPage() {
  // 使用URL查询参数管理，支持页面刷新和直接访问
  const { params: queryParams, updateParams } = useUrlSearchParams<SysAccountQueryDto>(defaultQuery)
  
  // 使用TanStack Query（已禁用缓存）
  const { data, isLoading, error, refetch } = useAccounts(queryParams)
  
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
  })

  // 当URL参数变化时，同步更新搜索表单
  useEffect(() => {
    setSearchForm({
      loginName: queryParams.loginName || '',
      nickname: queryParams.nickname || '',
      realName: queryParams.realName || '',
    })
  }, [queryParams.loginName, queryParams.nickname, queryParams.realName])

  // 列控制状态
  const [columns, setColumns] = useState<ColumnConfig[]>(defaultColumns)
  
  // 选中状态
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 弹窗状态
  const [dialogOpen, setDialogOpen] = useState(false)
  const [dialogMode, setDialogMode] = useState<'create' | 'edit' | 'detail'>('create')
  const [currentAccount, setCurrentAccount] = useState<SysAccount | null>(null)
  // React Hook Form 表单管理
  const createForm = useForm<AccountCreateFormData>({
    resolver: zodResolver(accountCreateSchema),
    defaultValues: {
      loginName: '',
      password: '',
      accountType: 2,
      nickname: '',
      mobile: '',
      email: '',
      realName: '',
      status: 1,
      remark: '',
    },
  })

  const updateForm = useForm<AccountUpdateFormData>({
    resolver: zodResolver(accountUpdateSchema),
    defaultValues: {
      loginName: '',
      accountType: 2,
      nickname: '',
      mobile: '',
      email: '',
      realName: '',
      status: 1,
      remark: '',
    },
  })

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
    // 更新URL查询参数，支持页面刷新和直接访问
    updateParams({
      ...searchForm,
      pageNum: 1, // 重置到第一页
    })
  }

  const handleReset = () => {
    const resetForm = { loginName: '', nickname: '', realName: '' }
    setSearchForm(resetForm)
    // 重置URL参数
    updateParams({
      loginName: '',
      nickname: '',
      realName: '',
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
    createForm.reset({
      loginName: '',
      password: '',
      accountType: 2,
      nickname: '',
      mobile: '',
      email: '',
      realName: '',
      status: 1,
      remark: '',
    })
    setCurrentAccount(null)
    setDialogOpen(true)
  }

  const handleDetail = (account: SysAccount) => {
    setDialogMode('detail')
    setCurrentAccount(account)
    // 详情模式不需要表单，只是显示数据
    setDialogOpen(true)
  }

  const handleEdit = (account: SysAccount) => {
    setDialogMode('edit')
    setCurrentAccount(account)
    updateForm.reset({
      loginName: account.loginName || '',
      accountType: account.accountType || 2,
      nickname: account.nickname || '',
      mobile: account.mobile || '',
      email: account.email || '',
      realName: account.realName || '',
      status: account.status || 1,
      remark: account.remark || '',
    })
    setDialogOpen(true)
  }

  // 创建账户表单提交
  const onCreateSubmit = async (data: AccountCreateFormData) => {
    setLoading(true)
    try {
      const createData: SysAccountCreateDto = {
        loginName: data.loginName.trim(),
        password: data.password.trim(),
        accountType: data.accountType,
        nickname: data.nickname?.trim() || undefined,
        mobile: data.mobile?.trim() || undefined,
        email: data.email?.trim() || undefined,
        realName: data.realName?.trim() || undefined,
        status: data.status,
        remark: data.remark?.trim() || undefined,
        // 其他字段使用默认值
        avatar: undefined,
        dataScope: 1, // 默认全部数据权限
        activationToken: undefined,
        activationExpired: undefined,
        activationDate: undefined,
        deptId: undefined,
        positionId: undefined,
        isDeptLeader: 0,
      }
      
      await createAccountMutation.mutateAsync(createData)
      setDialogOpen(false)
      // 刷新列表
      refetch()
    } catch (error) {
      console.error('创建失败:', error)
    } finally {
      setLoading(false)
    }
  }

  // 更新账户表单提交
  const onUpdateSubmit = async (data: AccountUpdateFormData) => {
    if (!currentAccount) return
    
    setLoading(true)
    try {
      const updateData: SysAccountUpdateDto = {
        id: currentAccount.id,
        loginName: data.loginName.trim(),
        accountType: data.accountType,
        nickname: data.nickname?.trim() || undefined,
        mobile: data.mobile?.trim() || undefined,
        email: data.email?.trim() || undefined,
        realName: data.realName?.trim() || undefined,
        status: data.status,
        remark: data.remark?.trim() || undefined,
        // 保持原有值
        password: undefined, // 编辑时不修改密码
        avatar: currentAccount.avatar,
        dataScope: currentAccount.dataScope,
        activationToken: currentAccount.activationToken,
        activationExpired: currentAccount.activationExpired,
        activationDate: currentAccount.activationDate,
        deptId: currentAccount.deptId,
        positionId: currentAccount.positionId,
        isDeptLeader: currentAccount.isDeptLeader,
        version: currentAccount.version, // 传递版本号用于乐观锁
      }
      
      await updateAccountMutation.mutateAsync(updateData)
      setDialogOpen(false)
      // 刷新列表
      refetch()
    } catch (error) {
      console.error('更新失败:', error)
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



  // 移除全页面loading，改为局部loading

  if (error) {
    return (
      <div className="text-center py-12">
        <p className="text-red-600">加载失败: {error.message}</p>
        <Button 
          onClick={() => refetch()} 
          className="mt-4"
        >
          重新加载
        </Button>
      </div>
    )
  }

  const accounts: SysAccount[] = data?.data?.records || []
  const total = data?.data?.totalRow || 0
  const currentPage = queryParams.pageNum || 1
  const currentPageSize = queryParams.pageSize || 10

  // 检查是否应该全选
  const shouldSelectAll = accounts.length > 0 && selectedIds.length === accounts.length

  // 检查是否有输入值（用于控制重置按钮显示）
  const hasSearchValues = searchForm.loginName || searchForm.nickname || searchForm.realName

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
        <div className="flex items-center gap-4 flex-wrap">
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
          <Button onClick={handleSearch} disabled={isLoading}>
            <Search className={`mr-2 h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
            {isLoading ? '查询中...' : '搜索'}
          </Button>
          {hasSearchValues && (
            <Button variant="outline" onClick={handleReset} disabled={isLoading}>
              重置
            </Button>
          )}
        </div>
        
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
            {!data || accounts.length === 0 ? (
              <TableRow>
                <TableCell colSpan={columns.filter(col => col.visible).length + 2} className="text-center py-8 text-gray-500">
                  {isLoading ? '查询中...' : '暂无数据'}
                </TableCell>
              </TableRow>
            ) : (
                accounts.map((account) => (
                  <TableRow key={account.id} className="h-12">
                    <TableCell className="pl-6 py-2">
                      <Checkbox
                        checked={selectedIds.includes(account.id)}
                        onCheckedChange={(checked) => handleSelectOne(account.id, checked as boolean)}
                      />
                    </TableCell>
                    
                    {columns.filter(col => col.visible).map(column => (
                      <TableCell key={column.key} className="py-2">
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
                ))
              )}
            </TableBody>
          </Table>
        </div>

      {/* 分页器 */}
      <Pagination
        current={currentPage}
        total={total}
        pageSize={currentPageSize}
        onPageChange={handlePageChange}
        onPageSizeChange={handlePageSizeChange}
        selectedCount={selectedIds.length}
      />

      {/* 批量操作悬浮区域 - 仅在多选时显示 */}
      {selectedIds.length > 0 && (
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
          
          {/* 详情模式 - 只显示数据 */}
          {dialogMode === 'detail' && currentAccount && (
            <div className="grid gap-4 py-4">
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">登录名</Label>
                <div className="col-span-3">{currentAccount.loginName}</div>
              </div>
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">昵称</Label>
                <div className="col-span-3">{currentAccount.nickname || '-'}</div>
              </div>
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">真实姓名</Label>
                <div className="col-span-3">{currentAccount.realName || '-'}</div>
              </div>
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">邮箱</Label>
                <div className="col-span-3">{currentAccount.email || '-'}</div>
              </div>
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">手机号</Label>
                <div className="col-span-3">{currentAccount.mobile || '-'}</div>
              </div>
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">账户类型</Label>
                <div className="col-span-3">{currentAccount.accountType === 1 ? '管理员' : '普通用户'}</div>
              </div>
              <div className="grid grid-cols-4 items-center gap-4">
                <Label className="text-center font-medium">状态</Label>
                <div className="col-span-3">
                  <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
                    currentAccount.status === 1 
                      ? 'bg-green-100 text-green-800' 
                      : 'bg-red-100 text-red-800'
                  }`}>
                    {currentAccount.status === 1 ? '启用' : '禁用'}
                  </span>
                </div>
              </div>
              {currentAccount.remark && (
                <div className="grid grid-cols-4 items-center gap-4">
                  <Label className="text-center font-medium">备注</Label>
                  <div className="col-span-3">{currentAccount.remark}</div>
                </div>
              )}
            </div>
          )}

          {/* 创建模式 - 使用React Hook Form */}
          {dialogMode === 'create' && (
            <Form {...createForm}>
              <form onSubmit={createForm.handleSubmit(onCreateSubmit)} className="space-y-4 py-2">
                <FormField
                  control={createForm.control}
                  name="loginName"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        登录名
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入登录名" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="password"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        密码
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input type="password" placeholder="请输入密码" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="accountType"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        账户类型
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <Select onValueChange={(value) => field.onChange(parseInt(value))} value={field.value.toString()}>
                          <FormControl>
                            <SelectTrigger>
                              <SelectValue placeholder="请选择账户类型" />
                            </SelectTrigger>
                          </FormControl>
                          <SelectContent>
                            <SelectItem value="1">管理员</SelectItem>
                            <SelectItem value="2">普通用户</SelectItem>
                          </SelectContent>
                        </Select>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="nickname"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        昵称
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入昵称" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="realName"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        真实姓名
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入真实姓名" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="email"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        邮箱
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input type="email" placeholder="请输入邮箱" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="mobile"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        手机号
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入手机号" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="status"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        状态
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <Select onValueChange={(value) => field.onChange(parseInt(value))} value={field.value.toString()}>
                          <FormControl>
                            <SelectTrigger>
                              <SelectValue placeholder="请选择状态" />
                            </SelectTrigger>
                          </FormControl>
                          <SelectContent>
                            <SelectItem value="1">启用</SelectItem>
                            <SelectItem value="0">禁用</SelectItem>
                          </SelectContent>
                        </Select>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={createForm.control}
                  name="remark"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        备注
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入备注" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <DialogFooter>
                  <Button type="button" variant="outline" onClick={() => setDialogOpen(false)}>
                    取消
                  </Button>
                  <Button type="submit" disabled={loading}>
                    {loading ? '创建中...' : '创建'}
                  </Button>
                </DialogFooter>
              </form>
            </Form>
          )}

          {/* 编辑模式 - 使用React Hook Form */}
          {dialogMode === 'edit' && (
            <Form {...updateForm}>
              <form onSubmit={updateForm.handleSubmit(onUpdateSubmit)} className="space-y-4 py-2">
                <FormField
                  control={updateForm.control}
                  name="loginName"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        登录名
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入登录名" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="accountType"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        账户类型
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <Select onValueChange={(value) => field.onChange(parseInt(value))} value={field.value.toString()}>
                          <FormControl>
                            <SelectTrigger>
                              <SelectValue placeholder="请选择账户类型" />
                            </SelectTrigger>
                          </FormControl>
                          <SelectContent>
                            <SelectItem value="1">管理员</SelectItem>
                            <SelectItem value="2">普通用户</SelectItem>
                          </SelectContent>
                        </Select>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="nickname"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        昵称
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入昵称" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="realName"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        真实姓名
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入真实姓名" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="email"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        邮箱
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input type="email" placeholder="请输入邮箱" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="mobile"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        手机号
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入手机号" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="status"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                        状态
                        <span className="text-red-500 text-xs">●</span>
                      </FormLabel>
                      <div className="col-span-3">
                        <Select onValueChange={(value) => field.onChange(parseInt(value))} value={field.value.toString()}>
                          <FormControl>
                            <SelectTrigger>
                              <SelectValue placeholder="请选择状态" />
                            </SelectTrigger>
                          </FormControl>
                          <SelectContent>
                            <SelectItem value="1">启用</SelectItem>
                            <SelectItem value="0">禁用</SelectItem>
                          </SelectContent>
                        </Select>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <FormField
                  control={updateForm.control}
                  name="remark"
                  render={({ field }) => (
                    <FormItem className="grid grid-cols-4 items-center gap-4">
                      <FormLabel className="flex items-center justify-center text-sm font-medium">
                        备注
                      </FormLabel>
                      <div className="col-span-3">
                        <FormControl>
                          <Input placeholder="请输入备注" {...field} disabled={loading} />
                        </FormControl>
                        <FormMessage />
                      </div>
                    </FormItem>
                  )}
                />

                <DialogFooter>
                  <Button type="button" variant="outline" onClick={() => setDialogOpen(false)}>
                    取消
                  </Button>
                  <Button type="submit" disabled={loading}>
                    {loading ? '保存中...' : '保存'}
                  </Button>
                </DialogFooter>
              </form>
            </Form>
          )}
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
          
          <DialogFooter>
            <Button variant="outline" onClick={() => {
              setImportDialogOpen(false)
              setSelectedFile(null)
            }}>
              取消
            </Button>
            <Button onClick={handleImportConfirm} disabled={!selectedFile}>
              确认导入
            </Button>
          </DialogFooter>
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