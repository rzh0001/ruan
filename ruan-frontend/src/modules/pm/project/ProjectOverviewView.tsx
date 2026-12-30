'use client'

import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'

import { PmStatusGlyph } from '@/modules/pm/PmStatusGlyph'
import { pmCodeLabel, pmTimeCompact } from '@/modules/pm/pm.shared'
import { TaskDetailDialog } from '@/modules/pm/task/TaskDetailDialog'
import { taskApi, type PmTaskVO } from '@/modules/pm/task/task.data'
import { useProjectDetail, useProjectOverview } from './project.data'

function StatCard({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-(--radius-ui-btn) border border-border px-2.5 py-2.5">
      <div className="text-[10.5px] text-muted-foreground">{label}</div>
      <div className="mt-0.5 text-lg font-bold tabular-nums text-foreground">{value}</div>
    </div>
  )
}

/** 项目工作区 · 概览：统计卡片 + 近 7 天完成趋势 + 近期任务 */
export function ProjectOverviewView({ projectId }: { projectId: string }) {
  const projectQuery = useProjectDetail(projectId)
  const overviewQuery = useProjectOverview(projectId)
  const recentTasksQuery = useQuery({
    queryKey: ['pm', 'task', 'recent', projectId],
    queryFn: () => taskApi.page({ projectId, pageNum: 1, pageSize: 2 }),
  })
  const [detailTask, setDetailTask] = useState<PmTaskVO | null>(null)

  const project = projectQuery.data?.data
  const overview = overviewQuery.data?.data
  const recentTasks = useMemo(
    () => recentTasksQuery.data?.data?.records ?? [],
    [recentTasksQuery.data],
  )

  const trendMax = useMemo(() => {
    const counts = overview?.completedTrend.map((point) => point.count) ?? []
    return Math.max(1, ...counts)
  }, [overview])

  if (projectQuery.isLoading || overviewQuery.isLoading) {
    return <div className="px-4 py-2 text-sm text-muted-foreground">加载项目概览中...</div>
  }
  if (projectQuery.error || overviewQuery.error) {
    const error = projectQuery.error ?? overviewQuery.error
    return (
      <div className="px-4 py-2 text-sm text-destructive">
        {error instanceof Error ? error.message : '项目概览加载失败'}
      </div>
    )
  }
  if (!project || !overview) {
    return <div className="px-4 py-2 text-sm text-muted-foreground">暂无项目数据</div>
  }

  return (
    <div className="px-4 py-2">
      <h3 className="m-0 text-[19px] font-bold text-foreground">{project.name}</h3>
      <p className="mb-2 text-xs text-muted-foreground">
        {project.description || '暂无项目描述'}
        {` · ${project.memberCount ?? 0} 个成员协作`}
      </p>

      <div className="mb-2 grid grid-cols-2 gap-2 lg:grid-cols-4">
        <StatCard label="任务总数" value={overview.taskTotal} />
        <StatCard label="进行中" value={overview.inProgress} />
        <StatCard label="待验收" value={overview.pendingVerify} />
        <StatCard label="Bad Cases" value={overview.badCaseOpen} />
      </div>

      <div className="mb-2 text-[11px] font-semibold text-muted-foreground">近 7 天完成趋势</div>
      <div className="flex h-[74px] items-end gap-1.5 rounded-(--radius-ui-btn) border border-border p-2">
        {overview.completedTrend.map((point) => {
          const height = point.count > 0 ? Math.max(8, Math.round((point.count / trendMax) * 100)) : 4
          return (
            <div
              key={point.date}
              className="flex-1 rounded-t-[3px] border border-primary bg-primary/10"
              style={{ height: `${height}%` }}
              title={`${point.date} 完成 ${point.count}`}
            />
          )
        })}
        {overview.completedTrend.length === 0 && (
          <span className="text-xs text-muted-foreground">暂无完成记录</span>
        )}
      </div>
      {overview.completedTrend.length > 0 && (
        <div className="mt-1 flex gap-1.5">
          {overview.completedTrend.map((point) => (
            <span
              key={point.date}
              className="flex-1 text-center text-[10px] tabular-nums text-muted-foreground"
            >
              {point.date.slice(5)}
            </span>
          ))}
        </div>
      )}

      <div className="mb-2 mt-2 text-[11px] font-semibold text-muted-foreground">近期任务</div>
      <div>
        {recentTasks.map((task) => (
          <button
            key={task.id}
            type="button"
            onClick={() => setDetailTask(task)}
            className="flex w-full items-center gap-2 border-b border-border px-0 py-1.5 text-left transition-colors hover:bg-muted/40"
          >
            <PmStatusGlyph color={task.statusColor} category={task.statusCategory} />
            <span className="whitespace-nowrap font-mono text-[11px] text-muted-foreground">
              {task.key}
            </span>
            <span className="min-w-0 flex-1 truncate text-xs text-foreground">{task.title}</span>
            <span className="whitespace-nowrap rounded-(--radius-ui-xs) border border-border px-1.5 py-px text-[10px] text-muted-foreground">
              {pmCodeLabel('taskType', task.type)}
            </span>
            <span className="w-[72px] whitespace-nowrap text-right text-[10.5px] text-muted-foreground">
              {pmTimeCompact(task.updated ?? task.created)}
            </span>
          </button>
        ))}
        {!recentTasksQuery.isLoading && recentTasks.length === 0 && (
          <p className="text-xs text-muted-foreground">暂无任务</p>
        )}
      </div>

      <TaskDetailDialog
        open={Boolean(detailTask)}
        onOpenChange={(open) => !open && setDetailTask(null)}
        record={detailTask}
      />
    </div>
  )
}
