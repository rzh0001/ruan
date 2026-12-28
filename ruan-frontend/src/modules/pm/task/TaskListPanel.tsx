'use client'

import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import dynamic from 'next/dynamic'
import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { BatchActions } from '@/components/BatchActions'
import { EmptyValue } from '@/components/RecordDetailDialog'
import { useSelection } from '@/hooks/useSelection'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { pmCodeLabel, pmCodeOptions, pmDateTimeShort } from '@/modules/pm/pm.shared'
import { usePmProjectFilterSync } from '@/modules/pm/usePmProjectFilterSync'
import { projectApi, type PmTaskStateVO } from '@/modules/pm/project/project.data'
import { PmStateChip } from '@/modules/pm/StateChip'
import { useTaskTableData, type PmTaskVO } from './task.data'

const DataTable = dynamic(
  () => import('@/components/DataTable').then((m) => m.DataTable),
  { ssr: false },
) as typeof DataTableComponent

const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: false, width: '120px' },
  { key: 'key', label: '编号', visible: true, width: '110px' },
  { key: 'title', label: '标题', visible: true },
  { key: 'type', label: '类型', visible: true, width: '100px' },
  { key: 'status', label: '状态', visible: true, width: '110px' },
  { key: 'priority', label: '优先级', visible: true, width: '90px' },
  { key: 'projectId', label: '所属项目', visible: true, width: '140px' },
  { key: 'assigneeId', label: '执行人', visible: true, width: '140px' },
  { key: 'planId', label: '计划', visible: false, width: '140px' },
  { key: 'estimate', label: '估点', visible: false, width: '80px' },
  { key: 'updated', label: '更新时间', visible: true, width: '170px' },
  { key: 'version', label: '版本', visible: false, width: '70px' },
]

interface TaskListPanelProps {
  onView: (item: PmTaskVO) => void
  onEdit: (item: PmTaskVO) => void
  onDelete: (item: PmTaskVO) => void
  onBatchDelete: (items: PmTaskVO[]) => void
  onDataLoaded?: (items: PmTaskVO[]) => void
}

export function TaskListPanel({
  onView,
  onEdit,
  onDelete,
  onBatchDelete,
  onDataLoaded,
}: TaskListPanelProps) {
  const projectQuery = useQuery({
    queryKey: ['pm', 'project', 'options'],
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
  })
  const projects = useMemo(() => projectQuery.data?.data?.records ?? [], [projectQuery.data])
  const projectMap = useMemo(
    () => new Map(projects.map((item) => [item.id, `${item.key} · ${item.name}`])),
    [projects],
  )

  const { params: queryParams, updateParams } = useUrlSearchParams([
    { key: 'projectId', label: '所属项目', type: 'select' },
    { key: 'status', label: '状态', type: 'text' },
    { key: 'type', label: '类型', type: 'select' },
    { key: 'keyword', label: '关键字', type: 'text' },
  ])
  usePmProjectFilterSync(updateParams, queryParams.projectId as string | undefined)
  const selectedProjectId = queryParams.projectId as string | undefined

  const planQuery = useQuery({
    queryKey: ['pm', 'project', 'plans', selectedProjectId],
    queryFn: () => projectApi.listPlans(selectedProjectId as string),
    enabled: Boolean(selectedProjectId),
  })

  const searchFields: SearchField[] = useMemo(
    () => [
      {
        key: 'projectId',
        label: '所属项目',
        type: 'select',
        options: projects.map((item) => ({ label: `${item.key} · ${item.name}`, value: item.id })),
        placeholder: '全部可见项目',
      },
      selectedProjectId
        ? { key: 'status', label: '状态', type: 'select' }
        : { key: 'status', label: '状态 code', type: 'text', placeholder: '如 developing' },
      { key: 'type', label: '类型', type: 'select', options: pmCodeOptions('taskType') },
      { key: 'keyword', label: '关键字', type: 'text', placeholder: '标题或描述' },
      { key: 'assigneeId', label: '执行人ID', type: 'text', placeholder: '账户 UUID' },
      {
        key: 'planId',
        label: '所属计划',
        type: 'select',
        options: (planQuery.data?.data ?? []).map((p) => ({ label: p.name, value: p.id })),
      },
    ],
    [projects, selectedProjectId, planQuery.data],
  )

  const taskFilters = useMemo(() => ({
    projectId: queryParams.projectId as string | undefined,
    status: queryParams.status as string | undefined,
    type: queryParams.type as string | undefined,
    keyword: queryParams.keyword as string | undefined,
    assigneeId: queryParams.assigneeId as string | undefined,
    planId: queryParams.planId as string | undefined,
    pageNum: Number(queryParams.pageNum) || 1,
    pageSize: Number(queryParams.pageSize) || 10,
  }), [queryParams])
  const { data, isLoading, error } = useTaskTableData(taskFilters)

  const items = useMemo<PmTaskVO[]>(() => data?.data?.records ?? [], [data])
  const total = data?.data?.totalRow ?? 0
  const pageNum = Number(queryParams.pageNum) || 1
  const pageSize = Number(queryParams.pageSize) || 10

  // 任务状态名称/颜色始终来自后端生效状态集合（按当前页涉及的项目加载）
  const stateProjectIds = useMemo(
    () =>
      Array.from(
        new Set([
          ...(selectedProjectId ? [selectedProjectId] : []),
          ...items.map((item) => item.projectId),
        ]),
      ).sort(),
    [selectedProjectId, items],
  )
  const statusQuery = useQuery({
    queryKey: ['pm', 'project', 'statusesByProjects', stateProjectIds],
    queryFn: async () => {
      const lists = await Promise.all(
        stateProjectIds.map((id) => projectApi.listStatuses(id).then((res) => res.data)),
      )
      return lists.flat() as PmTaskStateVO[]
    },
    enabled: stateProjectIds.length > 0,
  })
  const states = useMemo(() => statusQuery.data ?? [], [statusQuery.data])

  useEffect(() => {
    onDataLoaded?.(items)
  }, [items, onDataLoaded])

  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const selection = useSelection(items)

  const cellRenderers: Record<string, (record: PmTaskVO) => ReactNode> = {
    key: (r) => r.key,
    title: (r) => r.title,
    type: (r) => pmCodeLabel('taskType', r.type),
    status: (r) => <PmStateChip code={r.status} states={states} projectId={r.projectId} />,
    priority: (r) => pmCodeLabel('priority', r.priority),
    projectId: (r) => projectMap.get(r.projectId) ?? r.projectId,
    assigneeId: (r) => r.assigneeId || <EmptyValue />,
    planId: (r) => r.planId || <EmptyValue />,
    estimate: (r) => r.estimate ?? <EmptyValue />,
    updated: (r) => pmDateTimeShort(r.updated),
  }
  const renderCell = (record: PmTaskVO, key: string) =>
    cellRenderers[key]?.(record) ??
    String((record as unknown as Record<string, unknown>)[key] ?? '—')

  return (
    <div className="h-full flex flex-col">
      <div className="mb-2 shrink-0">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={(values) => updateParams({ ...values, pageNum: 1 })}
          onReset={() => updateParams({ pageNum: 1, pageSize })}
          loading={isLoading}
          extraButtons={
            <ColumnControl
              columns={visibleColumns.map((col) => ({
                key: col.key,
                label: col.label,
                visible: col.visible,
              }))}
              onColumnChange={(updated) =>
                setVisibleColumns((cols) =>
                  cols.map((col) => ({
                    ...col,
                    visible: updated.find((c) => c.key === col.key)?.visible ?? col.visible,
                  })),
                )
              }
            />
          }
        />
      </div>

      <DataTable<PmTaskVO>
        data={items}
        columns={visibleColumns}
        loading={isLoading}
        error={error instanceof Error ? error : null}
        selectedIds={selection.selectedIds}
        onSelectAll={selection.selectAll}
        onSelectOne={selection.selectOne}
        getRowId={(item) => item.id}
        renderCell={renderCell}
        renderActions={(item) => (
          <div className="flex justify-end gap-1">
            <button
              type="button"
              className="text-xs text-primary hover:underline"
              onClick={() => onView(item)}
            >
              详情
            </button>
            <button
              type="button"
              className="text-xs text-primary hover:underline"
              onClick={() => onEdit(item)}
            >
              编辑
            </button>
            <button
              type="button"
              className="text-xs text-destructive hover:underline"
              onClick={() => onDelete(item)}
            >
              删除
            </button>
          </div>
        )}
        onRowDoubleClick={(item) => {
          onView(item)
        }}
        footer={
          <Pagination
            current={pageNum}
            pageSize={pageSize}
            total={total}
            onPageChange={(next) => updateParams({ pageNum: next })}
            onPageSizeChange={(nextSize) => updateParams({ pageNum: 1, pageSize: nextSize })}
          />
        }
      />

      <BatchActions
        selectedCount={selection.selectedCount}
        onBatchDelete={() =>
          onBatchDelete(items.filter((item) => selection.selectedIds.includes(item.id)))
        }
        onClearSelection={selection.clearSelection}
      />
    </div>
  )
}
