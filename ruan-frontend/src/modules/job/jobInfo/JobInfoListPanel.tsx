'use client'

import React, { useState } from 'react'
import dynamic from 'next/dynamic'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { PlayCircle, PauseCircle, RotateCcw } from 'lucide-react'

import { DICT } from '@/lib/dictCodes'

import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { BatchActions } from '@/components/BatchActions'
import { ColumnControl } from '@/components/ColumnControl'
import {
  BatchDeleteConfirmDialog,
  DeleteConfirmDialog,
  useDeleteConfirmDialog,
} from '@/components/DeleteConfirmDialog'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import { DictLabel } from '@/components/DictLabel'
import { EmptyValue, RecordDetailDialog, type DetailField } from '@/components/RecordDetailDialog'
import { Pagination } from '@/components/Pagination'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import {
  SelectClearField,
  TextareaField,
  TextField,
} from '@/components/form'
import { formatDateTime } from '@/modules/commons/utils/date-utils'
import { usePermission } from '@/hooks/usePermission'
import { useSelection } from '@/hooks/useSelection'
import { useTableActions } from '@/hooks/useTableActions'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'

import {
  CRON_EXAMPLES,
  validateCronExpression,
} from '../cronValidation'
import {
  JOB_CONCURRENT,
  JOB_STATUS,
  MISFIRE_POLICY,
  useBatchDeleteJobInfos,
  useDeleteJobInfo,
  useChangeJobStatus,
  useJobInfoTableData,
  useRunJobNow,
  type JobInfo,
  type JobInfoCreateDto,
  type JobInfoPatchDto,
  type JobInfoUpdateDto,
  type JobStatusValue,
} from './jobInfo.data'

const DataTable = dynamic(
  () => import('@/components/DataTable').then((m) => m.DataTable),
  { ssr: false },
) as typeof DataTableComponent

export interface JobInfoListPanelProps {
  onEdit: (job: JobInfo) => void
  onDelete: (job: JobInfo) => void
}

const searchFields: SearchField[] = [
  {
    key: 'jobName',
    label: '任务名称',
    type: 'text',
    placeholder: '请输入任务名称',
  },
]

const defaultColumns: TableColumn[] = [
  { key: 'jobName', label: '任务名称', visible: true, width: '160px' },
  { key: 'jobGroup', label: '任务组', visible: true, width: '110px' },
  { key: 'invokeTarget', label: '调用目标', visible: true, width: '' },
  { key: 'cronExpression', label: 'Cron 表达式', visible: true, width: '150px' },
  { key: 'status', label: '状态', visible: true, width: '90px', dictCode: DICT.ENABLE_STATUS, dictMode: 'badge' },
  { key: 'misfirePolicy', label: '错误策略', visible: false, width: '110px' },
  { key: 'concurrent', label: '并发', visible: false, width: '90px' },
  { key: 'created', label: '创建时间', visible: true, width: '160px' },
]

export function JobInfoListPanel({
  onEdit,
  onDelete,
}: JobInfoListPanelProps) {
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useJobInfoTableData(queryParams)
  const data = queryResult?.data?.records ?? []
  const total = queryResult?.data?.totalRow ?? 0

  const { selectedIds, selectAll, selectOne, clearSelection, selectedCount } = useSelection(data)
  const deleteMutation = useDeleteJobInfo()
  const deleteDialog = useDeleteConfirmDialog<JobInfo>()
  const batchDeleteMutation = useBatchDeleteJobInfos()
  const statusMutation = useChangeJobStatus()
  const runMutation = useRunJobNow()
  const { hasPermission } = usePermission()

  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<JobInfo | null>(null)

  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  const handleParamsUpdate = (newParams: Record<string, unknown>) => {
    updateParams(newParams)
  }

  const handleStatusChange = async (record: JobInfo, status: JobStatusValue) => {
    try {
      await statusMutation.mutateAsync({ id: record.id, status })
      setDetailItem(null)
    } catch (error) {
      console.error('更新定时任务状态失败:', error)
    }
  }

  const handleRunNow = async (record: JobInfo) => {
    try {
      await runMutation.mutateAsync(record.id)
      setDetailItem(null)
    } catch (error) {
      console.error('立即执行定时任务失败:', error)
    }
  }

  const renderCell = (record: JobInfo, columnKey: string) => {
    switch (columnKey) {
      case 'jobName':
      case 'jobGroup':
      case 'invokeTarget':
      case 'jobParams':
      case 'cronExpression':
        return record[columnKey] || '-'
      case 'misfirePolicy':
      case 'concurrent':
        return record[columnKey as 'misfirePolicy' | 'concurrent'] ?? '-'
      case 'created':
      case 'updated':
        return record[columnKey] ? formatDateTime(record[columnKey]) : '-'
      default:
        return '-'
    }
  }

  const detailFields: DetailField<JobInfo>[] = [
    { label: '任务名称', key: 'jobName' },
    { label: '任务组名', key: 'jobGroup' },
    { label: '调用目标', key: 'invokeTarget', span: 2, mono: true },
    { label: '任务参数', key: 'jobParams', span: 2, mono: true },
    { label: 'Cron 表达式', key: 'cronExpression', mono: true },
    { label: '任务状态', key: 'status', render: (record) => <DictLabel dictCode={DICT.ENABLE_STATUS} value={record.status} useTagColor /> },
    { label: '错误策略', key: 'misfirePolicy' },
    { label: '并发执行', key: 'concurrent' },
    { label: '备注', key: 'remark', span: 2 },
    { label: '创建时间', key: 'created', render: (record) => record.created ? formatDateTime(record.created) : <EmptyValue /> },
    { label: '更新时间', key: 'updated', render: (record) => record.updated ? formatDateTime(record.updated) : <EmptyValue /> },
  ]

  const getActionProps = (record: JobInfo): ActionMenuProps<JobInfo> => ({
    record,
    onView: () => setDetailItem(record),
    onEdit: () => onEdit(record),
    onDelete: () => (onDelete ? onDelete(record) : deleteDialog.openDialog(record)),
    viewPermission: 'job:jobInfo:view',
    editPermission: 'job:jobInfo:update',
    deletePermission: 'job:jobInfo:delete',
    customActions: [
      {
        key: 'run',
        label: '立即执行',
        icon: <PlayCircle className="h-4 w-4" />,
        hidden: !hasPermission('job:jobInfo:update'),
        disabled: runMutation.isPending,
        onClick: () => {
          void handleRunNow(record)
        },
      },
      {
        key: 'toggle-status',
        label: record.status === JOB_STATUS.PAUSED ? '恢复任务' : '暂停任务',
        icon: record.status === JOB_STATUS.PAUSED
          ? <RotateCcw className="h-4 w-4" />
          : <PauseCircle className="h-4 w-4" />,
        hidden: !hasPermission('job:jobInfo:update'),
        disabled: statusMutation.isPending,
        onClick: () => {
          const next: JobStatusValue = record.status === JOB_STATUS.PAUSED
            ? JOB_STATUS.NORMAL
            : JOB_STATUS.PAUSED
          void handleStatusChange(record, next)
        },
      },
    ],
  })

  const confirmBatchDelete = async () => {
    await confirmBatchDeleteAction(selectedIds, batchDeleteMutation.mutateAsync, clearSelection)
  }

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
          defaultVisibleCount={3}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map((col) => ({
                key: col.key,
                label: col.label,
                visible: col.visible,
              }))}
              onColumnChange={(updated) => {
                setVisibleColumns((current) =>
                  current.map((col) => {
                    const next = updated.find((item) => item.key === col.key)
                    return next ? { ...col, visible: next.visible } : col
                  }),
                )
              }}
            />
          }
        />
      </div>

      <div>
        <DataTable
          data={data}
          columns={visibleColumns}
          loading={loading}
          error={error}
          selectedIds={selectedIds}
          onSelectAll={selectAll}
          onSelectOne={selectOne}
          getRowId={(record) => record.id}
          renderCell={renderCell}
          renderActions={(record) => <ActionMenu {...getActionProps(record)} />}
          onRowDoubleClick={(record) => {
            if (hasPermission('job:jobInfo:view')) setDetailItem(record)
          }}
          scrollMode="auto"
          footer={
            <Pagination
              current={Number(queryParams.pageNum) || 1}
              pageSize={Number(queryParams.pageSize) || 10}
              total={total}
              onPageChange={(pageNum) => handleParamsUpdate({ pageNum })}
              onPageSizeChange={(pageSize) => handleParamsUpdate({ pageNum: 1, pageSize })}
            />
          }
        />
      </div>

      <BatchActions
        selectedCount={selectedCount}
        onBatchDelete={() => handleBatchDeleteCheck(selectedIds)}
        onClearSelection={clearSelection}
        deletePermission="job:jobInfo:delete"
      />

      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={async () => {
          if (!deleteDialog.target) return
          await deleteMutation.mutateAsync(deleteDialog.target.id)
          deleteDialog.closeDialog()
        }}
        loading={deleteMutation.isPending}
        getRecordName={(item) => item.jobName || `ID: ${item.id}`}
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
        title="定时任务详情"
        record={detailItem}
        recordName={detailItem?.jobName}
        variant="descriptions"
        subtitle={detailItem ? `${detailItem.jobName} · ${detailItem.jobGroup}` : undefined}
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            任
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

const jobSchema = z.object({
  jobName: z.string().min(1, '任务名称不能为空').max(64, '任务名称长度不能超过 64 个字符'),
  jobGroup: z.string().min(1, '任务组名不能为空').max(64, '任务组名长度不能超过 64 个字符'),
  invokeTarget: z.string().min(1, '调用目标不能为空').max(256, '调用目标长度不能超过 256 个字符'),
  jobParams: z.string().max(500, '任务参数长度不能超过 500 个字符').optional(),
  cronExpression: z
    .string()
    .min(1, 'Cron 表达式不能为空')
    .max(255, 'Cron 表达式长度不能超过 255 个字符')
    .refine((value) => validateCronExpression(value) === null, {
      message: 'Cron 表达式格式非法，应为 Quartz 6/7 位：秒 分 时 日 月 周 [年]',
    }),
  misfirePolicy: z.union([z.literal(1), z.literal(2), z.literal(3)]).optional(),
  concurrent: z.union([z.literal(0), z.literal(1)]).optional(),
  status: z.union([z.literal(0), z.literal(1)]).optional(),
  remark: z.string().max(500, '备注长度不能超过 500 个字符').optional(),
})

type JobFormData = z.infer<typeof jobSchema>

export interface JobInfoFormProps {
  initialData?: JobInfo | null
  onSubmit: (data: JobInfoCreateDto | JobInfoUpdateDto | JobInfoPatchDto) => void
  onCancel?: () => void
  loading?: boolean
  /** 编辑态下仅修改状态时，使用局部更新接口，避免覆盖调度配置。 */
  patchMode?: boolean
}

export function JobInfoForm({
  initialData,
  onSubmit,
  onCancel,
  loading = false,
  patchMode = false,
}: JobInfoFormProps) {
  const form = useForm<JobFormData>({
    resolver: zodResolver(jobSchema),
    defaultValues: {
      jobName: initialData?.jobName ?? '',
      jobGroup: initialData?.jobGroup ?? 'DEFAULT',
      invokeTarget: initialData?.invokeTarget ?? '',
      jobParams: initialData?.jobParams ?? '',
      cronExpression: initialData?.cronExpression ?? '',
      misfirePolicy: initialData?.misfirePolicy ?? MISFIRE_POLICY.FIRE_NOW,
      concurrent: initialData?.concurrent ?? JOB_CONCURRENT.ALLOW,
      status: initialData?.status ?? JOB_STATUS.NORMAL,
      remark: initialData?.remark ?? '',
    },
  })

  const submit = (values: JobFormData) => {
    if (!initialData) {
      onSubmit(values as JobInfoCreateDto)
      return
    }
    if (patchMode) {
      onSubmit({ id: initialData.id, status: values.status } satisfies JobInfoPatchDto)
      return
    }
    onSubmit({ ...values, id: initialData.id } satisfies JobInfoUpdateDto)
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(submit)} className="space-y-4">
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-2">
          <TextField control={form.control} name="jobName" label="任务名称" required placeholder="请输入任务名称" disabled={loading} />
          <TextField control={form.control} name="jobGroup" label="任务组名" required placeholder="请输入任务组名" disabled={loading} />
          <TextField control={form.control} name="invokeTarget" label="调用目标" required placeholder="如 sysJobTest.task" disabled={loading} />
          <TextField
            control={form.control}
            name="cronExpression"
            label="Cron 表达式"
            required
            placeholder="如 0 0/5 * * * ?"
            description={`Quartz 6/7 位：秒 分 时 日 月 周 [年]；示例：${CRON_EXAMPLES[0]}`}
            disabled={loading}
          />
          <SelectClearField
            control={form.control}
            name="misfirePolicy"
            label="错误策略"
            options={[
              { label: '立即执行', value: MISFIRE_POLICY.FIRE_NOW },
              { label: '执行一次', value: MISFIRE_POLICY.FIRE_ONCE },
              { label: '放弃执行', value: MISFIRE_POLICY.DO_NOTHING },
            ]}
            disabled={loading}
          />
          <SelectClearField
            control={form.control}
            name="concurrent"
            label="并发执行"
            options={[
              { label: '允许并发', value: JOB_CONCURRENT.ALLOW },
              { label: '禁止并发', value: JOB_CONCURRENT.FORBID },
            ]}
            disabled={loading}
          />
          <SelectClearField
            control={form.control}
            name="status"
            label="任务状态"
            options={[
              { label: '正常', value: JOB_STATUS.NORMAL },
              { label: '暂停', value: JOB_STATUS.PAUSED },
            ]}
            disabled={loading}
          />
        </div>
        <TextareaField control={form.control} name="jobParams" label="任务参数" rows={2} placeholder="请输入任务参数" disabled={loading} />
        <TextareaField control={form.control} name="remark" label="备注" rows={2} placeholder="请输入备注" disabled={loading} />
        <div className="flex justify-end gap-2 pt-4 border-t border-border">
          {onCancel && (
            <Button type="button" variant="outline" onClick={onCancel} disabled={loading}>
              取消
            </Button>
          )}
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : initialData ? '更新' : '创建'}
          </Button>
        </div>
      </form>
    </Form>
  )
}
