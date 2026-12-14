'use client'

import React, { useState } from 'react'

import {useConfigTableData, useDeleteConfig, useBatchDeleteConfigs} from './config.data'
import {SearchForm, type SearchField} from '@/components/SearchForm'
import {BatchActions} from '@/components/BatchActions'
import {formatDateTime} from '@/modules/commons/utils/date-utils'
import dynamic from 'next/dynamic'
import type {DataTable as DataTableComponent, TableColumn} from '@/components/DataTable'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {DeleteConfirmDialog, BatchDeleteConfirmDialog, useDeleteConfirmDialog} from '@/components/DeleteConfirmDialog'
import {ColumnControl} from '@/components/ColumnControl'
import {Pagination} from '@/components/Pagination'
import {useUrlSearchParams} from '@/hooks/useUrlSearchParams'
import {useSelection} from '@/hooks/useSelection'
import {useTableActions} from '@/hooks/useTableActions'
import {usePermission} from '@/hooks/usePermission'
import type {SysConfig, ConfigCreateDto, ConfigUpdateDto} from './config.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {Button} from '@/components/ui/button'
import {TextField, TextareaField} from '@/components/form'
import {RecordDetailDialog, EmptyValue, type DetailField} from '@/components/RecordDetailDialog'
const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent








interface ConfigListPanelProps {
  onEdit?: (config: SysConfig) => void
  onDelete?: (config: SysConfig) => void
}

// 搜索字段配置
const searchFields: SearchField[] = [
  {
    key: 'configName',
    label: '参数名称',
    type: 'text',
    placeholder: '请输入参数名称',
  },
  {
    key: 'configKey',
    label: '参数键名',
    type: 'text',
    placeholder: '请输入参数键名',
  },
  {
    key: 'configValue',
    label: '参数键值',
    type: 'text',
    placeholder: '请输入参数键值',
  },
]

// 表格列配置
const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: false, width: '80px'},
  { key: 'configName', label: '参数名称', visible: true, width: '200px'},
  { key: 'configKey', label: '参数键名', visible: true, width: '240px'},
  { key: 'configValue', label: '参数键值', visible: true, width: ''},
  { key: 'remark', label: '备注', visible: true, width: ''},
  { key: 'created', label: '创建时间', visible: true, width: '160px'},
]

export function ConfigListPanel({
  onEdit,
  onDelete,
}: ConfigListPanelProps) {
  // URL 参数管理
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)

  // 表格数据管理 - 使用React Query
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useConfigTableData(queryParams)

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
  const deleteMutation = useDeleteConfig()
  const batchDeleteMutation = useBatchDeleteConfigs()

  // 删除确认对话框（onDelete 未传入时的兜底）
  const deleteDialog = useDeleteConfirmDialog<SysConfig>()

  // 批量删除操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<SysConfig | null>(null)

  const { hasPermission } = usePermission()

  const handleDelete = async (record: SysConfig) => {
    if (onDelete) {
      onDelete(record)
    } else {
      deleteDialog.openDialog(record)
    }
  }

  const openDetailDialog = (record: SysConfig) => setDetailItem(record)

  // 双击行查看详情同样需要「查看」权限，与操作菜单的 viewPermission 保持一致（fail-closed）
  const handleRowDoubleClick = (record: SysConfig) => {
    if (hasPermission('system:config:view')) {
      openDetailDialog(record)
    }
  }

  // 确认删除单个项目
  const confirmDelete = async () => {
    if (deleteDialog.target) {
      try {
        await deleteMutation.mutateAsync(deleteDialog.target.id)
        deleteDialog.closeDialog()
      } catch (error) {
        console.error('删除系统配置失败:', error)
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
  const renderCell = (record: SysConfig, columnKey: string) => {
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

  const detailFields: DetailField<SysConfig>[] = [
    { label: '参数名称', key: 'configName' },
    { label: '参数键名', key: 'configKey' },
    { label: '参数键值', key: 'configValue', span: 2 },
    { label: '备注', key: 'remark', span: 2 },
    { label: '创建时间', key: 'created', render: (record) => detailDate(record.created) },
    { label: '更新时间', key: 'updated', render: (record) => detailDate(record.updated) },
  ]

  // 操作配置（列表下拉与详情按钮组共用同一份定义）
  const getActionProps = (record: SysConfig): ActionMenuProps<SysConfig> => ({
    record,
    onView: () => openDetailDialog(record),
    onEdit: () => onEdit?.(record),
    onDelete: () => handleDelete(record),
    viewPermission: 'system:config:view',
    editPermission: 'system:config:update',
    deletePermission: 'system:config:delete',
  })

  // 渲染操作菜单（列表行）
  const renderActions = (record: SysConfig) => (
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
          defaultVisibleCount={3}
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
        deletePermission="system:config:delete"
      />

      {/* 删除确认对话框 - 仅在没有外部处理时显示 */}
      {!onDelete && (
        <DeleteConfirmDialog
          open={deleteDialog.open}
          onOpenChange={deleteDialog.setOpen}
          target={deleteDialog.target}
          onConfirm={confirmDelete}
          loading={deleteMutation.isPending}
          getRecordName={(item: SysConfig) => {
            return item?.configName || item?.configKey || `ID: ${item?.id}`
          }}
        />
      )}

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
        title="参数配置详情"
        record={detailItem}
        recordName={detailItem?.configName}
        variant="descriptions"
        subtitle={
          detailItem
            ? `${detailItem.configName} · ${detailItem.configKey}`
            : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            配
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

// 表单验证Schema
const configSchema = z.object({
  configName: z.string().max(50, '参数名称长度不能超过50个字符').min(1, '参数名称不能为空'),
  configKey: z.string().max(50, '参数键名长度不能超过50个字符').min(1, '参数键名不能为空'),
  configValue: z.string().max(500, '参数键值长度不能超过500个字符').min(1, '参数键值不能为空'),
  remark: z.string().max(200, '备注长度不能超过200个字符').optional(),
})

type ConfigFormData = z.infer<typeof configSchema>

interface ConfigFormProps {
  initialData?: SysConfig
  onSubmit: (data: ConfigCreateDto | ConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function ConfigForm({
  initialData,
  onSubmit,
  onCancel,
  loading = false,
}: ConfigFormProps) {
  const form = useForm<ConfigFormData>({
    resolver: zodResolver(configSchema),
    defaultValues: {
      configName: initialData?.configName || '',
      configKey: initialData?.configKey || '',
      configValue: initialData?.configValue || '',
      remark: initialData?.remark || '',
    },
  })

  const handleSubmit = (data: ConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as ConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as ConfigCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
        <TextField
          control={form.control}
          name="configName"
          label="参数名称"
          required
          placeholder="请输入参数名称"
          disabled={loading}
        />

        <TextField
          control={form.control}
          name="configKey"
          label="参数键名"
          required
          placeholder="请输入参数键名，如 sys.account.initPassword"
          disabled={loading}
        />

        <TextareaField
          control={form.control}
          name="configValue"
          label="参数键值"
          required
          placeholder="请输入参数键值"
          rows={3}
          disabled={loading}
        />

        <TextareaField
          control={form.control}
          name="remark"
          label="备注"
          placeholder="请输入备注"
          rows={2}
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
