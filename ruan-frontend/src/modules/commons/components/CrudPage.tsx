'use client'

import { useState, useRef, ReactNode } from 'react'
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

import { ColumnControl, type ColumnConfig } from './ColumnControl'
import { Pagination } from './Pagination'
import { TableDataState } from './DataState'
import { useUrlSearchParams } from '../hooks/useUrlSearchParams'
import type { BaseQuery } from '../types/api'

/**
 * 通用 CRUD 页面配置接口
 */
export interface CrudPageConfig<T, TQuery extends BaseQuery, TCreate, TUpdate> {
  // 页面基本信息
  title: string
  
  // 列配置
  columns: ColumnConfig[]
  
  // 搜索表单配置
  searchFields: SearchFieldConfig[]
  
  // 数据操作
  useData: (params: TQuery) => {
    data: { data: { records: T[], totalRow: number } } | null
    isLoading: boolean
    error: Error | null
    refetch: () => void
  }
  
  useCreate: () => {
    mutateAsync: (data: TCreate) => Promise<any>
  }
  
  useUpdate: () => {
    mutateAsync: (data: TUpdate) => Promise<any>
  }
  
  useDelete: () => {
    mutateAsync: (id: number) => Promise<any>
  }
  
  useBatchDelete: () => {
    mutateAsync: (ids: number[]) => Promise<any>
  }
  
  // 渲染函数
  renderCell: (item: T, columnKey: string) => ReactNode
  renderForm: (props: FormRenderProps<T, TCreate, TUpdate>) => ReactNode
  
  // 可选配置
  enableBatchDelete?: boolean
  enableImport?: boolean
  enableExport?: boolean
  defaultQuery?: Partial<TQuery>
  
  // 事件处理
  onImport?: (file: File) => void
  onExport?: () => void
  
  // 获取记录ID的函数
  getRecordId: (item: T) => number
  
  // 获取记录显示名称的函数（用于删除确认）
  getRecordName: (item: T) => string
}

/**
 * 搜索字段配置
 */
export interface SearchFieldConfig {
  key: string
  label: string
  type: 'text' | 'select' | 'number' | 'date'
  placeholder?: string
  options?: { label: string; value: any }[]
  width?: string
}

/**
 * 表单渲染属性
 */
export interface FormRenderProps<T, TCreate, TUpdate> {
  mode: 'create' | 'edit' | 'detail'
  initialData?: T
  loading?: boolean
  onSubmit?: (data: TCreate | TUpdate) => void
  onCancel?: () => void
}

/**
 * 通用 CRUD 页面组件
 * 
 * 这个组件封装了所有常见的 CRUD 操作逻辑：
 * - 列表查询和分页
 * - 搜索和筛选
 * - 新增、编辑、删除
 * - 批量操作
 * - 导入导出
 * - 列显示控制
 * 
 * 使用方式：
 * ```tsx
 * <CrudPage config={accountCrudConfig} />
 * ```
 */
export function CrudPage<T, TQuery extends BaseQuery, TCreate, TUpdate>({
  config
}: {
  config: CrudPageConfig<T, TQuery, TCreate, TUpdate>
}) {
  const {
    title,
    columns: defaultColumns,
    searchFields,
    useData,
    useCreate,
    useUpdate,
    useDelete,
    useBatchDelete,
    renderCell,
    renderForm,
    enableBatchDelete = true,
    enableImport = false,
    enableExport = false,
    defaultQuery = {},
    onImport,
    onExport,
    getRecordId,
    getRecordName
  } = config

  // URL 查询参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams<TQuery>({
    pageNum: 1,
    pageSize: 10,
    ...defaultQuery
  } as TQuery)

  // 数据查询
  const { data, isLoading, error, refetch } = useData(queryParams)
  
  // 数据操作 Hooks
  const createMutation = useCreate()
  const updateMutation = useUpdate()
  const deleteMutation = useDelete()
  const batchDeleteMutation = useBatchDelete()

  // 组件状态
  const [columns, setColumns] = useState<ColumnConfig[]>(defaultColumns)
  const [selectedIds, setSelectedIds] = useState<number[]>([])
  const [searchForm, setSearchForm] = useState<Record<string, any>>({})
  
  // 弹窗状态
  const [dialogOpen, setDialogOpen] = useState(false)
  const [dialogMode, setDialogMode] = useState<'create' | 'edit' | 'detail'>('create')
  const [currentRecord, setCurrentRecord] = useState<T | null>(null)
  const [loading, setLoading] = useState(false)
  
  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{
    type: 'single' | 'batch'
    record?: T
    ids?: number[]
  } | null>(null)
  
  // 导入相关状态
  const [importDialogOpen, setImportDialogOpen] = useState(false)
  const [selectedFile, setSelectedFile] = useState<File | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  // 数据处理
  const records: T[] = data?.data?.records || []
  const total = data?.data?.totalRow || 0
  const currentPage = queryParams.pageNum || 1
  const currentPageSize = queryParams.pageSize || 10

  // 搜索处理
  const handleSearch = () => {
    const searchParams: any = { pageNum: 1 }
    
    searchFields.forEach(field => {
      const value = searchForm[field.key]
      if (value !== undefined && value !== null && value !== '') {
        searchParams[field.key] = value
      }
    })
    
    updateParams(searchParams)
  }

  const handleReset = () => {
    const resetForm: Record<string, any> = {}
    searchFields.forEach(field => {
      resetForm[field.key] = ''
    })
    setSearchForm(resetForm)
    
    updateParams({ pageNum: 1, pageSize: currentPageSize } as Partial<TQuery>)
  }

  // 分页处理
  const handlePageChange = (page: number) => {
    updateParams({ pageNum: page } as Partial<TQuery>)
  }

  const handlePageSizeChange = (pageSize: number) => {
    updateParams({ pageSize, pageNum: 1 } as Partial<TQuery>)
  }

  // 选择处理
  const handleSelectAll = (checked: boolean) => {
    if (checked) {
      setSelectedIds(records.map(record => getRecordId(record)))
    } else {
      setSelectedIds([])
    }
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    if (checked) {
      setSelectedIds(prev => [...prev, id])
    } else {
      setSelectedIds(prev => prev.filter(selectedId => selectedId !== id))
    }
  }

  // CRUD 操作处理
  const handleCreate = () => {
    setDialogMode('create')
    setCurrentRecord(null)
    setDialogOpen(true)
  }

  const handleDetail = (record: T) => {
    setDialogMode('detail')
    setCurrentRecord(record)
    setDialogOpen(true)
  }

  const handleEdit = (record: T) => {
    setDialogMode('edit')
    setCurrentRecord(record)
    setDialogOpen(true)
  }

  const handleDelete = (record: T) => {
    setDeleteTarget({
      type: 'single',
      record: record
    })
    setDeleteDialogOpen(true)
  }

  const handleBatchDelete = () => {
    if (selectedIds.length === 0) return
    
    setDeleteTarget({
      type: 'batch',
      ids: selectedIds
    })
    setDeleteDialogOpen(true)
  }

  // 表单提交处理
  const handleFormSubmit = async (data: TCreate | TUpdate) => {
    setLoading(true)
    try {
      if (dialogMode === 'create') {
        await createMutation.mutateAsync(data as TCreate)
      } else if (dialogMode === 'edit') {
        await updateMutation.mutateAsync(data as TUpdate)
      }
      setDialogOpen(false)
      refetch()
    } catch (error) {
      console.error('操作失败:', error)
    } finally {
      setLoading(false)
    }
  }

  // 删除确认处理
  const confirmDelete = async () => {
    if (!deleteTarget) return

    try {
      if (deleteTarget.type === 'single' && deleteTarget.record) {
        await deleteMutation.mutateAsync(getRecordId(deleteTarget.record))
      } else if (deleteTarget.type === 'batch' && deleteTarget.ids) {
        await batchDeleteMutation.mutateAsync(deleteTarget.ids)
        setSelectedIds([])
      }
      refetch()
    } finally {
      setDeleteDialogOpen(false)
      setDeleteTarget(null)
    }
  }

  // 导入导出处理
  const handleImport = () => {
    setImportDialogOpen(true)
  }

  const handleFileSelect = () => {
    fileInputRef.current?.click()
  }

  const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (file) {
      setSelectedFile(file)
    }
  }

  const handleImportConfirm = () => {
    if (!selectedFile || !onImport) return
    
    onImport(selectedFile)
    setImportDialogOpen(false)
    setSelectedFile(null)
  }

  const handleExport = () => {
    if (onExport) {
      onExport()
    }
  }

  // 渲染搜索字段
  const renderSearchField = (field: SearchFieldConfig) => {
    const value = searchForm[field.key] || ''
    
    switch (field.type) {
      case 'select':
        return (
          <select
            key={field.key}
            value={value}
            onChange={(e) => setSearchForm(prev => ({ ...prev, [field.key]: e.target.value }))}
            className="px-3 py-2 border border-gray-300 rounded-md bg-white"
            style={{ width: field.width || '120px' }}
          >
            <option value="">{field.placeholder || `全部${field.label}`}</option>
            {field.options?.map(option => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        )
      
      case 'number':
        return (
          <Input
            key={field.key}
            type="number"
            placeholder={field.placeholder || field.label}
            value={value}
            onChange={(e) => setSearchForm(prev => ({ ...prev, [field.key]: e.target.value }))}
            className="bg-white"
            style={{ width: field.width || '120px' }}
          />
        )
      
      default:
        return (
          <Input
            key={field.key}
            placeholder={field.placeholder || field.label}
            value={value}
            onChange={(e) => setSearchForm(prev => ({ ...prev, [field.key]: e.target.value }))}
            className="bg-white"
            style={{ width: field.width || '160px' }}
          />
        )
    }
  }

  const shouldSelectAll = records.length > 0 && selectedIds.length === records.length
  const hasSearchValues = Object.values(searchForm).some(value => value !== '' && value !== undefined && value !== null)

  return (
    <div className="space-y-4 relative">
      {/* 标题和操作按钮 */}
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">{title}</h1>
        <div className="flex items-center gap-2">
          <Button onClick={handleCreate}>
            <Plus className="mr-2 h-4 w-4" />
            新增
          </Button>
          <Button variant="outline" onClick={() => refetch()} disabled={isLoading}>
            <RefreshCw className={`mr-2 h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
            刷新
          </Button>
          {enableImport && (
            <Button variant="outline" onClick={handleImport}>
              <Upload className="mr-2 h-4 w-4" />
              导入
            </Button>
          )}
          {enableExport && (
            <Button variant="outline" onClick={handleExport}>
              <Download className="mr-2 h-4 w-4" />
              导出
            </Button>
          )}
        </div>
      </div>

      {/* 搜索区域 */}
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
          {searchFields.map(renderSearchField)}
          
          <Button type="submit" disabled={isLoading}>
            <Search className={`mr-2 h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
            {isLoading ? '查询中...' : '搜索'}
          </Button>
          
          {hasSearchValues && (
            <Button type="reset" variant="outline" disabled={isLoading}>
              <RotateCcw className="mr-2 h-4 w-4" />
              重置
            </Button>
          )}
        </form>
        
        <ColumnControl columns={columns} onColumnChange={setColumns} />
      </div>

      {/* 数据表格 */}
      <div className="border rounded-lg bg-white overflow-hidden relative">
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
              empty={!data || records.length === 0}
              onRetry={() => refetch()}
            >
              {records.map((record) => (
                <TableRow key={getRecordId(record)} className="h-12">
                  <TableCell className="pl-6 py-2">
                    <Checkbox
                      checked={selectedIds.includes(getRecordId(record))}
                      onCheckedChange={(checked) => handleSelectOne(getRecordId(record), checked as boolean)}
                    />
                  </TableCell>
                  
                  {columns.filter(col => col.visible).map(column => (
                    <TableCell key={column.key}>
                      {renderCell(record, column.key)}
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
                        <DropdownMenuItem onClick={() => handleDetail(record)}>
                          <Eye className="mr-2 h-4 w-4" />
                          查看详情
                        </DropdownMenuItem>
                        <DropdownMenuItem onClick={() => handleEdit(record)}>
                          <Edit className="mr-2 h-4 w-4" />
                          编辑
                        </DropdownMenuItem>
                        <DropdownMenuItem 
                          className="text-red-600"
                          onClick={() => handleDelete(record)}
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

      {/* 分页器 */}
      {!error && (
        <Pagination
          current={currentPage}
          total={total}
          pageSize={currentPageSize}
          onPageChange={handlePageChange}
          onPageSizeChange={handlePageSizeChange}
        />
      )}

      {/* 批量操作悬浮区域 */}
      {enableBatchDelete && selectedIds.length > 0 && !error && (
        <div className="fixed bottom-6 left-1/2 transform -translate-x-1/2 z-50">
          <div className="bg-white border border-gray-200 rounded-lg shadow-lg px-6 py-3 flex items-center gap-4">
            <span className="text-sm text-gray-600">
              已选择 {selectedIds.length} 项
            </span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" onClick={handleBatchDelete}>
                <Trash2 className="mr-2 h-4 w-4" />
                批量删除
              </Button>
              <Button variant="outline" size="sm" onClick={() => setSelectedIds([])}>
                取消选择
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 隐藏的文件输入 */}
      {enableImport && (
        <input
          type="file"
          ref={fileInputRef}
          onChange={handleFileChange}
          accept=".xlsx,.xls,.csv"
          style={{ display: 'none' }}
        />
      )}

      {/* 表单弹窗 */}
      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="sm:max-w-[500px] max-h-[85vh] overflow-y-auto mx-4 sm:mx-0">
          <DialogHeader>
            <DialogTitle>
              {dialogMode === 'create' && `新增${title.replace('管理', '')}`}
              {dialogMode === 'edit' && `编辑${title.replace('管理', '')}`}
              {dialogMode === 'detail' && `${title.replace('管理', '')}详情`}
            </DialogTitle>
          </DialogHeader>
          
          {renderForm({
            mode: dialogMode,
            initialData: currentRecord || undefined,
            loading,
            onSubmit: handleFormSubmit,
            onCancel: () => setDialogOpen(false)
          })}
        </DialogContent>
      </Dialog>

      {/* 导入弹框 */}
      {enableImport && (
        <Dialog open={importDialogOpen} onOpenChange={setImportDialogOpen}>
          <DialogContent className="sm:max-w-[425px] mx-4 sm:mx-0">
            <DialogHeader>
              <DialogTitle>导入{title.replace('管理', '')}</DialogTitle>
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
                      <div className="text-sm text-gray-600">点击选择文件</div>
                      <Button variant="outline" onClick={handleFileSelect}>
                        选择文件
                      </Button>
                    </div>
                  )}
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
      )}

      {/* 删除确认对话框 */}
      <AlertDialog open={deleteDialogOpen} onOpenChange={setDeleteDialogOpen}>
        <AlertDialogContent className="mx-4 sm:mx-0">
          <AlertDialogHeader>
            <AlertDialogTitle>确认删除</AlertDialogTitle>
            <AlertDialogDescription>
              {deleteTarget?.type === 'single' && deleteTarget.record && (
                `确定要删除${title.replace('管理', '')} "${getRecordName(deleteTarget.record)}" 吗？此操作不可撤销。`
              )}
              {deleteTarget?.type === 'batch' && deleteTarget.ids && (
                `确定要删除选中的 ${deleteTarget.ids.length} 个${title.replace('管理', '')}吗？此操作不可撤销。`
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
              onClick={confirmDelete}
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