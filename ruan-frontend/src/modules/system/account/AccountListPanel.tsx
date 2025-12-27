'use client'

import React, { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { toast } from 'sonner'

import { useAccountTableData, useCreateAccount, useUpdateAccount, useDeleteAccount, useBatchDeleteAccounts } from './account.hooks'
import { SearchForm, type SearchField } from '@/modules/commons/components/SearchForm'
import { BatchActions } from '@/modules/commons/components/BatchActions'
import { DataTable, type TableColumn } from '@/modules/commons/components/DataTable'
import { ActionMenu } from '@/modules/commons/components/ActionMenu'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import { createDeleteDialog } from '@/modules/commons/components/DeleteConfirmDialog'
import { ColumnControl } from '@/modules/commons/components/ColumnControl'
import { Pagination } from '@/modules/commons/components/Pagination'
import { useUrlSearchParams } from '@/modules/commons/hooks/useUrlSearchParams'
import { DictLabel } from '@/modules/commons/components/DictLabel'
import { ACCOUNT_DICT_CODES, COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'

import { AccountForm } from './AccountForm'
import type { SysAccount, AccountQueryDto, AccountCreateDto, AccountUpdateDto } from './account.types'

interface AccountListPanelProps {
  selectedAccountId?: number | null
  onEdit?: (account: SysAccount) => void
  onDelete?: (account: SysAccount) => void
  onAdd?: (parentId?: number) => void
  onClearSelection?: () => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'loginName',
    label: '登录账号',
    type: 'text',
    placeholder: '请输入登录账号',
  },
  {
    key: 'password',
    label: '密码',
    type: 'text',
    placeholder: '请输入密码',
  },
  {
    key: 'accountType',
    label: '账户类型',
    type: 'text',
    placeholder: '请输入账户类型',
  },
  {
    key: 'nickname',
    label: '昵称',
    type: 'text',
    placeholder: '请输入昵称',
  },
  {
    key: 'mobile',
    label: '手机电话',
    type: 'text',
    placeholder: '请输入手机电话',
  },
  {
    key: 'email',
    label: '邮件',
    type: 'text',
    placeholder: '请输入邮件',
  },
  {
    key: 'avatar',
    label: '账户头像',
    type: 'text',
    placeholder: '请输入账户头像',
  },
  {
    key: 'dataScope',
    label: '数据权限类型',
    type: 'text',
    placeholder: '请输入数据权限类型',
  },
  {
    key: 'status',
    label: '数据状态',
    type: 'select',
    options: commonStatusOptions.enableDisable,
    placeholder: '请输入数据状态',
  },
  {
    key: 'remark',
    label: '备注',
    type: 'text',
    placeholder: '请输入备注',
  },
  {
    key: 'activationToken',
    label: '激活链接',
    type: 'text',
    placeholder: '请输入激活链接',
  },
  {
    key: 'activationExpired',
    label: '过期时间',
    type: 'text',
    placeholder: '请输入过期时间',
  },
  {
    key: 'activationDate',
    label: '激活时间',
    type: 'text',
    placeholder: '请输入激活时间',
  },
  {
    key: 'deptId',
    label: '所属部门ID',
    type: 'text',
    placeholder: '请输入所属部门ID',
  },
  {
    key: 'positionId',
    label: '职位ID',
    type: 'text',
    placeholder: '请输入职位ID',
  },
  {
    key: 'realName',
    label: '真实姓名',
    type: 'text',
    placeholder: '请输入真实姓名',
  },
  {
    key: 'isDeptLeader',
    label: '是否部门主管',
    type: 'text',
    placeholder: '请输入是否部门主管',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: true, width: '80px'},
  { key: 'loginName', label: '登录账号', visible: true, width: ''},
  { key: 'password', label: '密码', visible: true, width: ''},
  { key: 'accountType', label: '账户类型', visible: true, width: ''},
  { key: 'nickname', label: '昵称', visible: true, width: ''},
  { key: 'mobile', label: '手机电话', visible: true, width: ''},
  { key: 'email', label: '邮件', visible: true, width: ''},
  { key: 'avatar', label: '账户头像', visible: true, width: ''},
  { key: 'dataScope', label: '数据权限类型', visible: true, width: ''},
  { key: 'status', label: '数据状态', visible: true, width: '80px'},
  { key: 'remark', label: '备注', visible: true, width: ''},
  { key: 'activationToken', label: '激活链接', visible: true, width: ''},
  { key: 'activationExpired', label: '过期时间', visible: true, width: ''},
  { key: 'activationDate', label: '激活时间', visible: true, width: ''},
  { key: 'deptId', label: '所属部门ID', visible: true, width: ''},
  { key: 'positionId', label: '职位ID', visible: true, width: ''},
  { key: 'realName', label: '真实姓名', visible: true, width: ''},
  { key: 'isDeptLeader', label: '是否部门主管', visible: true, width: ''},
]

// 创建专用的删除对话框
const AccountDeleteDialog = createDeleteDialog<SysAccount>('default')

export function AccountListPanel({ 
  selectedAccountId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: AccountListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedAccountId !== undefined) {
      handleParamsUpdate({
        pageNum: 1, // 重置到第一页
        parentId: selectedAccountId || undefined,
      })
    }
  }, [selectedAccountId])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useAccountTableData(queryParams as any)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 选择状态管理
  const [selectedIds, setSelectedIds] = useState<number[]>([])

  // 同步URL参数
  const handleParamsUpdate = (newParams: Record<string, any>) => {
    ;(updateParams as any)(newParams)
  }

  // 选择操作
  const selectAll = (checked: boolean) => {
    setSelectedIds(checked ? data.map(item => item.id) : [])
  }

  const selectOne = (id: number, checked: boolean) => {
    setSelectedIds(prev => 
      checked ? [...prev, id] : prev.filter(selectedId => selectedId !== id)
    )
  }

  const clearSelection = () => {
    setSelectedIds([])
  }

  const isAllSelected = data.length > 0 && selectedIds.length === data.length

  // CRUD 操作
  const createMutation = useCreateAccount()
  const updateMutation = useUpdateAccount()
  const deleteMutation = useDeleteAccount()
  const batchDeleteMutation = useBatchDeleteAccounts()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysAccount | null>(null)

  // 删除确认对话框状态
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<{type: 'single', record: SysAccount} | null>(null)
  const [batchDeleteDialogOpen, setBatchDeleteDialogOpen] = useState(false)

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)

  // 详情查看状态
  const [isDetailOpen, setIsDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysAccount | null>(null)

  // 表格操作
  const handleSelectAll = (checked: boolean) => {
    selectAll(checked)
  }

  const handleSelectOne = (id: number, checked: boolean) => {
    selectOne(id, checked)
  }

  // CRUD 操作处理
  const openCreateDialog = () => {
    if (onAdd) {
      onAdd()
    } else {
      setEditingItem(null)
      setIsFormOpen(true)
    }
  }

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
      // 错误已在 mutation 中处理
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
      // 弹出删除确认对话框
      setDeleteTarget({ type: 'single', record })
      setDeleteDialogOpen(true)
    }
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteTarget?.record) {
      try {
        await deleteMutation.mutateAsync(deleteTarget.record.id)
        setDeleteDialogOpen(false)
        setDeleteTarget(null)
        // React Query 会自动刷新数据
      } catch (error) {
        // 错误已在 mutation 中处理
      }
    }
  }

  const handleBatchDelete = async () => {
    if (selectedIds.length === 0) {
      toast.warning('请选择要删除的数据')
      return
    }
    
    // 弹出批量删除确认对话框
    setBatchDeleteDialogOpen(true)
  }

  // 确认批量删除
  const confirmBatchDelete = async () => {
    try {
      await batchDeleteMutation.mutateAsync(selectedIds)
      clearSelection()
      setBatchDeleteDialogOpen(false)
      // React Query 会自动刷新数据
    } catch (error) {
      // 错误已在 mutation 中处理
    }
  }

  // 获取父账户名称
  const getParentAccountName = (parentId: number | undefined) => {
    if (!parentId || parentId === 0) return '顶级账户'
    if (!data) return '-'
    
    const parent = data.find((item: SysAccount) => item.id === parentId)
    return parent ? (parent.nickname || parent.realName || parent.loginName) : '-'
  }

  // 渲染单元格内容
  const renderCell = (record: SysAccount, columnKey: string) => {
    switch (columnKey) {
      case 'accountType':
        return (
          <DictLabel 
            dictCode={ACCOUNT_DICT_CODES.ACCOUNT_TYPE} 
            value={record.accountType}
            mode="badge"
            useTagColor={true}
          />
        )
      case 'dataScope':
        return (
          <DictLabel 
            dictCode={ACCOUNT_DICT_CODES.DATA_SCOPE} 
            value={record.dataScope}
            mode="text"
          />
        )
      case 'status':
        return (
          <DictLabel 
            dictCode={COMMON_DICT_CODES.ENABLE_DISABLE} 
            value={record.status}
            mode="badge"
            useTagColor={true}
          />
        )
      case 'isDeptLeader':
        return (
          <DictLabel 
            dictCode={COMMON_DICT_CODES.YES_NO} 
            value={record.isDeptLeader}
            mode="text"
          />
        )
      case 'password':
        // 密码字段不显示明文，只显示占位符
        return '●●●●●●'
      case 'created':
        return record.created ? new Date(record.created).toLocaleString() : '-'
      case 'updated':
        return record.updated ? new Date(record.updated).toLocaleString() : '-'
      case 'activationExpired':
      case 'activationDate':
        // 日期时间字段格式化
        const dateValue = (record as any)[columnKey]
        return dateValue ? new Date(dateValue).toLocaleString() : '-'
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
        <div className="bg-blue-50 border border-blue-200 rounded-lg p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-blue-800">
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
              className="text-blue-600 hover:text-blue-800"
            >
              显示所有账户
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单和列控制 */}
      <div className="flex items-center justify-between gap-4 mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的账户）
            const resetParams = {
              pageNum: 1,
              pageSize: (queryParams as any).pageSize,
              ...(selectedAccountId && { parentId: selectedAccountId })
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
        />
        
        <div className="flex items-center gap-2">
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
        </div>
      </div>

      {/* 数据表格 */}
      <div className="flex-1">
        <DataTable
          data={data || []}
          columns={visibleColumns}
          loading={loading}
          error={error}
          selectedIds={selectedIds}
          onSelectAll={handleSelectAll}
          onSelectOne={handleSelectOne}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={renderActions}
        />
      </div>

      {/* 分页 */}
      <div className="mt-4 flex-shrink-0">
        <Pagination
          current={(queryParams as any).pageNum || 1}
          pageSize={(queryParams as any).pageSize || 10}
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
        selectedCount={selectedIds.length}
        onBatchDelete={handleBatchDelete}
        onClearSelection={clearSelection}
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
                  <label className="text-sm font-medium text-gray-500">主键</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.id || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">登录账号</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.loginName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">密码</label>
                  <p className="mt-1 text-sm text-gray-900">
                    ●●●●●●
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">账户类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.accountType || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">昵称</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.nickname || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">手机电话</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.mobile || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">邮件</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.email || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">账户头像</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.avatar || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">数据权限类型</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.dataScope || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">数据状态</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.status === 1 ? '正常' : '停用'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">备注</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.remark || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">激活链接</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.activationToken || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">过期时间</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.activationExpired || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">激活时间</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.activationDate || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">所属部门ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.deptId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">职位ID</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.positionId || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">真实姓名</label>
                  <p className="mt-1 text-sm text-gray-900">
                    {detailItem.realName || '-'}
                  </p>
                </div>
                <div>
                  <label className="text-sm font-medium text-gray-500">是否部门主管</label>
                  <div className="mt-1">
                    <DictLabel 
                      dictCode={COMMON_DICT_CODES.YES_NO} 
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
      <AccountDeleteDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
        target={deleteTarget}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysAccount) => {
          return item?.loginName || `ID: ${item?.id}`
          return `ID: ${item?.id}` // 如果没有找到名称字段，使用ID
        }}
      />

      {/* 批量删除确认对话框 */}
      <Dialog open={batchDeleteDialogOpen} onOpenChange={setBatchDeleteDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>确认批量删除</DialogTitle>
          </DialogHeader>
          <div className="py-4">
            <p className="text-sm text-gray-600">
              确定要删除选中的 {selectedIds.length} 个账户吗？此操作无法撤销。
            </p>
          </div>
          <div className="flex justify-end gap-2">
            <Button
              variant="outline"
              onClick={() => setBatchDeleteDialogOpen(false)}
              disabled={batchDeleteMutation.isPending}
            >
              取消
            </Button>
            <Button
              variant="destructive"
              onClick={confirmBatchDelete}
              disabled={batchDeleteMutation.isPending}
            >
              {batchDeleteMutation.isPending ? '删除中...' : '确定删除'}
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}