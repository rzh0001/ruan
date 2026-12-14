'use client'

import React, { useState } from 'react'
import {useSysDictTableData, useDeleteSysDict, useBatchDeleteSysDicts} from './sysDict.data'
import {SearchForm, type SearchField} from '@/components/SearchForm'
import {BatchActions} from '@/components/BatchActions'
import {formatDateTime} from '@/modules/commons/utils/date-utils'
import dynamic from 'next/dynamic'
import type {DataTable as DataTableComponent, TableColumn} from '@/components/DataTable'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {Database} from 'lucide-react'
import {DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ColumnControl} from '@/components/ColumnControl'
import {Pagination} from '@/components/Pagination'
import {useUrlSearchParams} from '@/hooks/useUrlSearchParams'
import {useSelection} from '@/hooks/useSelection'
import {useTableActions} from '@/hooks/useTableActions'
import {usePermission} from '@/hooks/usePermission'
import type {SysDict, SysDictCreateDto, SysDictUpdateDto} from './sysDict.data'
import {sysDictDataApi} from '@/modules/system/sysDictData/sysDictData.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {Button} from '@/components/ui/button'
import {TextField} from '@/components/form'
import {RecordDetailDialog, EmptyValue, type DetailField, type DetailTab} from '@/components/RecordDetailDialog'
const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent









interface SysDictListPanelProps {
  onEdit?: (item: SysDict) => void
  onDelete?: (item: SysDict) => void
  onAdd?: () => void
  onMaintain?: (item: SysDict) => void
}

export function SysDictListPanel({ 
  onEdit, 
  onDelete,
  onMaintain,
}: SysDictListPanelProps) {
  // 构建搜索字段配置（动态加载字典选项）
  const searchFields: SearchField[] = React.useMemo(() => [
    {
      key: 'dictName',
      label: '字典名称',
      type: 'text',
      placeholder: '请输入字典名称',
    },
    {
      key: 'dictCode',
      label: '字典标识',
      type: 'text',
      placeholder: '请输入字典标识',
    },
  ], [])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
    { key: 'id', label: '字典ID', visible: false, width: '80'},
    { key: 'dictName', label: '字典名称', visible: true, width: '150'},
    { key: 'dictCode', label: '字典标识', visible: true, width: '150'},
    { key: 'created', label: '创建时间', visible: true, width: '160'},
    { key: 'updated', label: '更新时间', visible: true, width: '160'},
  ]

  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)


  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysDictTableData(queryParams)

  // 从React Query结果中提取数据
  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  // 同步URL参数
  const handleParamsUpdate = (newParams: Record<string, unknown>) => {
    ;updateParams(newParams)
  }

  // 选择状态管理
  const {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    selectedCount,
  } = useSelection(data)

  // CRUD 操作
  const deleteMutation = useDeleteSysDict()
  const batchDeleteMutation = useBatchDeleteSysDicts()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysDict>()

  // 批量删除操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<SysDict | null>(null)

  const { hasPermission } = usePermission()

  // CRUD 操作处理
  const openEditDialog = (record: SysDict) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const openDetailDialog = (record: SysDict) => setDetailItem(record)

  // 双击行查看详情同样需要「查看」权限，与操作菜单的 viewPermission 保持一致（fail-closed）
  const handleRowDoubleClick = (record: SysDict) => {
    if (hasPermission('system:dict:view')) {
      openDetailDialog(record)
    }
  }

  const handleDelete = async (record: SysDict) => {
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
      } catch (error) {
        console.error('删除字典表失败:', error)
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
  const renderCell = (record: SysDict, columnKey: string) => {
    switch (columnKey) {
      case 'created':
        return record.created ? formatDateTime(record.created) : '-'
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] || '-')
    }
  }

  const detailDate = (value?: string) =>
    value ? formatDateTime(value) : <EmptyValue />

  const detailFields: DetailField<SysDict>[] = [
    { label: '字典名称', key: 'dictName' },
    { label: '字典标识', key: 'dictCode' },
    { label: '字典描述', key: 'description', span: 2 },
    { label: '创建时间', key: 'created', render: (record) => detailDate(record.created) },
    { label: '更新时间', key: 'updated', render: (record) => detailDate(record.updated) },
  ]

  const detailTabs: DetailTab<SysDict>[] = [
    {
      key: 'basic',
      label: '基本信息',
      fields: detailFields,
    },
    {
      key: 'items',
      label: '字典项',
      load: async (record) => {
        const res = await sysDictDataApi.getListByDictCode(record.dictCode)
        const items = res.data ?? []
        if (items.length === 0) {
          return (
            <div className="rounded-(--radius-ui-btn) border border-dashed px-3 py-8 text-center text-sm text-muted-foreground">
              暂无字典项
            </div>
          )
        }
        return (
          <div className="overflow-hidden rounded-(--radius-ui-btn) border text-sm">
            {items.map((item) => (
              <div
                key={item.id}
                className="grid grid-cols-[1fr_1fr_80px] items-center gap-3 border-b px-3 py-2.5 last:border-b-0"
              >
                <span className="truncate font-medium text-foreground">
                  {item.dictLabel || <EmptyValue />}
                </span>
                <span className="truncate font-mono text-[12.5px] text-foreground">
                  {item.dictValue || <EmptyValue />}
                </span>
                <span className="text-right text-muted-foreground">
                  {item.sortOrder ?? <EmptyValue />}
                </span>
              </div>
            ))}
          </div>
        )
      },
    },
  ]

  // 操作配置（列表下拉与详情按钮组共用同一份定义）
  const getActionProps = (record: SysDict): ActionMenuProps<SysDict> => ({
    record,
    onView: () => openDetailDialog(record),
    onEdit: () => openEditDialog(record),
    onDelete: () => handleDelete(record),
    customActions: onMaintain
      ? [{
          key: 'maintain',
          label: '维护',
          icon: <Database className="h-4 w-4" />,
          onClick: () => onMaintain(record),
        }]
      : [],
    viewPermission: 'system:dict:view',
    editPermission: 'system:dict:update',
    deletePermission: 'system:dict:delete',
  })

  // 渲染操作菜单（列表行）
  const renderActions = (record: SysDict) => (
    <ActionMenu {...getActionProps(record)} />
  )


  return (
    <div className="h-full flex flex-col">

      {/* 搜索表单 */}
      <div className="mb-4 shrink-0">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            // 重置时只保留分页参数
            const resetParams = {
              pageNum: 1,
              pageSize: Number((queryParams).pageSize) || 10,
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
      <div className="flex-1 overflow-y-auto">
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
          onRowDoubleClick={handleRowDoubleClick}
          scrollMode="auto"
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
        deletePermission="system:dict:delete"
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysDict) => {
          return `ID: ${item?.id}`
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

      {/* 双击行 / 查看详情 */}
      <RecordDetailDialog
        open={detailItem !== null}
        onOpenChange={(open) => {
          if (!open) setDetailItem(null)
        }}
        title="字典详情"
        record={detailItem}
        recordName={detailItem?.dictName}
        variant="tabs"
        tabs={detailTabs}
        subtitle={
          detailItem
            ? `${detailItem.dictName} · ${detailItem.dictCode}`
            : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            字
          </div>
        }
        fields={detailFields}
        footer={
          detailItem ? (
            <DetailActionButtons
              {...getActionProps(detailItem)}
              onBeforeAction={() => setDetailItem(null)}
            />
          ) : null
        }
      />
    </div>
  )
}

// 表单验证模式
const sysDictSchema = z.object({
  dictName: z.string().max(100, '长度不能超过100个字符').min(1, '字典名称不能为空'),
  dictCode: z.string().max(40, '长度不能超过40个字符').min(1, '字典标识不能为空'),
  description: z.string().max(500, '长度不能超过500个字符').optional(),
})

type SysDictFormData = z.infer<typeof sysDictSchema>

interface SysDictFormProps {
  initialData?: Partial<SysDict>
  onSubmit: (data: SysDictCreateDto | SysDictUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysDictForm({ initialData, onSubmit, onCancel, loading }: SysDictFormProps) {
  const form = useForm<SysDictFormData>({
    resolver: zodResolver(sysDictSchema),
    defaultValues: {
      dictName: initialData?.dictName ?? '',
      dictCode: initialData?.dictCode ?? '',
      description: initialData?.description ?? '',
    },
  })

  const handleSubmit = (data: SysDictFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysDictUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysDictCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="dictName"
              label="字典名称"
              required
              placeholder="请输入字典名称"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictCode"
              label="字典标识"
              required
              placeholder="请输入字典标识"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="description"
              label="字典描述"
              placeholder="请输入字典描述"
              disabled={loading}
            />
          </div>

          <div className="flex justify-end space-x-3 pt-6 border-t border-border">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '保存中...' : (initialData ? '更新' : '创建')}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
