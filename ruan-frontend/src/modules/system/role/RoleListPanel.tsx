'use client'

import React, { useState } from 'react'
import {Button} from '@/components/ui/button'
import {useRoleTableData, useCreateRole, useUpdateRole, useDeleteRole, useBatchDeleteRoles} from './role.data'
import {SearchForm, type SearchField} from '@/components/SearchForm'
import {BatchActions} from '@/components/BatchActions'
import {formatDateTime} from '@/modules/commons/utils/date-utils'
import {useSelection} from '@/hooks/useSelection'
import {useTableActions} from '@/hooks/useTableActions'
import dynamic from 'next/dynamic'
import type {DataTable as DataTableComponent, TableColumn} from '@/components/DataTable'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ColumnControl} from '@/components/ColumnControl'
import {Pagination} from '@/components/Pagination'
import {useUrlSearchParams} from '@/hooks/useUrlSearchParams'
import type {SysRole, RoleCreateDto, RoleUpdateDto} from './role.data'
import {RecordDetailDialog, dataScopeLabel, statusBadge, EmptyValue, type DetailTab} from '@/components/RecordDetailDialog'
import { DICT } from '@/lib/dictCodes'
import { useDictDataMap } from '@/hooks/useDictData'
import { usePermission } from '@/hooks/usePermission'
import {sysMenuApi, type SysMenu} from '@/modules/system/sysMenu/sysMenu.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {TextField, NumberField, TextareaField, DictSelectField} from '@/components/form'
import {Dialog, DialogContent, DialogHeader, DialogTitle} from '@/components/ui/dialog'
const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent








interface RoleListPanelProps {
  selectedRoleId?: string | null
  onEdit?: (role: SysRole) => void
  onDelete?: (role: SysRole) => void
  onAdd?: (parentId?: string) => void
  onClearSelection?: () => void
}

// 搜索字段配置（状态选项由数据字典驱动，需在组件内通过 hook 构建）
function useSearchFields(): SearchField[] {
  const { getOptions } = useDictDataMap(DICT.ROLE_STATUS)
  return [
    {
      key: 'roleName',
      label: '角色名称',
      type: 'text',
      placeholder: '请输入角色名称',
    },
    {
      key: 'roleCode',
      label: '角色编码',
      type: 'text',
      placeholder: '请输入角色编码',
    },
    {
      key: 'description',
      label: '角色描述',
      type: 'text',
      placeholder: '请输入角色描述',
    },
    {
      key: 'dataScope',
      label: '数据权限范围',
      type: 'text',
      placeholder: '请输入数据权限范围',
    },
    {
      key: 'status',
      label: '状态',
      type: 'select',
      options: getOptions(),
      placeholder: '请输入状态',
    },
    {
      key: 'sortOrder',
      label: '显示顺序',
      type: 'text',
      placeholder: '请输入显示顺序',
    },
  ]
}

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: false, width: '80px'},
  { key: 'roleName', label: '角色名称', visible: true, width: ''},
  { key: 'roleCode', label: '角色编码', visible: true, width: ''},
  { key: 'description', label: '角色描述', visible: true, width: ''},
  { key: 'dataScope', label: '数据权限范围', visible: true, width: '', dictCode: DICT.DATA_SCOPE, dictMode: 'text'},
  { key: 'status', label: '状态', visible: true, width: '80px', dictCode: DICT.ROLE_STATUS, dictMode: 'badge'},
  { key: 'sortOrder', label: '显示顺序', visible: true, width: ''},
]

type MenuTreeNode = SysMenu & { children?: MenuTreeNode[] }

const flattenMenus = (nodes: MenuTreeNode[]): MenuTreeNode[] =>
  nodes.flatMap((node) => [node, ...flattenMenus(node.children ?? [])])

const roleDetailTabs: DetailTab<SysRole>[] = [
  {
    key: 'basic',
    label: '基本信息',
    fields: [
      { label: '角色名称', key: 'roleName' },
      { label: '角色编码', key: 'roleCode' },
      { label: '角色描述', key: 'description', span: 2 },
      { label: '数据权限范围', key: 'dataScope', render: (record) => dataScopeLabel(record.dataScope) },
      { label: '状态', key: 'status', render: (record) => statusBadge(record.status, DICT.ROLE_STATUS) },
      { label: '显示顺序', key: 'sortOrder' },
    ],
  },
  {
    key: 'menus',
    label: '系统菜单',
    load: async () => {
      const menus = (await sysMenuApi.getTree()).data as MenuTreeNode[] | undefined
      const flat = flattenMenus(menus ?? [])
      if (flat.length === 0) {
        return (
          <div className="flex items-center gap-2 rounded-(--radius-ui-btn) border border-dashed px-4 py-8 text-sm text-muted-foreground">
            <EmptyValue />
            暂无系统菜单
          </div>
        )
      }
      return (
        <div className="space-y-2 text-sm">
          <p className="text-xs text-muted-foreground">系统菜单（只读），并非该角色专属权限配置。</p>
          <div className="grid grid-cols-2 gap-x-6 gap-y-1 rounded-(--radius-ui-btn) border bg-muted/20 p-3">
            {flat.map((menu) => (
              <div key={menu.id} className="flex min-w-0 items-center justify-between gap-3 border-b border-dashed py-1 last:border-0">
                <span className="truncate text-foreground">{menu.menuName || <EmptyValue />}</span>
                <span className="shrink-0 font-mono text-[12px] text-muted-foreground">{menu.menuCode || <EmptyValue />}</span>
              </div>
            ))}
          </div>
        </div>
      )
    },
  },
]

export function RoleListPanel({ 
  selectedRoleId, 
  onEdit, 
  onDelete, 
  onAdd,
  onClearSelection
}: RoleListPanelProps) {
  // 权限判断（双击行查看需校验查看权限）
  const { hasPermission } = usePermission()

  // 搜索字段（状态选项来自数据字典）
  const searchFields = useSearchFields()

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 同步URL参数
  const handleParamsUpdate = React.useCallback((newParams: Record<string, unknown>) => {
    ;updateParams(newParams)
  }, [updateParams])

  // 添加额外的参数（不在搜索表单中的）
  React.useEffect(() => {
    if (selectedRoleId !== undefined) {
      // 使用 setTimeout 来避免在渲染过程中调用 setState
      const timeoutId = setTimeout(() => {
        handleParamsUpdate({
          pageNum: 1, // 重置到第一页
          parentId: selectedRoleId || undefined,
        })
      }, 0)
      
      return () => clearTimeout(timeoutId)
    }
  }, [selectedRoleId, handleParamsUpdate])

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useRoleTableData(queryParams)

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
  const createMutation = useCreateRole()
  const updateMutation = useUpdateRole()
  const deleteMutation = useDeleteRole()
  const batchDeleteMutation = useBatchDeleteRoles()

  // 表单状态（仅在没有外部处理时使用）
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<SysRole | null>(null)

  // 删除确认对话框状态
  const deleteDialog = useDeleteConfirmDialog<SysRole>()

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
  const [detailItem, setDetailItem] = useState<SysRole | null>(null)

  // CRUD 操作处理
  const openEditDialog = (record: SysRole) => {
    if (onEdit) {
      onEdit(record)
    } else {
      setEditingItem(record)
      setIsFormOpen(true)
    }
  }

  const openDetailDialog = (record: SysRole) => {
    setDetailItem(record)
    setIsDetailOpen(true)
  }

  const detailSubtitle = detailItem
    ? [detailItem.roleName, detailItem.roleCode]
        .filter((value, index, values) => Boolean(value) && values.indexOf(value) === index)
        .join(' · ')
    : undefined

  const handleFormSubmit = async (data: RoleCreateDto | RoleUpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as RoleUpdateDto)
      } else {
        await createMutation.mutateAsync(data as RoleCreateDto)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      // React Query 会自动刷新数据
    } catch (error) {
      console.error('创建/更新角色失败:', error)
    }
  }

  const handleFormCancel = () => {
    setIsFormOpen(false)
    setEditingItem(null)
  }

  const handleDelete = async (record: SysRole) => {
    if (onDelete) {
      onDelete(record)
    } else {
      // 弹出删除确认对话框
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
        console.error('删除角色失败:', error)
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
  const renderCell = (record: SysRole, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? formatDateTime(record.created) : '-'
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  // 操作配置（列表下拉与详情按钮组共用同一份定义）
  const getActionProps = (record: SysRole): ActionMenuProps<SysRole> => ({
    record,
    onView: () => openDetailDialog(record),
    onEdit: () => {
      if (onEdit) {
        onEdit(record)
      } else {
        openEditDialog(record)
      }
    },
    onDelete: () => {
      if (onDelete) {
        onDelete(record)
      } else {
        handleDelete(record)
      }
    },
    viewPermission: 'system:role:view',
    editPermission: 'system:role:update',
    deletePermission: 'system:role:delete',
  })

  // 渲染操作菜单（列表行）
  const renderActions = (record: SysRole) => (
    <ActionMenu {...getActionProps(record)} />
  )

  // 获取当前选中角色的名称（用于显示过滤状态）
  const getSelectedRoleName = () => {
    if (!selectedRoleId || !data) return null
    
    const selectedRole = data.find((item: SysRole) => item.id === selectedRoleId)
    return selectedRole ? selectedRole.roleName : `角色ID: ${selectedRoleId}`
  }

  return (
    <div className="h-full flex flex-col">
      {/* 过滤状态提示 */}
      {selectedRoleId && (
        <div className="bg-primary/5 border border-primary/20 p-3 mb-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium text-primary">
                当前查看：{getSelectedRoleName()} 下的子角色
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                // 清除过滤，显示所有角色
                handleParamsUpdate({ pageNum: 1, parentId: undefined })
                // 通知父组件清除选择状态
                onClearSelection?.()
              }}
              className="text-primary hover:text-primary/80"
            >
              显示所有角色
            </Button>
          </div>
        </div>
      )}

      {/* 搜索表单 */}
      <div className="mb-4">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数和parentId（如果有选中的角色）
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
              ...(selectedRoleId && { parentId: selectedRoleId })
            }
            handleParamsUpdate(resetParams)
          }}
          loading={false}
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
          onRowDoubleClick={(record) => hasPermission('system:role:view') && openDetailDialog(record)}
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
        deletePermission="system:role:delete"
      />

      {/* 表单对话框 - 仅在没有外部处理时显示 */}
      {!onEdit && !onAdd && (
        <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
          <DialogContent className="max-w-2xl">
            <DialogHeader>
              <DialogTitle>
                {editingItem ? '编辑角色' : '新增角色'}
              </DialogTitle>
            </DialogHeader>
            
            <RoleForm
              initialData={editingItem || undefined}
              onSubmit={handleFormSubmit}
              onCancel={handleFormCancel}
              loading={createMutation.isPending || updateMutation.isPending}
            />
          </DialogContent>
        </Dialog>
      )}

      {/* 详情查看对话框 */}
      <RecordDetailDialog<SysRole>
        open={isDetailOpen}
        onOpenChange={setIsDetailOpen}
        title="角色详情"
        record={detailItem}
        recordName={detailItem?.roleName}
        subtitle={detailSubtitle}
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            角
          </div>
        }
        variant="tabs"
        tabs={roleDetailTabs}
        footer={
          detailItem ? (
            <DetailActionButtons
              {...getActionProps(detailItem)}
              onBeforeAction={() => setIsDetailOpen(false)}
            />
          ) : null
        }
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysRole) => {
          return item?.roleName || `ID: ${item?.id}`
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
const roleSchema = z.object({
  roleName: z.string().max(50, '角色名称长度不能超过50个字符').min(1, '角色名称不能为空'),
  roleCode: z.string().max(50, '角色编码长度不能超过50个字符').optional(),
  description: z.string().max(200, '角色描述长度不能超过200个字符').optional(),
  dataScope: z.number().optional(),
  status: z.number().optional(),
  sortOrder: z.number().optional(),
})

type RoleFormData = z.infer<typeof roleSchema>

interface RoleFormProps {
  initialData?: SysRole
  defaultParentId?: string
  onSubmit: (data: RoleCreateDto | RoleUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function RoleForm({ 
  initialData,
  onSubmit, 
  onCancel, 
  loading = false 
}: RoleFormProps) {
  const form = useForm<RoleFormData>({
    resolver: zodResolver(roleSchema),
    defaultValues: {
      roleName: initialData?.roleName || '',
      roleCode: initialData?.roleCode || '',
      description: initialData?.description || '',
      dataScope: initialData?.dataScope,
      status: initialData?.status ?? 1, // 默认启用
      sortOrder: initialData?.sortOrder,
    },
  })

  const handleSubmit = (data: RoleFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as RoleUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as RoleCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <TextField
          control={form.control}
          name="roleName"
          label="角色名称"
          required
          placeholder="请输入角色名称"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="roleCode"
          label="角色编码"
          placeholder="请输入角色编码"
          disabled={loading}
        />
        
        <TextareaField
          control={form.control}
          name="description"
          label="角色描述"
          placeholder="请输入角色描述"
          rows={3}
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="dataScope"
          label="数据权限范围"
          placeholder="请输入数据权限范围"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="status"
          label="状态"
          dictCode={DICT.ROLE_STATUS}
          valueType="number"
          placeholder="请选择状态"
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="sortOrder"
          label="显示顺序"
          placeholder="请输入显示顺序"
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
