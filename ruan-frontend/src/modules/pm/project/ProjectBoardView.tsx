'use client'

import { useMemo, useState } from 'react'
import Link from 'next/link'
import { useQuery } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight, Plus, RefreshCw } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmPriorityLabel } from '@/modules/pm/PmPriorityLabel'
import { PmSelect } from '@/modules/pm/PmSelect'
import { PmStatusGlyph } from '@/modules/pm/PmStatusGlyph'
import { PmViewHead } from '@/modules/pm/PmViewHead'
import { pmCodeOptions, pmTimeCompact } from '@/modules/pm/pm.shared'
import { TaskForm } from '@/modules/pm/task/TaskForm'
import {
  taskApi,
  useChangeTaskStatus,
  useCreateTask,
  type PmTaskCreateDto,
  type PmTaskVO,
} from '@/modules/pm/task/task.data'
import {
  useProjectDetail,
  useProjectPlans,
  useProjectStatuses,
  type PmTaskStateVO,
} from './project.data'

const PAGE_SIZE = 100

const TYPE_GLYPH: Record<string, string> = {
  bug: 'B',
  task: 'T',
  story: 'S',
  epic: 'E',
  subtask: 'S',
}

const TYPE_COLOR: Record<string, string> = {
  bug: '#d94848',
  story: '#2da872',
  epic: '#8b5cf6',
}

function BoardCard({
  task,
  planName,
  onDragStart,
}: {
  task: PmTaskVO
  planName?: string
  onDragStart: (task: PmTaskVO) => void
}) {
  return (
    <Link
      href={`/pm/task/${task.id}`}
      draggable
      onDragStart={(event) => {
        event.dataTransfer.setData('text/plain', task.id)
        event.dataTransfer.effectAllowed = 'move'
        onDragStart(task)
      }}
      className="block rounded-(--radius-ui-btn) border border-border bg-background p-2.5 shadow-xs transition-colors hover:border-primary/40 hover:bg-muted/20"
    >
      <div className="flex items-center gap-1.5">
        <span
          className="inline-grid h-4 w-4 shrink-0 place-items-center rounded-(--radius-ui-xs) border text-[9px] font-bold"
          style={{
            color: TYPE_COLOR[task.type] ?? '#6b707c',
            borderColor: TYPE_COLOR[task.type] ?? 'currentColor',
          }}
        >
          {TYPE_GLYPH[task.type] ?? 'T'}
        </span>
        <span className="font-mono text-[11px] text-muted-foreground">{task.key}</span>
        <span className="ml-auto">
          <PmPriorityLabel priority={task.priority} />
        </span>
      </div>
      <div className="mt-1.5 line-clamp-2 text-xs font-medium text-foreground">{task.title}</div>
      {planName && (
        <div className="mt-1.5 flex flex-wrap gap-1">
          <span className="rounded-(--radius-ui-xs) border border-border px-1.5 py-px text-[10px] text-muted-foreground">
            {planName}
          </span>
        </div>
      )}
      <div className="mt-2 flex items-center gap-2 text-[10px] tabular-nums text-muted-foreground">
        {task.standardsTotal !== undefined && task.standardsTotal !== null && (
          <span>✓ {task.standardsPassed ?? 0}/{task.standardsTotal}</span>
        )}
        {task.estimate !== undefined && task.estimate !== null && <span>{task.estimate}pt</span>}
        <span className="ml-auto">{pmTimeCompact(task.updated ?? task.created)}</span>
        <PmAvatar
          name={task.assigneeName || task.assigneeId || '?'}
          seed={task.assigneeId}
          size={18}
        />
      </div>
    </Link>
  )
}

export function ProjectBoardView({ projectId }: { projectId: string }) {
  const projectQuery = useProjectDetail(projectId)
  const statusQuery = useProjectStatuses(projectId)
  const states = useMemo<PmTaskStateVO[]>(
    () => [...(statusQuery.data?.data ?? [])].sort((a, b) => a.sortOrder - b.sortOrder),
    [statusQuery.data],
  )
  const plansQuery = useProjectPlans(projectId)
  const plans = useMemo(() => plansQuery.data?.data ?? [], [plansQuery.data])
  const planNameById = useMemo(
    () => new Map(plans.map((plan) => [plan.id, plan.name])),
    [plans],
  )

  const [visiblePages, setVisiblePages] = useState(1)
  const tasksQuery = useQuery({
    queryKey: ['pmTask', 'project-list', projectId, visiblePages],
    queryFn: async () => {
      const first = await taskApi.page({ projectId, pageNum: 1, pageSize: PAGE_SIZE })
      const total = first.data?.totalRow ?? 0
      const pageCount = Math.min(Math.ceil(total / PAGE_SIZE), visiblePages)
      const rest = await Promise.all(
        Array.from({ length: Math.max(0, pageCount - 1) }, (_, index) =>
          taskApi.page({ projectId, pageNum: index + 2, pageSize: PAGE_SIZE }),
        ),
      )
      return {
        ...first,
        data: {
          ...first.data,
          records: [first, ...rest].flatMap((response) => response.data?.records ?? []),
        },
      }
    },
  })
  const tasks = useMemo(() => tasksQuery.data?.data?.records ?? [], [tasksQuery.data])
  const totalTasks = tasksQuery.data?.data?.totalRow ?? 0
  const createMutation = useCreateTask()
  const changeStatusMutation = useChangeTaskStatus()

  const [assigneeFilter, setAssigneeFilter] = useState('')
  const [priorityFilter, setPriorityFilter] = useState('')
  const [planFilter, setPlanFilter] = useState('')
  const [typeFilter, setTypeFilter] = useState('')
  const [hiddenCodes, setHiddenCodes] = useState<string[]>([])
  const [collapsedCodes, setCollapsedCodes] = useState<string[]>([])
  const [draggingTask, setDraggingTask] = useState<PmTaskVO | null>(null)
  const [createOpen, setCreateOpen] = useState(false)

  const filteredTasks = useMemo(
    () =>
      tasks.filter((task) => {
        if (assigneeFilter && task.assigneeId !== assigneeFilter) return false
        if (priorityFilter && String(task.priority) !== priorityFilter) return false
        if (planFilter && task.planId !== planFilter) return false
        if (typeFilter && task.type !== typeFilter) return false
        return true
      }),
    [tasks, assigneeFilter, priorityFilter, planFilter, typeFilter],
  )

  const columns = useMemo(
    () =>
      states
        .filter((state) => !hiddenCodes.includes(state.code))
        .map((state) => ({
          state,
          items: filteredTasks.filter((task) => task.status === state.code),
        })),
    [states, hiddenCodes, filteredTasks],
  )

  const assigneeOptions = useMemo(() => {
    const map = new Map<string, string>()
    tasks.forEach((task) => {
      if (task.assigneeId && !map.has(task.assigneeId)) {
        map.set(task.assigneeId, task.assigneeName || task.assigneeId.slice(0, 8))
      }
    })
    return Array.from(map.entries()).map(([value, label]) => ({ value, label }))
  }, [tasks])

  const handleDrop = (state: PmTaskStateVO) => {
    if (!draggingTask || draggingTask.status === state.code) {
      setDraggingTask(null)
      return
    }
    const dropped = draggingTask
    setDraggingTask(null)
    void changeStatusMutation
      .mutateAsync({
        id: dropped.id,
        data: { status: state.code, version: dropped.version },
      })
      .catch(() => {
        void tasksQuery.refetch()
      })
  }

  return (
    <div className="flex h-full min-h-0 flex-col">
      <PmViewHead
        title={`${projectQuery.data?.data?.key || '项目'} · 看板`}
        subtitle={`${filteredTasks.length} 条 · 列由状态字典按 sortOrder 生成`}
        actions={
          <>
            <Button size="sm" variant="outline" onClick={() => void tasksQuery.refetch()}>
              <RefreshCw className="h-3.5 w-3.5" />
              刷新
            </Button>
            <Button size="sm" onClick={() => setCreateOpen(true)}>
              <Plus className="h-3.5 w-3.5" />
              新建任务
            </Button>
          </>
        }
      />

      <div className="flex flex-wrap items-center gap-1.5 px-4 pb-1.5">
        <PmSelect
          ariaLabel="执行人筛选"
          emptyLabel="执行人：全部"
          value={assigneeFilter}
          onValueChange={setAssigneeFilter}
          options={assigneeOptions}
        />
        <PmSelect
          ariaLabel="优先级筛选"
          emptyLabel="优先级：全部"
          value={priorityFilter}
          onValueChange={setPriorityFilter}
          options={pmCodeOptions('priority')}
        />
        <PmSelect
          ariaLabel="计划筛选"
          emptyLabel="计划：全部"
          value={planFilter}
          onValueChange={setPlanFilter}
          options={plans.map((plan) => ({ value: plan.id, label: plan.name }))}
        />
        <PmSelect
          ariaLabel="类型筛选"
          emptyLabel="类型：全部"
          value={typeFilter}
          onValueChange={setTypeFilter}
          options={pmCodeOptions('taskType')}
        />
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button size="sm" variant="outline" className="h-6 px-2 text-[11.5px]">
              显示列
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            {states.map((state) => (
              <DropdownMenuCheckboxItem
                key={state.code}
                checked={!hiddenCodes.includes(state.code)}
                onCheckedChange={(checked) =>
                  setHiddenCodes((prev) =>
                    checked ? prev.filter((code) => code !== state.code) : [...prev, state.code],
                  )
                }
              >
                {state.name}
              </DropdownMenuCheckboxItem>
            ))}
          </DropdownMenuContent>
        </DropdownMenu>
        <Button
          size="sm"
          variant="outline"
          className="ml-auto h-6 px-2 text-[11.5px]"
          onClick={() =>
            setCollapsedCodes((prev) =>
              prev.length ? [] : states.filter((s) => s.category === 'done').map((s) => s.code),
            )
          }
        >
          {collapsedCodes.length ? '展开完成列' : '折叠完成列'}
        </Button>
      </div>

      <div className="flex flex-wrap items-center gap-2 px-4 pb-1 text-[10.5px] text-muted-foreground">
        <span className="font-semibold">优先级 priority 1–5：</span>
        {[1, 2, 3, 4, 5].map((priority) => (
          <PmPriorityLabel key={priority} priority={priority} />
        ))}
        <span>高 → 低</span>
        <span className="ml-auto">拖拽卡片跨列改状态 → PUT /api/pm/task/{'{id}'}/status</span>
      </div>

      <div className="flex min-h-0 flex-1 gap-2.5 overflow-x-auto px-4 pb-3">
        {columns.map(({ state, items }) => {
          const collapsed = collapsedCodes.includes(state.code)
          if (collapsed) {
            return (
              <button
                key={state.code}
                type="button"
                onClick={() =>
                  setCollapsedCodes((prev) => prev.filter((code) => code !== state.code))
                }
                className="flex h-8 w-9 shrink-0 items-center justify-center rounded-(--radius-ui-btn) border border-border bg-muted/30 text-muted-foreground hover:text-primary"
                title={`展开 ${state.name}`}
              >
                <ChevronRight className="h-3.5 w-3.5" />
              </button>
            )
          }
          return (
            <div
              key={state.code}
              data-status={state.code}
              onDragOver={(event) => {
                event.preventDefault()
                event.dataTransfer.dropEffect = 'move'
              }}
              onDrop={() => handleDrop(state)}
              className="flex w-[252px] shrink-0 flex-col rounded-(--radius-ui-btn) border border-border bg-muted/20"
            >
              <div className="flex items-center gap-1.5 px-2.5 py-2 text-[11.5px] font-semibold text-foreground">
                <PmStatusGlyph color={state.color} category={state.category} />
                <span className="min-w-0 flex-1 truncate">{state.name}</span>
                <span className="font-normal tabular-nums text-muted-foreground">{items.length}</span>
                <button
                  type="button"
                  aria-label={`折叠 ${state.name}`}
                  className="rounded-(--radius-ui-xs) p-0.5 text-muted-foreground hover:text-primary"
                  onClick={() =>
                    setCollapsedCodes((prev) => [...prev, state.code])
                  }
                >
                  <ChevronLeft className="h-3 w-3" />
                </button>
              </div>
              <div className="flex min-h-[120px] flex-1 flex-col gap-2 overflow-y-auto px-2 pb-2">
                {items.map((task) => (
                  <BoardCard
                    key={task.id}
                    task={task}
                    planName={task.planId ? planNameById.get(task.planId) : undefined}
                    onDragStart={setDraggingTask}
                  />
                ))}
                {items.length === 0 && (
                  <div className="flex flex-1 items-center justify-center rounded-(--radius-ui-btn) border border-dashed border-border text-[11px] text-muted-foreground">
                    暂无任务
                  </div>
                )}
              </div>
            </div>
          )
        })}
        {!statusQuery.isLoading && columns.length === 0 && (
          <p className="text-sm text-muted-foreground">暂无可见状态列</p>
        )}
      </div>

      {tasks.length < totalTasks && (
        <div className="flex items-center justify-center gap-2 pb-2 text-[11px] text-muted-foreground">
          <span>已显示 {tasks.length} / {totalTasks} 条</span>
          <Button
            size="sm"
            variant="outline"
            className="h-6 px-2 text-[11.5px]"
            onClick={() => setVisiblePages((pages) => pages + 1)}
          >
            加载更多
          </Button>
        </div>
      )}

      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>创建任务</DialogTitle>
            <DialogDescription>填写任务属性与初始验收标准，提交后由后端校验项目权限。</DialogDescription>
          </DialogHeader>
          <TaskForm
            defaultProjectId={projectId}
            onSubmit={async (data) => {
              await createMutation.mutateAsync(data as PmTaskCreateDto)
              setCreateOpen(false)
            }}
            onCancel={() => setCreateOpen(false)}
            loading={createMutation.isPending}
          />
        </DialogContent>
      </Dialog>
    </div>
  )
}
