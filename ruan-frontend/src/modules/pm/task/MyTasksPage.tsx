'use client'

import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { useAuthStore } from '@/stores/auth'
import { usePmProjectStore } from '@/stores/pmProject'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmStatusGlyph } from '@/modules/pm/PmStatusGlyph'
import { PmViewHead } from '@/modules/pm/PmViewHead'
import {
  pmCodeLabel,
  pmPriorityGlyph,
  pmTimeCompact,
} from '@/modules/pm/pm.shared'
import { TaskDetailDialog } from '@/modules/pm/task/TaskDetailDialog'
import { TaskForm } from '@/modules/pm/task/TaskForm'
import {
  taskApi,
  useCreateTask,
  type PmTaskCreateDto,
  type PmTaskVO,
} from '@/modules/pm/task/task.data'

const CATEGORY_RANK: Record<string, number> = { todo: 0, active: 1, done: 2 }

interface TaskGroup {
  code: string
  name: string
  color?: string | null
  category?: string | null
  items: PmTaskVO[]
}

/** 我的任务：跨项目展示当前账户被指派的任务，按状态分组 */
export function MyTasksPage() {
  const userId = useAuthStore((state) => state.user?.id)
  const currentProjectId = usePmProjectStore((state) => state.currentProjectId)
  const createMutation = useCreateTask()

  const tasksQuery = useQuery({
    queryKey: ['pm', 'task', 'my', userId],
    queryFn: () => taskApi.page({ assigneeId: userId as string, pageNum: 1, pageSize: 100 }),
    enabled: Boolean(userId),
  })
  const tasks = useMemo(() => tasksQuery.data?.data?.records ?? [], [tasksQuery.data])
  const totalRow = tasksQuery.data?.data?.totalRow ?? 0

  const [statusFilter, setStatusFilter] = useState('')
  const [detailTask, setDetailTask] = useState<PmTaskVO | null>(null)
  const [createOpen, setCreateOpen] = useState(false)

  const groups = useMemo<TaskGroup[]>(() => {
    const map = new Map<string, TaskGroup>()
    tasks.forEach((task) => {
      const existing = map.get(task.status)
      if (existing) {
        existing.items.push(task)
        return
      }
      map.set(task.status, {
        code: task.status,
        name: task.statusName || task.status,
        color: task.statusColor,
        category: task.statusCategory,
        items: [task],
      })
    })
    return Array.from(map.values())
      .filter((group) => !statusFilter || group.code === statusFilter)
      .sort((a, b) => {
        const rankDiff =
          (CATEGORY_RANK[a.category ?? ''] ?? 9) - (CATEGORY_RANK[b.category ?? ''] ?? 9)
        return rankDiff !== 0 ? rankDiff : a.name.localeCompare(b.name, 'zh-CN')
      })
  }, [tasks, statusFilter])

  const statusOptions = useMemo(() => {
    const seen = new Map<string, string>()
    tasks.forEach((task) => {
      if (!seen.has(task.status)) seen.set(task.status, task.statusName || task.status)
    })
    return Array.from(seen.entries()).map(([value, label]) => ({ value, label }))
  }, [tasks])

  const visibleCount = groups.reduce((sum, group) => sum + group.items.length, 0)

  return (
    <div className="flex h-full flex-col">
      <PmViewHead
        title="我的任务"
        subtitle={`指派给我 · ${visibleCount} 条`}
        actions={
          <Button size="sm" onClick={() => setCreateOpen(true)}>
            <Plus className="h-3.5 w-3.5" />
            新建任务
          </Button>
        }
      />

      <div className="flex flex-wrap items-center gap-1.5 px-5 pb-2.5">
        <select
          aria-label="状态筛选"
          className="h-6 rounded-(--radius-ui-input) border border-border bg-background px-2 text-[11.5px] text-foreground"
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value)}
        >
          <option value="">状态：全部</option>
          {statusOptions.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto">
        {!userId && (
          <p className="px-5 text-sm text-muted-foreground">未获取到当前登录账户</p>
        )}
        {tasksQuery.isLoading && (
          <p className="px-5 text-sm text-muted-foreground">加载我的任务中...</p>
        )}
        {tasksQuery.error && (
          <p className="px-5 text-sm text-destructive">
            {tasksQuery.error instanceof Error ? tasksQuery.error.message : '我的任务加载失败'}
          </p>
        )}
        {!tasksQuery.isLoading && groups.length === 0 && (
          <p className="px-5 text-sm text-muted-foreground">暂无指派给我的任务</p>
        )}
        {groups.map((group) => (
          <section key={group.code}>
            <div className="flex items-center gap-1.5 border-y border-border bg-muted/20 px-5 py-1.5 text-[11.5px] font-semibold text-foreground">
              <PmStatusGlyph color={group.color} category={group.category} />
              <span>{group.name}</span>
              <span className="font-normal text-muted-foreground">{group.items.length}</span>
            </div>
            {group.items.map((task) => (
              <button
                key={task.id}
                type="button"
                onClick={() => setDetailTask(task)}
                className="flex min-h-[33px] w-full items-center gap-2 border-b border-border px-5 py-1.5 text-left transition-colors hover:bg-muted/40"
              >
                <PmStatusGlyph color={task.statusColor} category={task.statusCategory} />
                <span className="whitespace-nowrap font-mono text-[11px] text-muted-foreground">
                  {task.key}
                </span>
                <span className="min-w-0 flex-1 truncate text-xs text-foreground">
                  {task.title}
                </span>
                <span className="whitespace-nowrap rounded border border-border px-1.5 py-px text-[10px] text-muted-foreground">
                  {pmCodeLabel('taskType', task.type)}
                </span>
                <span
                  className="w-9 text-center text-[11px] text-muted-foreground"
                  title={`优先级：${pmCodeLabel('priority', task.priority)}`}
                >
                  {pmPriorityGlyph(task.priority)}
                </span>
                <span className="w-9 text-right text-[10.5px] tabular-nums text-muted-foreground">
                  {task.standardsTotal !== undefined && task.standardsTotal !== null
                    ? `${task.standardsPassed ?? 0}/${task.standardsTotal}`
                    : '—'}
                </span>
                <PmAvatar
                  name={task.assigneeName || task.assigneeId || '?'}
                  seed={task.assigneeId}
                  size={18}
                />
                <span className="w-[66px] text-right text-[10.5px] text-muted-foreground">
                  {pmTimeCompact(task.updated ?? task.created)}
                </span>
              </button>
            ))}
          </section>
        ))}
        {totalRow > tasks.length && (
          <p className="px-5 py-2 text-xs text-muted-foreground">
            共 {totalRow} 条任务，当前仅展示前 {tasks.length} 条
          </p>
        )}
      </div>

      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>创建任务</DialogTitle>
            <DialogDescription>选择所属项目并填写任务属性，提交后由后端校验项目权限。</DialogDescription>
          </DialogHeader>
          <TaskForm
            defaultProjectId={currentProjectId ?? undefined}
            onSubmit={async (data) => {
              await createMutation.mutateAsync(data as PmTaskCreateDto)
              setCreateOpen(false)
            }}
            onCancel={() => setCreateOpen(false)}
            loading={createMutation.isPending}
          />
        </DialogContent>
      </Dialog>

      <TaskDetailDialog
        open={Boolean(detailTask)}
        onOpenChange={(open) => !open && setDetailTask(null)}
        record={detailTask}
      />
    </div>
  )
}
