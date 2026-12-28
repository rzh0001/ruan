'use client'

import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import dynamic from 'next/dynamic'
import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { BatchActions } from '@/components/BatchActions'
import { RecordDetailDialog, EmptyValue } from '@/components/RecordDetailDialog'
import { useSelection } from '@/hooks/useSelection'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { pmCodeLabel, pmCodeOptions, pmDateTime, pmDateTimeShort } from '@/modules/pm/pm.shared'
import { usePmProjectFilterSync } from '@/modules/pm/usePmProjectFilterSync'
import { projectApi } from '@/modules/pm/project/project.data'
import { taskApi } from '@/modules/pm/task/task.data'
import { useBadCaseList, type PmBadCaseVO } from './badCase.data'

const DataTable = dynamic(
  () => import('@/components/DataTable').then((m) => m.DataTable),
  { ssr: false },
) as typeof DataTableComponent

const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: false, width: '120px' },
  { key: 'projectId', label: '项目', visible: true, width: '140px' },
  { key: 'taskId', label: '关联任务', visible: true, width: '150px' },
  { key: 'content', label: '错误现象', visible: true },
  { key: 'lesson', label: '正确做法', visible: true },
  { key: 'source', label: '来源端', visible: true, width: '90px' },
  { key: 'category', label: '分类', visible: true, width: '110px' },
  { key: 'status', label: '处理状态', visible: true, width: '100px' },
  { key: 'actorType', label: '记录者', visible: false, width: '90px' },
  { key: 'created', label: '创建时间', visible: true, width: '170px' },
  { key: 'version', label: '版本', visible: false, width: '70px' },
]

interface BadCaseListPanelProps {
  onEdit: (item: PmBadCaseVO) => void
  onDelete: (item: PmBadCaseVO) => void
  onBatchDelete: (items: PmBadCaseVO[]) => void
  onDataLoaded?: (items: PmBadCaseVO[]) => void
}

export function BadCaseListPanel({
  onEdit,
  onDelete,
  onBatchDelete,
  onDataLoaded,
}: BadCaseListPanelProps) {
  const projectQuery = useQuery({
    queryKey: ['pm', 'project', 'options'],
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
  })
  const projects = useMemo(() => projectQuery.data?.data?.records ?? [], [projectQuery.data])
  const projectMap = useMemo(
    () => new Map(projects.map((item) => [item.id, `${item.key} · ${item.name}`])),
    [projects],
  )

  const searchFields: SearchField[] = useMemo(
    () => [
      {
        key: 'projectId',
        label: '所属项目',
        type: 'select',
        options: projects.map((item) => ({
          label: `${item.key} · ${item.name}`,
          value: item.id,
        })),
        placeholder: '请选择项目',
      },
      { key: 'source', label: '来源端', type: 'select', options: pmCodeOptions('badcaseSource') },
      { key: 'category', label: '分类', type: 'select', options: pmCodeOptions('badcaseCategory') },
      { key: 'status', label: '处理状态', type: 'select', options: pmCodeOptions('badcaseStatus') },
    ],
    [projects],
  )

  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  usePmProjectFilterSync(updateParams, queryParams.projectId as string | undefined)
  // 后端 GET /api/pm/bad-case 只接受这四个筛选参数
  const badCaseFilters = useMemo(() => ({
    projectId: queryParams.projectId as string | undefined,
    source: queryParams.source as string | undefined,
    category: queryParams.category as string | undefined,
    status: queryParams.status as string | undefined,
  }), [queryParams.projectId, queryParams.source, queryParams.category, queryParams.status])
  const { data, isLoading, error } = useBadCaseList(badCaseFilters)

  const allItems = useMemo<PmBadCaseVO[]>(() => data?.data ?? [], [data])
  const pageNum = Number(queryParams.pageNum) || 1
  const pageSize = Number(queryParams.pageSize) || 10
  const pageItems = useMemo(
    () => allItems.slice((pageNum - 1) * pageSize, pageNum * pageSize),
    [allItems, pageNum, pageSize],
  )

  // 关联任务 key 展示：按当前页涉及的项目分组批量拉取任务列表（每项目一次或数次分页请求），
  // 而不是逐条调用 /api/pm/task/{id} 造成 N+1 放大。
  const taskProjectIds = useMemo(
    () => Array.from(new Set(pageItems.map((item) => item.projectId).filter(Boolean))).sort(),
    [pageItems],
  )
  const taskQuery = useQuery({
    queryKey: ['pm', 'badCase', 'taskLabels', taskProjectIds],
    queryFn: async () => {
      const labelMap = new Map<string, string>()
      await Promise.all(
        taskProjectIds.map(async (projectId) => {
          const first = (await taskApi.page({ projectId, pageNum: 1, pageSize: 100 })).data
          const collect = (records: { id: string; key: string; title: string }[]) => {
            records.forEach((task) => labelMap.set(task.id, `${task.key} ${task.title}`))
          }
          collect(first.records)
          for (let page = 2; page <= first.totalPage; page++) {
            const next = (await taskApi.page({ projectId, pageNum: page, pageSize: 100 })).data
            collect(next.records)
          }
        }),
      )
      return labelMap
    },
    enabled: taskProjectIds.length > 0,
  })
  const taskMap = taskQuery.data ?? new Map<string, string>()

  useEffect(() => {
    onDataLoaded?.(allItems)
  }, [allItems, onDataLoaded])

  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const selection = useSelection(pageItems)
  const [detailOpen, setDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<PmBadCaseVO | null>(null)

  const handleParamsUpdate = (newParams: Record<string, unknown>) => {
    updateParams(newParams)
  }

  const cellRenderers: Record<string, (record: PmBadCaseVO) => ReactNode> = {
    projectId: (r) => projectMap.get(r.projectId) ?? r.projectId,
    taskId: (r) => taskMap.get(r.taskId) ?? r.taskId,
    content: (r) => <span className="line-clamp-2 whitespace-normal text-left">{r.content}</span>,
    lesson: (r) =>
      r.lesson ? <span className="line-clamp-2 whitespace-normal text-left">{r.lesson}</span> : <EmptyValue />,
    source: (r) => pmCodeLabel('badcaseSource', r.source),
    category: (r) => pmCodeLabel('badcaseCategory', r.category),
    status: (r) => pmCodeLabel('badcaseStatus', r.status),
    actorType: (r) => pmCodeLabel('actorType', r.actorType),
    created: (r) => pmDateTimeShort(r.created),
  }
  const renderCell = (record: PmBadCaseVO, key: string) =>
    cellRenderers[key]?.(record) ?? String((record as unknown as Record<string, unknown>)[key] ?? '—')

  return (
    <div className="h-full flex flex-col">
      <div className="mb-2 shrink-0">
        <SearchForm
          fields={searchFields}
          initialValues={queryParams as Record<string, string | number | undefined>}
          onSearch={handleParamsUpdate}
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

      <DataTable<PmBadCaseVO>
        data={pageItems}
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
          setDetailItem(item)
          setDetailOpen(true)
        }}
        footer={
          <Pagination
            current={pageNum}
            pageSize={pageSize}
            total={allItems.length}
            onPageChange={(next) => updateParams({ pageNum: next })}
            onPageSizeChange={(nextSize) => updateParams({ pageNum: 1, pageSize: nextSize })}
          />
        }
      />

      <BatchActions
        selectedCount={selection.selectedCount}
        onBatchDelete={() =>
          onBatchDelete(pageItems.filter((item) => selection.selectedIds.includes(item.id)))
        }
        onClearSelection={selection.clearSelection}
      />

      <RecordDetailDialog<PmBadCaseVO>
        open={detailOpen}
        onOpenChange={setDetailOpen}
        title="Bad Case 详情"
        record={detailItem}
        recordName={detailItem?.content.slice(0, 24)}
        variant="descriptions"
        fields={[
          { label: '所属项目', key: 'projectId', render: (r) => projectMap.get(r.projectId) ?? r.projectId },
          { label: '关联任务', key: 'taskId', render: (r) => taskMap.get(r.taskId) ?? r.taskId },
          { label: '错误现象', key: 'content', span: 2 },
          { label: '正确做法', key: 'lesson', span: 2 },
          { label: '来源端', key: 'source', render: (r) => pmCodeLabel('badcaseSource', r.source) },
          { label: '分类', key: 'category', render: (r) => pmCodeLabel('badcaseCategory', r.category) },
          { label: '处理状态', key: 'status', render: (r) => pmCodeLabel('badcaseStatus', r.status) },
          { label: '记录者', key: 'actorType', render: (r) => pmCodeLabel('actorType', r.actorType) },
          { label: '创建时间', key: 'created', render: (r) => pmDateTime(r.created) },
          { label: '版本', key: 'version' },
        ]}
      />
    </div>
  )
}
