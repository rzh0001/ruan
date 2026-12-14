'use client'

import React, { useState } from 'react'
import {useSysPositionTableData, useDeleteSysPosition, useBatchDeleteSysPositions} from './sysPosition.data'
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
import {useDictData} from '@/hooks/useDictData'
import { DICT } from '@/lib/dictCodes'
import { usePermission } from '@/hooks/usePermission'
import {DictLabel} from '@/components/DictLabel'
import type {SysPosition, SysPositionCreateDto, SysPositionUpdateDto} from './sysPosition.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {Button} from '@/components/ui/button'
import {TextField, NumberField, DictClearField} from '@/components/form'
import {RecordDetailDialog, dataScopeLabel, statusBadge, EmptyValue, type DetailField} from '@/components/RecordDetailDialog'
const DataTable = dynamic(() => import('@/components/DataTable').then(m => m.DataTable), { ssr: false }) as typeof DataTableComponent










interface SysPositionListPanelProps {
  onEdit?: (item: SysPosition) => void
  onDelete?: (item: SysPosition) => void
  onAdd?: () => void
}

export function SysPositionListPanel({ 
  onEdit, 
  onDelete,
}: SysPositionListPanelProps) {
  // 权限判断（双击行查看需校验查看权限）
  const { hasPermission } = usePermission()

  // 加载字典数据
  const { data: statusOptions } = useDictData(DICT.ENABLE_STATUS)

  // 构建搜索字段配置（动态加载字典选项）
  const searchFields: SearchField[] = React.useMemo(() => [
    {
      key: 'positionName',
      label: '职位名称',
      type: 'text',
      placeholder: '请输入职位名称',
    },
    {
      key: 'positionCode',
      label: '职位编码',
      type: 'text',
      placeholder: '请输入职位编码',
    },
    {
      key: 'status',
      label: '状态',
      type: 'select',
      placeholder: '请选择状态',
      options: statusOptions?.map(item => ({
        label: item.dictLabel,
        value: item.dictValue
      })) || [],
    },
  ], [statusOptions])

  // 表格列配置
  const defaultColumns: TableColumn[] = [
    { key: 'id', label: '职位ID', visible: false, width: '80'},
    { key: 'positionName', label: '职位名称', visible: true, width: '150'},
    { key: 'positionCode', label: '职位编码', visible: true, width: '150'},
    { key: 'positionLevel', label: '职位级别', visible: true, width: '150'},
    { key: 'status', label: '状态', visible: true, width: '100'},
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
  } = useSysPositionTableData(queryParams)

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
  const deleteMutation = useDeleteSysPosition()
  const batchDeleteMutation = useBatchDeleteSysPositions()

  // 删除确认对话框
  const deleteDialog = useDeleteConfirmDialog<SysPosition>()

  // 批量删除操作
  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  // 选择状态
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<SysPosition | null>(null)

  // CRUD 操作处理
  const openEditDialog = (record: SysPosition) => {
    if (onEdit) {
      onEdit(record)
    }
  }

  const openDetailDialog = (record: SysPosition) => setDetailItem(record)

  const handleDelete = async (record: SysPosition) => {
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
        console.error('删除职位表失败:', error)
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
  const renderCell = (record: SysPosition, columnKey: string) => {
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

  const detailFields: DetailField<SysPosition>[] = [
    { label: '职位名称', key: 'positionName' },
    { label: '职位编码', key: 'positionCode' },
    { label: '职位级别', key: 'positionLevel' },
    { label: '所属部门', key: 'deptName' },
    { label: '数据权限范围', key: 'dataScope', render: (record) => dataScopeLabel(record.dataScope) },
    { label: '状态', key: 'status', render: (record) => statusBadge(record.status, DICT.ENABLE_STATUS) },
    { label: '职位描述', key: 'description', span: 2 },
    { label: '创建时间', key: 'created', render: (record) => detailDate(record.created) },
    { label: '更新时间', key: 'updated', render: (record) => detailDate(record.updated) },
  ]

  // 操作配置（列表下拉与详情按钮组共用同一份定义）
  const getActionProps = (record: SysPosition): ActionMenuProps<SysPosition> => ({
    record,
    onView: () => openDetailDialog(record),
    onEdit: () => openEditDialog(record),
    onDelete: () => handleDelete(record),
    viewPermission: 'system:position:view',
    editPermission: 'system:position:update',
    deletePermission: 'system:position:delete',
  })

  // 渲染操作菜单（列表行）
  const renderActions = (record: SysPosition) => (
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
          onRowDoubleClick={(record) => hasPermission('system:position:view') && openDetailDialog(record)}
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
        deletePermission="system:position:delete"
      />

      {/* 删除确认对话框 */}
      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={deleteMutation.isPending}
        getRecordName={(item: SysPosition) => {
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
        title="职位详情"
        record={detailItem}
        recordName={detailItem?.positionName}
        variant="descriptions"
        subtitle={
          detailItem
            ? `${detailItem.positionName} · ${detailItem.positionCode ?? detailItem.id}`
            : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            职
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
const sysPositionSchema = z.object({
  positionName: z.string().max(50, '长度不能超过50个字符').min(1, '职位名称不能为空'),
  positionCode: z.string().max(50, '长度不能超过50个字符').optional(),
  positionLevel: z.number().int('请输入整数').optional(),
  description: z.string().max(200, '长度不能超过200个字符').optional(),
  status: z.number().int('请输入整数').optional(),
})

type SysPositionFormData = z.infer<typeof sysPositionSchema>

interface SysPositionFormProps {
  initialData?: SysPosition
  onSubmit: (data: SysPositionCreateDto | SysPositionUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysPositionForm({ initialData, onSubmit, onCancel, loading }: SysPositionFormProps) {
  const form = useForm<SysPositionFormData>({
    resolver: zodResolver(sysPositionSchema),
    defaultValues: {
      positionName: initialData?.positionName ?? '',
      positionCode: initialData?.positionCode ?? '',
      positionLevel: initialData?.positionLevel ?? 1,
      description: initialData?.description ?? '',
      status: initialData?.status ?? 1,
    },
  })

  const handleSubmit = (data: SysPositionFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysPositionUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysPositionCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="positionName"
              label="职位名称"
              required
              placeholder="请输入职位名称"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="positionCode"
              label="职位编码"
              placeholder="请输入职位编码"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="positionLevel"
              label="职位级别"
              placeholder="请输入职位级别"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="description"
              label="职位描述"
              placeholder="请输入职位描述"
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
