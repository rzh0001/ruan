'use client'

import { useEffect, useMemo, useState, type ReactNode } from 'react'
import dynamic from 'next/dynamic'
import type { DataTable as DataTableComponent, TableColumn } from '@/components/DataTable'
import { SearchForm, type SearchField } from '@/components/SearchForm'
import { ColumnControl } from '@/components/ColumnControl'
import { Pagination } from '@/components/Pagination'
import { BatchActions } from '@/components/BatchActions'
import { EmptyValue } from '@/components/RecordDetailDialog'
import { useSelection } from '@/hooks/useSelection'
import { useUrlSearchParams } from '@/hooks/useUrlSearchParams'
import { pmDateTimeShort } from '@/modules/pm/pm.shared'
import { useProjectTableData, type PmProjectVO } from './project.data'

const DataTable = dynamic(
  () => import('@/components/DataTable').then((m) => m.DataTable),
  { ssr: false },
) as typeof DataTableComponent

const defaultColumns: TableColumn[] = [
  { key: 'id', label: 'ID', visible: false, width: '120px' },
  { key: 'name', label: '项目', visible: true, width: '180px' },
  { key: 'key', label: 'KEY', visible: true, width: '110px' },
  { key: 'memberCount', label: '成员', visible: true, width: '80px' },
  { key: 'taskCount', label: '任务', visible: true, width: '80px' },
  { key: 'description', label: '描述', visible: true },
  { key: 'repoUrl', label: '仓库地址', visible: false, width: '180px' },
  { key: 'baseBranch', label: '基线分支', visible: false, width: '110px' },
  { key: 'created', label: '创建时间', visible: false, width: '170px' },
  { key: 'updated', label: '更新时间', visible: false, width: '170px' },
  { key: 'version', label: '版本', visible: false, width: '70px' },
]

const searchFields: SearchField[] = [
  { key: 'keyword', label: '关键字', type: 'text', placeholder: '项目名称或 KEY' },
]

interface ProjectListPanelProps {
  onView: (item: PmProjectVO) => void
  onEdit: (item: PmProjectVO) => void
  onDelete: (item: PmProjectVO) => void
  onBatchDelete: (items: PmProjectVO[]) => void
  onDataLoaded?: (items: PmProjectVO[]) => void
}

export function ProjectListPanel({
  onView,
  onEdit,
  onDelete,
  onBatchDelete,
  onDataLoaded,
}: ProjectListPanelProps) {
  const { params: queryParams, updateParams } = useUrlSearchParams(searchFields)
  const { data, isLoading, error } = useProjectTableData({
    keyword: queryParams.keyword as string | undefined,
    pageNum: Number(queryParams.pageNum) || 1,
    pageSize: Number(queryParams.pageSize) || 10,
  })

  const items = useMemo(() => data?.data?.records ?? [], [data])
  const total = data?.data?.totalRow ?? 0
  const pageNum = Number(queryParams.pageNum) || 1
  const pageSize = Number(queryParams.pageSize) || 10

  useEffect(() => {
    onDataLoaded?.(items)
  }, [items, onDataLoaded])

  const [visibleColumns, setVisibleColumns] = useState(defaultColumns)
  const selection = useSelection(items)

  const cellRenderers: Record<string, (record: PmProjectVO) => ReactNode> = {
    key: (r) => <span className="font-mono text-[11px] text-muted-foreground">{r.key}</span>,
    name: (r) => <span className="font-semibold text-foreground">{r.name}</span>,
    memberCount: (r) => r.memberCount ?? 0,
    taskCount: (r) => r.taskCount ?? 0,
    description: (r) => r.description ? (
      <span className="line-clamp-1 whitespace-normal text-left">{r.description}</span>
    ) : <EmptyValue />,
    repoUrl: (r) => r.repoUrl || <EmptyValue />,
    baseBranch: (r) => r.baseBranch || <EmptyValue />,
    created: (r) => pmDateTimeShort(r.created),
    updated: (r) => pmDateTimeShort(r.updated),
  }
  const renderCell = (record: PmProjectVO, key: string) =>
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

      <DataTable<PmProjectVO>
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
          <div className="flex justify-end gap-1 whitespace-nowrap">
            <button
              type="button"
              className="text-xs text-primary hover:underline"
              onClick={() => onView(item)}
            >
              进入工作区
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
        onRowDoubleClick={onView}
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
