'use client'

import { useState } from 'react'
import dynamic from 'next/dynamic'
import { AlertCircle } from 'lucide-react'

import { DictLabel } from '@/components/DictLabel'
import { DICT } from '@/lib/dictCodes'

import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { BatchActions } from '@/components/BatchActions'
import { BatchDeleteConfirmDialog, useDeleteConfirmDialog, DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { ColumnControl } from '@/components/ColumnControl'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import { EmptyValue, RecordDetailDialog, type DetailField } from '@/components/RecordDetailDialog'
import { Pagination } from '@/components/Pagination'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { usePermission } from '@/hooks/usePermission'
import { useSelection } from '@/hooks/useSelection'
import { useTableActions } from '@/hooks/useTableActions'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { formatDateTime } from '@/modules/commons/utils/date-utils'
import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'

import {
  jobLogApi,
  useJobLogTableData,
  useBatchDeleteJobLogs,
  type JobLog,
  type JobLogQueryDto,
} from './jobLog.data'

const DataTable = dynamic(
  () => import('@/components/DataTable').then((m) => m.DataTable),
  { ssr: false },
) as typeof DataTableComponent

const searchFields: SearchField[] = [
  { key: 'jobName', label: '任务名称', type: 'text', placeholder: '请输入任务名称' },
]

const defaultColumns: TableColumn[] = [
  { key: 'jobName', label: '任务名称', visible: true, width: '180px' },
  { key: 'jobGroup', label: '任务组名', visible: true, width: '140px' },
  { key: 'invokeTarget', label: '调用目标', visible: true, width: '220px' },
  { key: 'jobMessage', label: '日志信息', visible: true, width: '' },
  { key: 'status', label: '执行状态', visible: true, width: '100px', dictCode: DICT.YES_NO, dictMode: 'badge' },
  { key: 'costTime', label: '耗时(ms)', visible: true, width: '110px' },
  { key: 'startTime', label: '开始时间', visible: true, width: '160px' },
  { key: 'stopTime', label: '结束时间', visible: false, width: '160px' },
  { key: 'created', label: '创建时间', visible: false, width: '160px' },
]

export interface JobLogListPanelProps {
  onDelete?: (log: JobLog) => void
}

export function JobLogListPanel({ onDelete }: JobLogListPanelProps) {
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  const {
    data: queryResult,
    isLoading: loading,
    error,
  } = useJobLogTableData(queryParams as JobLogQueryDto)
  const data = queryResult?.data?.records ?? []
  const total = queryResult?.data?.totalRow ?? 0

  const { selectedIds, selectAll, selectOne, clearSelection, selectedCount } = useSelection(data)
  const { hasPermission } = usePermission()
  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const [detailItem, setDetailItem] = useState<JobLog | null>(null)
  const deleteDialog = useDeleteConfirmDialog<JobLog>()
  const batchDeleteMutation = useBatchDeleteJobLogs()

  const {
    batchDeleteDialogOpen,
    setBatchDeleteDialogOpen,
    handleBatchDelete: handleBatchDeleteCheck,
    confirmBatchDelete: confirmBatchDeleteAction,
  } = useTableActions()

  const handleParamsUpdate = (newParams: Record<string, unknown>) => updateParams(newParams)

  const renderCell = (record: JobLog, key: string) => {
    switch (key) {
      case 'costTime':
        return record.costTime == null ? '-' : `${record.costTime} ms`
      case 'startTime':
      case 'stopTime':
      case 'created':
        return record[key] ? formatDateTime(record[key]) : '-'
      default:
        return record[key as keyof JobLog] || '-'
    }
  }

  const detailFields: DetailField<JobLog>[] = [
    { label: '任务名称', key: 'jobName' },
    { label: '任务组名', key: 'jobGroup' },
    { label: '调用目标', key: 'invokeTarget', span: 2, mono: true },
    { label: '任务参数', key: 'jobParams', span: 2, mono: true },
    { label: '日志信息', key: 'jobMessage', span: 2 },
    { label: '执行状态', key: 'status', render: (record) => <DictLabel dictCode={DICT.YES_NO} value={record.status} useTagColor /> },
    { label: '开始时间', key: 'startTime', render: (record) => record.startTime ? formatDateTime(record.startTime) : <EmptyValue /> },
    { label: '结束时间', key: 'stopTime', render: (record) => record.stopTime ? formatDateTime(record.stopTime) : <EmptyValue /> },
    { label: '耗时', key: 'costTime', render: (record) => record.costTime == null ? <EmptyValue /> : `${record.costTime} ms` },
    {
      label: '异常信息',
      key: 'exceptionInfo',
      span: 2,
      render: (record) =>
        record.exceptionInfo ? (
          <div className="flex items-start gap-2 rounded-(--radius-ui-input) bg-destructive/5 p-3 text-sm text-destructive">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <pre className="whitespace-pre-wrap break-all font-mono text-xs">{record.exceptionInfo}</pre>
          </div>
        ) : (
          <EmptyValue />
        ),
    },
  ]

  const getActionProps = (record: JobLog): ActionMenuProps<JobLog> => ({
    record,
    onView: () => setDetailItem(record),
    onDelete: () => (onDelete ? onDelete(record) : deleteDialog.openDialog(record)),
    viewPermission: 'job:jobLog:view',
    deletePermission: 'job:jobLog:delete',
  })

  const confirmDelete = async () => {
    if (!deleteDialog.target) return
    await jobLogApi.delete(deleteDialog.target.id)
    deleteDialog.closeDialog()
  }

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
          onReset={() => handleParamsUpdate({ pageNum: 1, pageSize: Number(queryParams.pageSize) || 10 })}
          defaultVisibleCount={3}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map((col) => ({ key: col.key, label: col.label, visible: col.visible }))}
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
            if (hasPermission('job:jobLog:view')) setDetailItem(record)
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
        deletePermission="job:jobLog:delete"
      />

      <BatchDeleteConfirmDialog
        open={batchDeleteDialogOpen}
        onOpenChange={setBatchDeleteDialogOpen}
        selectedCount={selectedCount}
        onConfirm={confirmBatchDelete}
        loading={batchDeleteMutation.isPending}
      />

      <DeleteConfirmDialog
        open={deleteDialog.open}
        onOpenChange={deleteDialog.setOpen}
        target={deleteDialog.target}
        onConfirm={confirmDelete}
        loading={false}
        getRecordName={(item) => `${item.jobName} · ${item.startTime ?? item.id}`}
      />

      <RecordDetailDialog
        open={detailItem !== null}
        onOpenChange={(open) => {
          if (!open) setDetailItem(null)
        }}
        title="任务日志详情"
        record={detailItem}
        recordName={detailItem?.jobName}
        variant="descriptions"
        subtitle={detailItem ? `${detailItem.jobName} · ${detailItem.startTime ?? ''}` : undefined}
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            志
          </div>
        }
        fields={detailFields}
        footer={
          detailItem ? (
            <DetailActionButtons {...getActionProps(detailItem)} onBeforeAction={() => setDetailItem(null)} />
          ) : null
        }
      />
    </div>
  )
}
