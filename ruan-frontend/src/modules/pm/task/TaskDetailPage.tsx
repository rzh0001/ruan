'use client'

import { useMemo, useState, type ReactNode } from 'react'
import Link from 'next/link'
import { useQuery } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Copy } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmPriorityLabel } from '@/modules/pm/PmPriorityLabel'
import { PmSelect } from '@/modules/pm/PmSelect'
import { PmStateChip } from '@/modules/pm/StateChip'
import { pmCodeLabel, pmDateTime } from '@/modules/pm/pm.shared'
import {
  TaskActivitiesPanel,
  TaskContextPanel,
  TaskStandardsPanel,
  useProjectStates,
} from './TaskDetailPanels'
import { TaskForm } from './TaskForm'
import {
  taskApi,
  useChangeTaskStatus,
  useCreateTask,
  useTaskContext,
  useTaskDetail,
  useUpdateTask,
  type PmTaskCreateDto,
  type PmTaskUpdateDto,
} from './task.data'

function SectionTitle({
  title,
  count,
  action,
}: {
  title: string
  count?: string | number
  action?: ReactNode
}) {
  return (
    <div className="mb-2 mt-5 flex items-center gap-2 text-[12px] font-semibold text-foreground">
      <span>{title}</span>
      {count !== undefined && (
        <span className="font-normal text-muted-foreground">{count}</span>
      )}
      {action && <div className="ml-auto">{action}</div>}
    </div>
  )
}

export function TaskDetailPage({ taskId }: { taskId: string }) {
  const detail = useTaskDetail(taskId)
  const context = useTaskContext(taskId)
  const task = detail.data?.data?.task
  const states = useProjectStates(task?.projectId)
  const changeStatus = useChangeTaskStatus()
  const createTask = useCreateTask()
  const updateTask = useUpdateTask()

  const [editOpen, setEditOpen] = useState(false)
  const [subtaskOpen, setSubtaskOpen] = useState(false)

  const subtasksQuery = useQuery({
    queryKey: ['pm', 'task', 'subtasks', taskId],
    queryFn: () => taskApi.page({ parentId: taskId, pageNum: 1, pageSize: 100 }),
    enabled: Boolean(task),
  })
  const subtasks = useMemo(
    () => subtasksQuery.data?.data?.records ?? [],
    [subtasksQuery.data],
  )

  const doneState = useMemo(() => states.find((state) => state.category === 'done'), [states])
  // 拆解子任务时按父任务类型给出合法的默认子类型（epic→story→task→subtask；bug 不能再挂子任务）
  const defaultSubtasksType = task?.type === 'epic' ? 'story' : task?.type === 'story' ? 'task' : 'subtask'
  const contextData = context.data?.data
  const latestActivity = contextData?.activities?.[0]

  const contextPackage = useMemo(() => {
    if (!task || !contextData) return ''
    return JSON.stringify(
      {
        project: task.projectId,
        task: task.key,
        status: task.status,
        assignee: task.assigneeId,
        standards: `${task.standardsPassed ?? 0}/${task.standardsTotal ?? 0}`,
        attachments: contextData.attachments.length,
        badCases: contextData.badCases.length,
      },
      null,
      2,
    )
  }, [task, contextData])

  const copyText = async (text: string, label: string) => {
    try {
      if (navigator.clipboard?.writeText) {
        try {
          await navigator.clipboard.writeText(text)
          toast.success(`${label}已复制`)
          return
        } catch {
          // 非安全上下文或权限受限时回退 execCommand
        }
      }
      const textarea = document.createElement('textarea')
      textarea.value = text
      textarea.setAttribute('readonly', '')
      textarea.style.position = 'fixed'
      textarea.style.opacity = '0'
      document.body.appendChild(textarea)
      let copied = false
      try {
        textarea.select()
        copied = document.execCommand('copy')
      } finally {
        document.body.removeChild(textarea)
      }
      if (!copied) throw new Error('copy failed')
      toast.success(`${label}已复制`)
    } catch {
      toast.error('复制失败，请手动选择文本')
    }
  }

  if (detail.isLoading) {
    return <div className="p-4 text-sm text-muted-foreground">加载任务详情中...</div>
  }
  if (detail.error) {
    return <div className="p-4 text-sm text-destructive">{detail.error.message}</div>
  }
  if (!task || !detail.data?.data) {
    return <div className="p-4 text-sm text-muted-foreground">任务不存在或无权访问</div>
  }

  const detailData = detail.data.data

  return (
    <div className="flex h-full min-h-0 flex-col">
      <div className="flex items-center gap-3 border-b border-border px-4 py-2">
        <h1
          className="min-w-0 flex-1 truncate text-[15px] font-semibold leading-6 tracking-tight text-foreground"
          title={task.title}
        >
          {task.title}
        </h1>
        <div className="flex shrink-0 items-center gap-1.5">
          <Button
            size="sm"
            variant="outline"
            onClick={() => void copyText(window.location.href, '任务链接')}
          >
            <Copy className="h-3.5 w-3.5" />
            复制任务链接
          </Button>
          <Button size="sm" variant="outline" onClick={() => setEditOpen(true)}>
            编辑
          </Button>
          <Button
            size="sm"
            disabled={!doneState || changeStatus.isPending}
            onClick={() =>
              doneState &&
              void changeStatus
                .mutateAsync({
                  id: task.id,
                  data: { status: doneState.code, version: task.version },
                })
                .catch(() => undefined)
            }
          >
            完成并关闭
          </Button>
        </div>
      </div>

      <div className="flex min-h-0 flex-1 overflow-hidden">
        <div className="min-w-0 flex-1 overflow-y-auto px-6 py-4">
          <div className="text-[11px] text-muted-foreground">
            {task.key} · {pmCodeLabel('taskType', task.type)} · 创建于 {pmDateTime(task.created)}
          </div>
          <div className="mt-3 flex flex-wrap items-center gap-2 border-b border-border pb-3.5 text-xs">
            <span className="inline-flex items-center gap-1.5 rounded-(--radius-ui-btn) border border-border px-2 py-0.5 text-muted-foreground">
              <PmStateChip code={task.status} states={states} projectId={task.projectId} />
            </span>
            <span className="rounded-(--radius-ui-btn) border border-border px-2 py-0.5">
              <PmPriorityLabel priority={task.priority} />
            </span>
            <span className="rounded-(--radius-ui-btn) border border-border px-2 py-0.5 text-muted-foreground">
              {pmCodeLabel('taskType', task.type)}
            </span>
            <span className="rounded-(--radius-ui-btn) border border-border px-2 py-0.5 text-muted-foreground">
              项目：{detailData.project.key}
            </span>
            {detailData.plan && (
              <span className="rounded-(--radius-ui-btn) border border-border px-2 py-0.5 text-muted-foreground">
                计划：{detailData.plan.name}
              </span>
            )}
          </div>

          <SectionTitle title="描述" />
          <p className="whitespace-pre-wrap text-[12.5px] text-foreground">
            {task.description || '暂无描述'}
          </p>

          <SectionTitle
            title="子任务"
            count={`${subtasks.filter((item) => states.find((s) => s.code === item.status)?.category === 'done').length} / ${subtasks.length}`}
            action={
              task.type !== 'bug' ? (
                <Button size="sm" variant="outline" className="h-7" onClick={() => setSubtaskOpen(true)}>
                  ＋ 拆解子任务
                </Button>
              ) : undefined
            }
          />
          {subtasks.length ? (
            <div className="space-y-1.5">
              {subtasks.map((item) => {
                const isDone = states.find((s) => s.code === item.status)?.category === 'done'
                return (
                  <Link
                    key={item.id}
                    href={`/pm/task/${item.id}`}
                    className="flex items-center gap-2 rounded-(--radius-ui-btn) border border-border px-2.5 py-1.5 text-xs hover:bg-muted/40"
                  >
                    <span className={isDone ? 'text-primary' : 'text-muted-foreground'}>
                      {isDone ? '✓' : '○'}
                    </span>
                    <span className="font-mono text-[11px] text-muted-foreground">{item.key}</span>
                    <span className="min-w-0 flex-1 truncate text-foreground">{item.title}</span>
                    <PmAvatar
                      name={item.assigneeName || '?'}
                      seed={item.assigneeId}
                      size={18}
                    />
                  </Link>
                )
              })}
            </div>
          ) : (
            <p className="text-xs text-muted-foreground">暂无子任务</p>
          )}

          <SectionTitle
            title="验收标准"
            count={`${task.standardsPassed ?? 0} / ${task.standardsTotal ?? 0}`}
          />
          <TaskStandardsPanel taskId={taskId} />

          <SectionTitle title="活动流" />
          <TaskActivitiesPanel taskId={taskId} />

          <SectionTitle title="附件与上下文" />
          <TaskContextPanel taskId={taskId} />
        </div>

        <aside className="w-[264px] shrink-0 overflow-y-auto border-l border-border bg-muted/10 px-3 py-4 text-xs">
          <div className="mb-2 text-[11px] font-semibold text-muted-foreground">属性</div>
          <div className="space-y-2.5">
            <div>
              <div className="mb-1 text-[10.5px] text-muted-foreground">状态</div>
              <PmSelect
                ariaLabel="修改任务状态"
                value={task.status}
                onValueChange={(next) =>
                  void changeStatus
                    .mutateAsync({
                      id: task.id,
                      data: { status: next, version: task.version },
                    })
                    .catch(() => undefined)
                }
                options={states.map((state) => ({ value: state.code, label: state.name }))}
              />
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">执行人</span>
              <span className="flex items-center gap-1 text-foreground">
                <PmAvatar
                  name={task.assigneeName || '?'}
                  seed={task.assigneeId}
                  size={18}
                />
                {task.assigneeName || (task.assigneeId ? '未知成员' : '未指派')}
              </span>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">报告人</span>
              <span className="flex items-center gap-1 text-foreground">
                <PmAvatar
                  name={task.reporterName || '?'}
                  seed={task.reporterId}
                  size={18}
                />
                {task.reporterName || (task.reporterId ? '未知成员' : '—')}
              </span>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">优先级</span>
              <PmPriorityLabel priority={task.priority} />
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">所属项目</span>
              <Link
                className="text-primary hover:underline"
                href={`/pm/project/${task.projectId}/overview`}
              >
                {detailData.project.key}
              </Link>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">计划</span>
              <span className="truncate text-foreground">{detailData.plan?.name || '—'}</span>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">父任务</span>
              {task.parentId ? (
                <Link className="text-primary hover:underline" href={`/pm/task/${task.parentId}`}>
                  查看
                </Link>
              ) : (
                <span className="text-foreground">—</span>
              )}
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">版本</span>
              <span className="text-foreground">v{task.version}</span>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-muted-foreground">执行追踪</span>
              <span className="font-mono text-[10.5px] text-foreground">
                {latestActivity?.sessionId ? latestActivity.sessionId.slice(0, 14) : '—'}
              </span>
            </div>
          </div>

          <div className="mt-5 flex items-center justify-between">
            <span className="text-[11px] font-semibold text-muted-foreground">任务上下文包</span>
            <Button
              size="sm"
              variant="outline"
              className="h-6 px-2 text-[10.5px]"
              onClick={() => void copyText(contextPackage, '上下文包')}
            >
              复制
            </Button>
          </div>
          <pre className="mt-2 overflow-x-auto rounded-(--radius-ui-btn) border border-border bg-background p-2 font-mono text-[10px] leading-relaxed text-muted-foreground">
            {contextPackage}
          </pre>
        </aside>
      </div>

      <Dialog open={editOpen} onOpenChange={setEditOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>编辑任务 {task.key}</DialogTitle>
            <DialogDescription>修改后由后端校验项目权限与乐观锁版本。</DialogDescription>
          </DialogHeader>
          <TaskForm
            initialData={task}
            onSubmit={async (data) => {
              try {
                await updateTask.mutateAsync({ ...(data as PmTaskUpdateDto), id: task.id })
                setEditOpen(false)
              } catch {
                // mutation onError 已统一提示
              }
            }}
            onCancel={() => setEditOpen(false)}
            loading={updateTask.isPending}
          />
        </DialogContent>
      </Dialog>

      <Dialog open={subtaskOpen} onOpenChange={setSubtaskOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>拆解子任务</DialogTitle>
            <DialogDescription>子任务归属当前项目，父任务为 {task.key}。</DialogDescription>
          </DialogHeader>
          <TaskForm
            defaultProjectId={task.projectId}
            defaultParentId={task.id}
            defaultType={defaultSubtasksType}
            onSubmit={async (data) => {
              try {
                await createTask.mutateAsync(data as PmTaskCreateDto)
                setSubtaskOpen(false)
              } catch {
                // mutation onError 已统一提示
              }
            }}
            onCancel={() => setSubtaskOpen(false)}
            loading={createTask.isPending}
          />
        </DialogContent>
      </Dialog>
    </div>
  )
}
