'use client'

import React, { useState } from 'react'
import {Button} from '@/components/ui/button'
import {toast} from 'sonner'
import {useAccountTableData, useCreateAccount, useUpdateAccount, useDeleteAccount, useBatchDeleteAccounts} from './account.data'
import {SearchForm, type SearchField} from '@/components/SearchForm'
import {BatchActions} from '@/components/BatchActions'
import {useSelection} from '@/hooks/useSelection'
import {useTableActions} from '@/hooks/useTableActions'
import dynamic from 'next/dynamic'
import type {DataTable as DataTableComponent, TableColumn} from '@/components/DataTable'
import {ActionMenu} from '@/components/ActionMenu'
import {commonStatusOptions} from '@/components/StatusBadge'
import {DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ColumnControl} from '@/components/ColumnControl'
import {Pagination} from '@/components/Pagination'
import {useUrlSearchParams} from '@/hooks/useUrlSearchParams'
import {DictLabel} from '@/components/DictLabel'
import {formatDateTime} from '@/modules/commons/utils/date-utils'
import type {SysAccount, AccountCreateDto, AccountUpdateDto} from './account.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {Label} from '@/components/ui/label'
import {TextField, TextareaField, DictSelectField} from '@/components/form'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent










interface AccountListPanelProps {
  selectedAccountId?: string | null
  onEdit?: (account: SysAccount) => void
  onDelete?: (account: SysAccount) => void
  onAdd?: (parentId?: string) => void
  onClearSelection?: () => void
}

// 搜索字段配置 - 按重要性排序，前4个为常用字段，统一宽度
const searchFields: SearchField[] = [
  {
    key: 'loginName',
    label: '登录账号',
    type: 'text',
    placeholder: '请输入登录账号',
    width: '160px'
  },
  {
    key: 'nickname',
    label: '昵称',
    type: 'text',
    placeholder: '请输入昵称',
    width: '160px'
  },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    options: commonStatusOptions.enableDisable,
    placeholder: '请选择状态',
    width: '160px'
  },
  {
    key: 'realName',
    label: '真实姓名',
    type: 'text',
    placeholder: '请输入真实姓名',
    width: '160px'
  },
  // 以下为展开后显示的字段
  {
    key: 'email',
    label: '邮箱',
    type: 'text',
    placeholder: '请输入邮箱',
    width: '200px'
  },
  {
    key: 'mobile',
    label: '手机号',
    type: 'text',
    placeholder: '请输入手机号',
    width: '160px'
  },
  {
    key: 'accountType',
    label: '账户类型',
    type: 'text',
    placeholder: '请输入账户类型',
    width: '160px'
  },
  {
    key: 'dataScope',
    label: '数据权限',
    type: 'text',
    placeholder: '请输入数据权限类型',
    width: '160px'
  },
  {
    key: 'deptId',
    label: '部门ID',
    type: 'number',
    placeholder: '请输入部门ID',
    width: '160px'
  },
  {
    key: 'positionId',
    label: '职位ID',
    type: 'number',
    placeholder: '请输入职位ID',
    width: '160px'
  },
  {
    key: 'isDeptLeader',
    label: '部门主管',
    type: 'select',
    options: [
      { label: '是', value: 1 },
      { label: '否', value: 0 }
    ],
    placeholder: '请选择',
    width: '160px'
  },
  {
    key: 'remark',
    label: '备注',
    type: 'text',
    placeholder: '请输入备注',
    width: '160px'
  },
]

// 表格列配置 - 优化默认显示列，避免表格过宽
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'loginName', label: '登录账号', visible: true, width: '120px'},
  { key: 'password', label: '密码', visible: false, width: '100px'},
  { key: 'accountType', label: '账户类型', visible: false, width: '100px'},
  { key: 'nickname', label: '昵称', visible: true, width: '100px'},
  { key: 'mobile', label: '手机电话', visible: true, width: '120px'},
  { key: 'email', label: '邮件', visible: true, width: '150px'},
  { key: 'avatar', label: '账户头像', visible: false, width: '100px'},
  { key: 'dataScope', label: '数据权限类型', visible: false, width: '120px'},
  { key: 'status', label: '数据状态', visible: true, width: '80px'},
  { key: 'remark', label: '备注', visible: false, width: '120px'},
  { key: 'activationToken', label: '激活链接', visible: false, width: '120px'},
  { key: 'activationExpired', label: '过期时间', visible: false, width: '140px'},
  { key: 'activationDate', label: '激活时间', visible: false, width: '140px'},
  { key: 'deptId', label: '所属部门ID', visible: false, width: '100px'},
  { key: 'positionId', label: '职位ID', visible: false, width: '100px'},
  { key: 'realName', label: '真实姓名', visible: false, width: '100px'},
  { key: 'isDeptLeader', label: '是否部门主管', visible: false, width: '120px'},
]

export function AccountListPanel({ 
  selectedAccountId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: AccountListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 同步URL参数
  const handleParamsUpdate = React.useCallback((newParams: Record<string, unknown>) => {
    ;updateParams(newParams)
  }, [updateParams])

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedAccountId !== undefined) {
      // 使用 setTimeout 来避免在渲染过程中调用 setState
      const timeoutId = setTimeout(() => {
        handleParamsUpdate({
          pageNum: 1, // 重置到第一页
          parentId: selectedAccountId || undefined,
        })
      }, 0)
      
      return () => clearTimeout(timeoutId)
    }
  }, [selectedAccountId, handleParamsUpdate])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useAccountTableData(queryParams)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    selectedCount,
  } = useSelection(data)

  // CRUD 操作
  const createMutation = useCreateAccount()
  const updateMutation = useUpdateAccount()
  const deleteMutation = useDeleteAccount()
  const batchDeleteMutation = useBatchDeleteAccounts()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysAccount | null>(null)

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysAccount>()

  // 批量删除操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysAccount | null>(null)

  // CRUD 操作处理
  const openEditDialog = (record: SysAccount) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: SysAccount) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const handleFormSubmit = async (data: AccountCreateDto | AccountUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as AccountUpdateDto)
      } else {
        await createMutation.mutateAsync(data as AccountCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      // React Query 会自动刷新数据
    } catch (error) {
      console.error('创建/更新账户失败:', error)
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: SysAccount) => {
    if (onDelete) {
      onDelete(record)
    } else {
      // 打开删除确认对话框
      deleteDialog.openDialog(record)
    }
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
        // React Query 会自动刷新数据
      } catch (error) {
        console.error('删除账户失败:', error)
      }
    }
  }

  const handleBatchDelete = () => {
    handleBatchDeleteCheck(selectedIds)
  }

  const confirmBatchDelete = async () => {
    await confirmBatchDeleteAction(selectedIds, batchDeleteMutation.mutateAsync, clearSelection)
  }

  // 渲染单元格内容
  const renderCell = (record: SysAccount, columnKey: string) => {
    switch (columnKey) {
      case 'accountType':
        return (
          <DictLabel 
            dictCode="sys_account_account_type" 
            value={record.accountType}
            mode="badge"
            useTagColor={true}
          />
        )
      case 'dataScope':
        return (
          <DictLabel 
            dictCode="sys_account_data_scope" 
            value={record.dataScope}
            mode="text"
          />
        )
      case 'status':
        return (
          <DictLabel 
            dictCode="sys_account_status" 
            value={record.status}
            mode="badge"
            useTagColor={true}
          />
        )
      case 'isDeptLeader':
        return (
          <DictLabel 
            dictCode="YES_NO" 
            value={record.isDeptLeader}
            mode="text"
          />
        )
      case 'password':
        // 密码字段不显示明文，只显示占位符
        return '●●●●●●'
      case 'created':
        return record.created ? formatDateTime(record.created) : '-'
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      case 'activationExpired':
      case 'activationDate':
        // 日期时间字段格式化
        const dateValue = (record as unknown as Record<string, unknown>)[columnKey] as string | number | Date | null | undefined
        return dateValue ? formatDateTime(dateValue) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 渲染操作菜单
  const renderActions = (record: SysAccount) => (
    <ActionMenu
      record={record}
      onView={() => openDetailDialog(record)}
      onEdit={() => {
        if (onEdit) {
          onEdit(record)
        } else {
          openEditDialog(record)
        }
      }}
      onDelete={() => {
        if (onDelete) {
          onDelete(record)
        } else {
          handleDelete(record)
        }
      }}
      viewPermission="system:account:view"
      editPermission="system:account:update"
      deletePermission="system:account:delete"
    />
  )

  // 获取当前选中账户的名称（用于显示过滤状态）
  const getSelectedAccountName = () => {
    if (!selectedAccountId || !data) return null
    
    const selectedAccount = data.find((item: SysAccount) => item.id === selectedAccountId)
    return selectedAccount ? (selectedAccount.nickname || selectedAccount.realName || selectedAccount.loginName) : `账户ID: ${selectedAccountId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedAccountId && (
        <div className="bg-primary/5 border border-primary/20 p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-primary">
                当前查看：{getSelectedAccountName()} 下的子账户
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有账户
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-primary hover:text-primary/80"
            >
              显示所有账户
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单 - 包含所有按钮 */}
      <div className="mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的账户）
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
              ...(selectedAccountId && { parentId: selectedAccountId })
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
          defaultVisibleCount={4}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map(col => ({
                key: col.key,
                label: col.label,
                visible: col.visible
              }))}
              onColumnChange={(updatedColumns) => {
                const newVisibleColumns = visibleColumns.map(col => {
                  const updated = updatedColumns.find(c => c.key === col.key)
                  return updated ? { ...col, visible: updated.visible } : col
                })
                setVisibleColumns(newVisibleColumns)
              }}
            />
          }
        />
      </div>

      {/* 数据表格 */}
      <div className="flex-1">
        <DataTable
          data={data || []}
          columns={visibleColumns}
          loading={loading}
          error={error}
          selectedIds={selectedIds}
          onSelectAll={selectAll}
          onSelectOne={selectOne}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
        />
      </div>

      {/* 分页 */}
      <div className="mt-4 flex-shrink-0">
        <Pagination
          current={Number((queryParams).pageNum) || 1}
          pageSize={Number((queryParams).pageSize) || 10}
          total={total}
          onPageChange={(pageNum: number) => 
            handleParamsUpdate({ pageNum })
          }
          onPageSizeChange={(pageSize: number) => 
            handleParamsUpdate({ pageNum: 1, pageSize })
          }
        />
      </div>

      {/* 批量操作 */}
      <BatchActions
        selectedCount={selectedCount}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
        deletePermission="system:account:delete"
      />

      {/* 表单对话框 - 仅在没有外部处理时显示 */}
      {!onEdit && !onAdd && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent className="max-w-2xl">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑账户' : '新增账户'}
              </DialogTitle>
            </DialogHeader>
            
            <AccountForm
              mode={editingItem ? 'edit' : 'create'}
              initialData={editingItem || undefined}
              onSubmit={handleFormSubmit}
              onCancel={handleFormCancel}
              loading={createMutation.isPending || updateMutation.isPending}
            />
          </DialogContent>
        </Dialog>
      )}

      {/* 详情查看对话框 */}
      <Dialog open={isDetailOpen} onOpenChange={setIsDetailOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>账户详情</DialogTitle>
          </DialogHeader>
          
          {detailItem && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="text-sm font-medium text-muted-foreground">主键</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">登录账号</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.loginName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">密码</label>
                  <p className="mt-1 text-sm text-foreground">
                    ●●●●●●
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">账户类型</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.accountType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">昵称</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.nickname || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">手机电话</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.mobile || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">邮件</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.email || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">账户头像</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.avatar || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">数据权限类型</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.dataScope || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">数据状态</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.status === 1 ? '正常' : '停用'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">备注</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.remark || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">激活链接</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.activationToken || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">过期时间</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.activationExpired || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">激活时间</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.activationDate || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">所属部门ID</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.deptId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">职位ID</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.positionId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">真实姓名</label>
                  <p className="mt-1 text-sm text-foreground">
                    {detailItem.realName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-muted-foreground">是否部门主管</label>
                  <div className="mt-1">
                    <DictLabel 
                      dictCode="YES_NO" 
                      value={detailItem.isDeptLeader}
                      mode="text"
                    />
                  </div>
                </div>
              </div>
              
              <div className="flex justify-end pt-4">
                <Button variant="outline" onClick={() => setIsDetailOpen(false)}>
                  关闭
                </Button>
              </div>
            </div>
          )}
        </DialogContent>
      </Dialog>

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysAccount) => {
          return item?.loginName || `ID: ${item?.id}`
        }}
      />

      {/* 批量删除确认对话框 */}
      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedCount}
        onConfirm={confirmBatchDelete}
        loading={batchDeleteMutation.isPending}
      />
    </div>
  )
}

// 表单验证Schema
const accountSchema = z.object({
  loginName: z.string().max(64, '登录账号长度不能超过64个字符').min(1, '登录账号不能为空'),
  password: z.string().max(128, '密码长度不能超过128个字符').optional(),
  accountType: z.number().min(1, '账户类型不能为空'),
  nickname: z.string().max(128, '昵称长度不能超过128个字符').optional(),
  mobile: z.string().max(32, '手机电话长度不能超过32个字符').optional(),
  email: z.string().max(64, '邮件长度不能超过64个字符').optional(),
  avatar: z.string().max(256, '账户头像长度不能超过256个字符').optional(),
  dataScope: z.number().optional(),
  status: z.number().min(1, '数据状态不能为空'),
  remark: z.string().max(255, '备注长度不能超过255个字符').optional(),
  activationToken: z.string().max(64, '激活链接长度不能超过64个字符').optional(),
  activationExpired: z.string().optional(),
  activationDate: z.string().optional(),
  deptId: z.string().nullable().optional(),
  positionId: z.string().nullable().optional(),
  realName: z.string().max(50, '真实姓名长度不能超过50个字符').optional(),
  isDeptLeader: z.number().optional(),
})

type AccountFormData = z.infer<typeof accountSchema>

interface AccountFormProps {
  initialData?: SysAccount
  defaultParentId?: string
  onSubmit: (data: AccountCreateDto | AccountUpdateDto) => void
  onCancel: () => void
  loading?: boolean
  mode?: 'create' | 'edit' | 'detail'
}

export function AccountForm({ 
  initialData,
  onSubmit, 
  onCancel, 
  loading = false,
  mode = 'create'
}: AccountFormProps) {
  const form = useForm<AccountFormData>({
    resolver: zodResolver(accountSchema),
    defaultValues: {
      loginName: initialData?.loginName || '',
      password: '',
      accountType: initialData?.accountType || 1,
      nickname: initialData?.nickname || '',
      mobile: initialData?.mobile || '',
      email: initialData?.email || '',
      avatar: initialData?.avatar || '',
      dataScope: initialData?.dataScope || 1,
      status: initialData?.status || 1,
      remark: initialData?.remark || '',
      activationToken: initialData?.activationToken || '',
      activationExpired: initialData?.activationExpired || '',
      activationDate: initialData?.activationDate || '',
      deptId: initialData?.deptId,
      positionId: initialData?.positionId,
      realName: initialData?.realName || '',
      isDeptLeader: initialData?.isDeptLeader,
    },
  })

  // 计算模式
  const isCreate = mode === 'create'
  const isEdit = mode === 'edit'
  const isDetail = mode === 'detail'

  const handleSubmit = (data: AccountFormData) => {
    if (!onSubmit) return

    // 创建时密码必填验证
    if (isCreate && (!data.password || data.password.trim() === '')) {
      form.setError('password', { message: '密码不能为空' })
      return
    }

    // 创建时密码长度验证
    if (isCreate && data.password && data.password.trim().length < 6) {
      form.setError('password', { message: '密码至少6个字符' })
      return
    }

    if (isCreate) {
      const createData: AccountCreateDto = {
        loginName: data.loginName.trim(),
        password: data.password?.trim(),
        accountType: data.accountType,
        nickname: data.nickname?.trim() || undefined,
        mobile: data.mobile?.trim() || undefined,
        email: data.email?.trim() || undefined,
        realName: data.realName?.trim() || undefined,
        status: data.status,
        remark: data.remark?.trim() || undefined,
        // 默认值
        avatar: undefined,
        dataScope: 1, // 默认全部数据权限
        activationToken: undefined,
        activationExpired: undefined,
        activationDate: undefined,
        deptId: undefined,
        positionId: undefined,
        isDeptLeader: 0,
      }
      onSubmit(createData)
    } else if (isEdit && initialData) {
      const updateData: AccountUpdateDto = {
        id: initialData.id,
        loginName: data.loginName.trim(),
        password: data.password?.trim() || undefined,
        accountType: data.accountType,
        nickname: data.nickname?.trim() || undefined,
        mobile: data.mobile?.trim() || undefined,
        email: data.email?.trim() || undefined,
        realName: data.realName?.trim() || undefined,
        status: data.status,
        remark: data.remark?.trim() || undefined,
        // 保持原有值
        avatar: initialData.avatar,
        dataScope: initialData.dataScope || 1,
        activationToken: initialData.activationToken,
        activationExpired: initialData.activationExpired,
        activationDate: initialData.activationDate,
        deptId: initialData.deptId,
        positionId: initialData.positionId,
        isDeptLeader: initialData.isDeptLeader,
        version: initialData.version,
      }
      onSubmit(updateData)
    }
  }

  // 详情模式 - 只显示数据
  if (isDetail && initialData) {
    return (
      <div className="grid gap-4 py-4">
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">登录名</Label>
          <div className="col-span-3">{initialData.loginName}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">昵称</Label>
          <div className="col-span-3">{initialData.nickname || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">真实姓名</Label>
          <div className="col-span-3">{initialData.realName || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">邮箱</Label>
          <div className="col-span-3">{initialData.email || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">手机号</Label>
          <div className="col-span-3">{initialData.mobile || '-'}</div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">账户类型</Label>
          <div className="col-span-3">
            <DictLabel 
              dictCode="sys_account_account_type" 
              value={initialData.accountType}
              mode="badge"
              useTagColor={true}
            />
          </div>
        </div>
        <div className="grid grid-cols-4 items-center gap-4">
          <Label className="text-center font-medium">状态</Label>
          <div className="col-span-3">
            <DictLabel 
              dictCode="sys_account_status" 
              value={initialData.status}
              mode="badge"
              useTagColor={true}
            />
          </div>
        </div>
        {initialData.remark && (
          <div className="grid grid-cols-4 items-center gap-4">
            <Label className="text-center font-medium">备注</Label>
            <div className="col-span-3">{initialData.remark}</div>
          </div>
        )}
        <div className="flex justify-end gap-2 pt-4">
          <Button variant="outline" onClick={onCancel}>
            关闭
          </Button>
        </div>
      </div>
    )
  }

  // 表单模式
  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <TextField
          control={form.control}
          name="loginName"
          label="登录账号"
          required
          placeholder="请输入登录账号"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="password"
          label="密码"
          type="password"
          placeholder="请输入密码"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="accountType"
          label="账户类型"
          required
          dictCode="sys_account_account_type"
          valueType="number"
          placeholder="请选择账户类型"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="nickname"
          label="昵称"
          placeholder="请输入昵称"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="mobile"
          label="手机电话"
          placeholder="请输入手机电话"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="email"
          label="邮件"
          type="email"
          placeholder="请输入邮件"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="avatar"
          label="账户头像"
          placeholder="请输入账户头像"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="dataScope"
          label="数据权限范围"
          dictCode="sys_account_data_scope"
          valueType="number"
          placeholder="请选择数据权限范围"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="status"
          label="状态"
          required
          dictCode="sys_account_status"
          valueType="number"
          placeholder="请选择状态"
          disabled={loading}
        />
        
        <TextareaField
          control={form.control}
          name="remark"
          label="备注"
          placeholder="请输入备注"
          rows={3}
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="activationToken"
          label="激活链接"
          placeholder="请输入激活链接"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="activationExpired"
          label="过期时间"
          type="datetime-local"
          placeholder="请选择过期时间"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="activationDate"
          label="激活时间"
          type="datetime-local"
          placeholder="请选择激活时间"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="deptId"
          label="所属部门ID"
          placeholder="请输入所属部门UUID"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="positionId"
          label="职位ID"
          placeholder="请输入职位UUID"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="realName"
          label="真实姓名"
          placeholder="请输入真实姓名"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="isDeptLeader"
          label="是否部门主管"
          dictCode="YES_NO"
          valueType="number"
          placeholder="请选择是否部门主管"
          disabled={loading}
        />

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}
