'use client'

import React, { useState } from 'react'
import dynamic from 'next/dynamic'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'

import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { BatchActions } from '@/components/BatchActions'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {
  DeleteConfirmDialog,
  BatchDeleteConfirmDialog,
  useDeleteConfirmDialog,
} from '@/components/DeleteConfirmDialog'
import { RecordDetailDialog, statusBadge, EmptyValue, type DetailField } from '@/components/RecordDetailDialog'
import { DictLabel } from '@/components/DictLabel'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, DictClearField, IconField } from '@/components/form'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { useSelection } from '@/hooks/useSelection'
import { useTableActions } from '@/hooks/useTableActions'
import { useDictData } from '@/hooks/useDictData'
import { usePermission } from '@/hooks/usePermission'
import { DICT } from '@/lib/dictCodes'
import { formatDateTime } from '@/modules/commons/utils/date-utils'
import {
  useSysAppTableData,
  useDeleteSysApp,
  useBatchDeleteSysApps,
  type SysApp,
  type SysAppCreateDto,
  type SysAppUpdateDto,
} from './sysApp.data'

const DataTable = dynamic(
  () => import('@/components/DataTable').then((m) => m.DataTable),
  { ssr: false },
) as typeof DataTableComponent

interface SysAppListPanelProps {
  onEdit?: (item: SysApp) => void
  onDelete?: (item: SysApp) => void
}

export function SysAppListPanel({ onEdit, onDelete }: SysAppListPanelProps) {
  const { hasPermission } = usePermission()
  const { data: statusOptions } = useDictData(DICT.ENABLE_STATUS)

  const searchFields: SearchField[] = React.useMemo(() => [
    {
      key: 'appCode',
      label: '应用编码',
      type: 'text',
      placeholder: '请输入应用编码',
    },
    {
      key: 'appName',
      label: '应用名称',
      type: 'text',
      placeholder: '请输入应用名称',
    },
    {
      key: 'status',
      label: '状态',
      type: 'select',
      placeholder: '请选择状态',
      options: statusOptions?.map((item) => ({
        label: item.dictLabel,
        value: item.dictValue,
      })) || [],
    },
  ], [statusOptions])

  const defaultColumns: TableColumn[] = [
    { key: 'appCode', label: '应用编码', visible: true, width: '160' },
    { key: 'appName', label: '应用名称', visible: true, width: '180' },
    { key: 'basePath', label: '路径前缀', visible: true, width: '150' },
    { key: 'defaultPath', label: '默认落地页', visible: true, width: '180' },
    { key: 'sortOrder', label: '显示顺序', visible: true, width: '100' },
    { key: 'status', label: '状态', visible: true, width: '100' },
    { key: 'updated', label: '更新时间', visible: false, width: '160' },
  ]

  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useSysAppTableData(queryParams)

  const data = queryResult?.data?.records || []
  const total = queryResult?.data?.totalRow || 0

  const handleParamsUpdate = (newParams: Record<string, unknown>) => {
    updateParams(newParams)
  }

  const {
    selectedIds,
    selectAll,
    selectOne,
    clearSelection,
    selectedCount,
  } = useSelection(data)

  const deleteMutation = useDeleteSysApp()
  const batchDeleteMutation = useBatchDeleteSysApps()
  const deleteDialog = useDeleteConfirmDialog<SysApp>()
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<SysApp | null>(null)

  const openEditDialog = (record: SysApp) => {
    onEdit?.(record)
  }

  const handleDelete = (record: SysApp) => {
    if (onDelete) {
      onDelete(record)
    } else {
      deleteDialog.openDialog(record)
    }
  }

  const confirmDelete = async () => {
    if (!deleteDialog.target) return
    try {
      await deleteMutation.mutateAsync(deleteDialog.target.id)
      deleteDialog.closeDialog()
    } catch (error) {
      console.error('删除应用失败:', error)
    }
  }

  const confirmBatchDelete = async () => {
    await confirmBatchDeleteAction(selectedIds, batchDeleteMutation.mutateAsync, clearSelection)
  }

  const renderCell = (record: SysApp, columnKey: string) => {
    switch (columnKey) {
      case 'status':
        return (
          <DictLabel
            dictCode={DICT.ENABLE_STATUS}
            value={record.status}
            mode="badge"
            useTagColor={true}
          />
        )
      case 'updated':
        return record.updated ? formatDateTime(record.updated) : '-'
      default:
        return String((record as unknown as Record<string, unknown>)[columnKey] ?? '-')
    }
  }

  const detailDate = (value?: string) =>
    value ? formatDateTime(value) : <EmptyValue />

  const detailFields: DetailField<SysApp>[] = [
    { label: '应用编码', key: 'appCode' },
    { label: '应用名称', key: 'appName' },
    { label: '图标', key: 'icon', render: (record) => record.icon || <EmptyValue /> },
    { label: '路径前缀', key: 'basePath' },
    { label: '默认落地页', key: 'defaultPath' },
    { label: '显示顺序', key: 'sortOrder' },
    { label: '状态', key: 'status', render: (record) => statusBadge(record.status, DICT.ENABLE_STATUS) },
    { label: '创建时间', key: 'created', render: (record) => detailDate(record.created) },
    { label: '更新时间', key: 'updated', render: (record) => detailDate(record.updated) },
  ]

  const getActionProps = (record: SysApp): ActionMenuProps<SysApp> => ({
    record,
    onView: () => setDetailItem(record),
    onEdit: () => openEditDialog(record),
    onDelete: () => handleDelete(record),
    viewPermission: 'system:app:view',
    editPermission: 'system:app:update',
    deletePermission: 'system:app:delete',
  })

  const renderActions = (record: SysApp) => <ActionMenu {...getActionProps(record)} />

  return (
    <div className="h-full flex flex-col">
      <div className="mb-2 shrink-0">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
          onReset={() => {
            handleParamsUpdate({
              pageNum: 1,
              pageSize: Number(queryParams.pageSize) || 10,
            })
          }}
          loading={false}
          defaultVisibleCount={4}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map((col) => ({
                key: col.key,
                label: col.label,
                visible: col.visible,
              }))}
              onColumnChange={(updatedColumns) => {
                const newVisibleColumns = visibleColumns.map((col) => {
                  const updated = updatedColumns.find((c) => c.key === col.key)
                  return updated ? { ...col, visible: updated.visible } : col
                })
                setVisibleColumns(newVisibleColumns)
              }}
            />
          }
        />
      </div>

      <div>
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
          onRowDoubleClick={(record) => hasPermission('system:app:view') && setDetailItem(record)}
          scrollMode="auto"
          footer={
            <Pagination
              current={Number(queryParams.pageNum) || 1}
              pageSize={Number(queryParams.pageSize) || 10}
              total={total}
              onPageChange={(pageNum: number) => handleParamsUpdate({ pageNum })}
              onPageSizeChange={(pageSize: number) => handleParamsUpdate({ pageNum: 1, pageSize })}
            />
          }
        />
      </div>

      <BatchActions
        selectedCount={selectedCount}
        onBatchDelete={() => handleBatchDeleteCheck(selectedIds)}
        onClearSelection={clearSelection}
        deletePermission="system:app:delete"
      />

      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysApp) => item?.appName || item?.appCode || `ID: ${item?.id}`}
      />

      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedCount}
        onConfirm={confirmBatchDelete}
        loading={batchDeleteMutation.isPending}
      />

      <RecordDetailDialog
        open={detailItem !== null}
        onOpenChange={(open) => {
          if (!open) setDetailItem(null)
        }}
        title="应用详情"
        record={detailItem}
        recordName={detailItem?.appName}
        variant="descriptions"
        subtitle={
          detailItem ? `${detailItem.appName} · ${detailItem.appCode}` : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            应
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

const sysAppSchema = z.object({
  appCode: z
    .string()
    .max(64, '长度不能超过64个字符')
    .min(1, '应用编码不能为空')
    .regex(/^[a-z0-9][a-z0-9-]*$/, '应用编码只允许小写字母、数字和连字符'),
  appName: z.string().max(64, '长度不能超过64个字符').min(1, '应用名称不能为空'),
  icon: z.string().max(64, '长度不能超过64个字符').optional(),
  basePath: z
    .string()
    .max(128, '长度不能超过128个字符')
    .min(1, '路径前缀不能为空')
    .regex(/^\/.*/, '路径前缀必须以 / 开头'),
  defaultPath: z
    .string()
    .max(200, '长度不能超过200个字符')
    .min(1, '默认落地页不能为空')
    .regex(/^\/.*/, '默认落地页必须以 / 开头'),
  sortOrder: z.number().int('请输入整数').optional(),
  status: z.number().int('请输入整数').optional(),
})

type SysAppFormData = z.infer<typeof sysAppSchema>

interface SysAppFormProps {
  initialData?: SysApp
  onSubmit: (data: SysAppCreateDto | SysAppUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysAppForm({ initialData, onSubmit, onCancel, loading }: SysAppFormProps) {
  const form = useForm<SysAppFormData>({
    resolver: zodResolver(sysAppSchema),
    defaultValues: {
      appCode: initialData?.appCode ?? '',
      appName: initialData?.appName ?? '',
      icon: initialData?.icon ?? '',
      basePath: initialData?.basePath ?? '',
      defaultPath: initialData?.defaultPath ?? '',
      sortOrder: initialData?.sortOrder ?? 0,
      status: initialData?.status ?? 1,
    },
  })

  const handleSubmit = (data: SysAppFormData) => {
    if (initialData) {
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysAppUpdateDto)
    } else {
      onSubmit(data as SysAppCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="appCode"
              label="应用编码"
              required
              placeholder="如 pm-workspace"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="appName"
              label="应用名称"
              required
              placeholder="请输入应用名称"
              disabled={loading}
            />
            <IconField
              control={form.control}
              name="icon"
              label="图标"
              placeholder="请选择图标"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="basePath"
              label="路径前缀"
              required
              placeholder="如 /pm"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="defaultPath"
              label="默认落地页"
              required
              placeholder="如 /pm/project"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="sortOrder"
              label="显示顺序"
              placeholder="请输入显示顺序"
              disabled={loading}
            />
            <DictClearField
              control={form.control}
              name="status"
              label="状态"
              dictCode={DICT.ENABLE_STATUS}
              placeholder="请选择状态"
              disabled={loading}
              valueType="number"
            />
          </div>

          <p className="text-xs text-muted-foreground">
            应用本身不配置权限列，全部启用应用都会展示在应用切换器中；进入应用后的访问权限由路由守卫与菜单权限控制，菜单权限请在菜单管理中维护。
          </p>

          <div className="flex justify-end space-x-3 pt-6 border-t border-border">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '保存中...' : initialData ? '更新' : '创建'}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
