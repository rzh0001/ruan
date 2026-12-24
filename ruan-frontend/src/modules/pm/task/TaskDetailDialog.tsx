'use client'

import { useState, type ReactNode } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { RecordDetailDialog, EmptyValue, type DetailTab } from '@/components/RecordDetailDialog'
import { pmCodeLabel, pmCodeOptions, pmDateTime } from '@/modules/pm/pm.shared'
import { projectApi, type PmTaskStateVO } from '@/modules/pm/project/project.data'
import { PmStateChip } from '@/modules/pm/StateChip'
import {
  useTaskDetail,
  useTaskContext,
  useTaskActivities,
  useCreateTaskComment,
  useChangeTaskStatus,
  useCommentWithStatus,
  useUploadPmAttachment,
  taskApi,
  type PmTaskVO,
} from './task.data'
import { useQuery } from '@tanstack/react-query'

function useProjectStates(projectId?: string) {
  const query = useQuery({
    queryKey: ['pm', 'project', 'statuses', projectId],
    queryFn: () => projectApi.listStatuses(projectId as string),
    enabled: Boolean(projectId),
  })
  return [...(query.data?.data ?? [])].sort((a, b) => a.sortOrder - b.sortOrder) as PmTaskStateVO[]
}

/** 验收标准与测试案例：勾选状态（comments-with-status）+ 验收证据上传（owner=standard） */
function TaskStandardsPanel({ taskId }: { taskId: string }) {
  const detail = useTaskDetail(taskId)
  const states = useProjectStates(detail.data?.data?.task.projectId)
  const commentWithStatus = useCommentWithStatus()
  const upload = useUploadPmAttachment()
  const task = detail.data?.data?.task
  const standards = detail.data?.data?.standards ?? []

  const setStandardStatus = (
    standardId: string,
    version: number,
    status: 'pending' | 'passed' | 'failed',
  ) => {
    void commentWithStatus.mutateAsync({
      id: taskId,
      data: { standards: [{ id: standardId, status, version }] },
    })
  }

  const uploadEvidence = (standardId: string, file?: File) => {
    if (!file || !task) return
    void upload
      .mutateAsync({
        projectId: task.projectId,
        file,
        ownerType: 'standard',
        ownerId: standardId,
      })
      .then(() => undefined)
  }

  if (detail.isLoading) return <p className="text-sm text-muted-foreground">加载验收标准中...</p>
  if (detail.error) {
    return <p className="text-sm text-destructive">{detail.error.message}</p>
  }
  if (standards.length === 0) {
    return <p className="text-sm text-muted-foreground">暂无验收标准，可在创建任务时录入。</p>
  }

  return (
    <div className="space-y-3">
      {standards.map((standard) => (
        <div key={standard.id} className="rounded-(--radius-ui-btn) border p-3 text-sm">
          <div className="flex items-start justify-between gap-3">
            <div>
              <p className="font-medium text-foreground">{standard.content}</p>
              <p className="mt-1 text-xs text-muted-foreground">
                验收状态：{pmCodeLabel('standardStatus', standard.status)}
              </p>
            </div>
            <div className="flex shrink-0 items-center gap-1">
              {pmCodeOptions('standardStatus').map((option) => (
                <Button
                  key={option.value}
                  type="button"
                  size="sm"
                  variant={standard.status === option.value ? 'default' : 'outline'}
                  disabled={commentWithStatus.isPending}
                  onClick={() =>
                    setStandardStatus(
                      standard.id,
                      standard.version,
                      option.value as 'pending' | 'passed' | 'failed',
                    )
                  }
                >
                  {option.label}
                </Button>
              ))}
            </div>
          </div>

          {standard.cases?.length > 0 && (
            <ul className="mt-3 list-disc space-y-1 pl-5 text-xs text-muted-foreground">
              {standard.cases.map((item) => (
                <li key={item.id}>
                  {item.content}（{pmCodeLabel('standardStatus', item.status)}）
                </li>
              ))}
            </ul>
          )}

          <div className="mt-3 flex items-center gap-2">
            <label className="text-xs text-muted-foreground">验收证据</label>
            <Input
              type="file"
              aria-label={`上传验收证据：${standard.content.slice(0, 20)}`}
              className="h-7 w-64 text-xs"
              disabled={upload.isPending}
              onChange={(event) => {
                uploadEvidence(standard.id, event.target.files?.[0])
                event.target.value = ''
              }}
            />
          </div>
        </div>
      ))}
      <p className="text-xs text-muted-foreground">
        生效状态（{states.map((s) => s.name).join(' / ') || '—'}）来自项目状态字典
      </p>
    </div>
  )
}

/** 评论与活动流：评论（含附件）、改状态、评论+状态/验收一步提交 */
function TaskActivitiesPanel({ taskId }: { taskId: string }) {
  const detail = useTaskDetail(taskId)
  const [pageNum, setPageNum] = useState(1)
  const pageSize = 10
  const activities = useTaskActivities(taskId, { pageNum, pageSize })
  const states = useProjectStates(detail.data?.data?.task.projectId)
  const upload = useUploadPmAttachment()
  const createComment = useCreateTaskComment()
  const changeStatus = useChangeTaskStatus()
  const commentWithStatus = useCommentWithStatus()

  const [note, setNote] = useState('')
  const [status, setStatus] = useState('')
  const [attachmentIds, setAttachmentIds] = useState<string[]>([])
  const task = detail.data?.data?.task

  const uploadCommentAttachment = (file?: File) => {
    if (!file || !task) return
    void upload
      .mutateAsync({ projectId: task.projectId, file })
      .then((result) => {
        if (result.data?.fileId) {
          setAttachmentIds((prev) => [...prev, result.data.fileId as string])
        }
      })
  }

  const submit = async () => {
    if (!note.trim() && attachmentIds.length === 0 && !status) return
    const hasStatus = Boolean(status && status !== task?.status)
    try {
      if (hasStatus && task) {
        await commentWithStatus.mutateAsync({
          id: taskId,
          data: {
            note: note.trim() || undefined,
            attachmentIds: attachmentIds.length ? attachmentIds : undefined,
            status,
            version: task.version,
          },
        })
      } else if (note.trim() || attachmentIds.length) {
        await createComment.mutateAsync({
          id: taskId,
          data: {
            note: note.trim() || undefined,
            attachmentIds: attachmentIds.length ? attachmentIds : undefined,
          },
        })
      } else if (status && task) {
        await changeStatus.mutateAsync({
          id: taskId,
          data: { status, version: task.version },
        })
      }
      setNote('')
      setAttachmentIds([])
      setStatus('')
    } catch {
      // mutation onError 已统一提示
    }
  }

  const items = activities.data?.data?.records ?? []
  const total = activities.data?.data?.totalRow ?? 0

  return (
    <div className="space-y-4">
      <div className="space-y-2 rounded-(--radius-ui-btn) border p-3">
        <Textarea
          aria-label="评论内容"
          placeholder="输入评论，可同时选择目标状态与附件（评论+状态一步提交）"
          rows={3}
          value={note}
          onChange={(event) => setNote(event.target.value)}
        />
        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="目标状态"
            className="h-8 rounded-(--radius-ui-input) border border-input bg-background px-2 text-xs"
            value={status}
            onChange={(event) => setStatus(event.target.value)}
          >
            <option value="">不改状态</option>
            {states.map((item) => (
              <option key={item.code} value={item.code}>
                {item.name}
              </option>
            ))}
          </select>
          <Input
            type="file"
            aria-label="上传评论附件"
            className="h-8 w-56 text-xs"
            disabled={upload.isPending}
            onChange={(event) => {
              uploadCommentAttachment(event.target.files?.[0])
              event.target.value = ''
            }}
          />
          {attachmentIds.length > 0 && (
            <span className="text-xs text-muted-foreground">已附加 {attachmentIds.length} 个文件</span>
          )}
          <Button
            type="button"
            size="sm"
            className="ml-auto"
            disabled={createComment.isPending || commentWithStatus.isPending || changeStatus.isPending}
            onClick={() => void submit()}
          >
            提交
          </Button>
        </div>
      </div>

      <div className="space-y-2">
        <div className="text-xs text-muted-foreground">
          活动历史（共 {total} 条，倒序）
        </div>
        {items.map((item) => (
          <div key={item.id} className="rounded-(--radius-ui-btn) border p-3 text-sm">
            <div className="flex items-center gap-2 text-xs text-muted-foreground">
              <span className="font-medium text-foreground">
                {pmCodeLabel('activityOperation', item.operation)}
              </span>
              <span>{pmCodeLabel('actorType', item.actorType)}</span>
              <span>{pmDateTime(item.created)}</span>
              {item.sessionId && <span title={item.sessionId}>会话：{item.sessionId.slice(0, 18)}</span>}
              {item.model && <span>模型：{item.model}</span>}
            </div>
            {item.body && <p className="mt-1.5 whitespace-pre-wrap text-foreground">{item.body}</p>}
            {item.metadata && (
              <p className="mt-1 font-mono text-[11px] text-muted-foreground">{item.metadata}</p>
            )}
          </div>
        ))}
        {items.length === 0 && <p className="text-sm text-muted-foreground">暂无活动记录</p>}
        <div className="flex items-center justify-end gap-2 text-xs text-muted-foreground">
          <Button
            type="button"
            variant="ghost"
            size="sm"
            disabled={pageNum <= 1}
            onClick={() => setPageNum((page) => Math.max(1, page - 1))}
          >
            上一页
          </Button>
          <span>{pageNum} / {Math.max(1, Math.ceil(total / pageSize))}</span>
          <Button
            type="button"
            variant="ghost"
            size="sm"
            disabled={pageNum >= Math.ceil(total / pageSize)}
            onClick={() => setPageNum((page) => page + 1)}
          >
            下一页
          </Button>
        </div>
      </div>
    </div>
  )
}

/** Agent 上下文包：附件与受控下载、本任务 Bad Case、同项目检查项 */
function TaskContextPanel({ taskId }: { taskId: string }) {
  const context = useTaskContext(taskId)
  const upload = useUploadPmAttachment()
  const data = context.data?.data

  if (context.isLoading) return <p className="text-sm text-muted-foreground">加载任务上下文中...</p>
  if (context.error) return <p className="text-sm text-destructive">{context.error.message}</p>
  if (!data) return null

  return (
    <div className="space-y-4 text-sm">
      <div>
        <div className="mb-2 flex items-center justify-between">
          <span className="font-medium">任务附件</span>
          <Input
            type="file"
            aria-label="上传任务附件"
            className="h-7 w-56 text-xs"
            disabled={upload.isPending}
            onChange={(event) => {
              const file = event.target.files?.[0]
              if (file) {
                void upload
                  .mutateAsync({
                    projectId: data.task.projectId,
                    file,
                    ownerType: 'task',
                    ownerId: taskId,
                  })
                  .then(() => undefined)
              }
              event.target.value = ''
            }}
          />
        </div>
        {data.attachments.length ? (
          <ul className="space-y-1">
            {data.attachments.map((att) => (
              <li key={att.id} className="flex items-center justify-between rounded-(--radius-ui-btn) border px-3 py-2 text-xs">
                <span>
                  {att.fileName || att.fileId} · {pmCodeLabel('ownerType', att.ownerType)}
                  {att.fileSize ? ` · ${Math.ceil(att.fileSize / 1024)} KB` : ''}
                </span>
                <a
                  className="text-primary hover:underline"
                  href={att.downloadUrl || taskApi.getDownloadUrl(att.id)}
                  download
                >
                  受控下载
                </a>
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-xs text-muted-foreground">暂无附件</p>
        )}
      </div>

      <div>
        <p className="mb-2 font-medium">本任务 Bad Case（{data.badCases.length}）</p>
        {data.badCases.length ? (
          <ul className="space-y-1 text-xs">
            {data.badCases.map(item => (
              <li key={item.id} className="rounded-(--radius-ui-btn) border px-3 py-2">
                <span className="font-medium">{pmCodeLabel('badcaseSource', item.source)}</span>
                {' · '}
                {pmCodeLabel('badcaseStatus', item.status)}
                <p className="mt-1 whitespace-pre-wrap">{item.content}</p>
                {item.lesson && <p className="mt-1 text-muted-foreground">做法：{item.lesson}</p>}
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-xs text-muted-foreground">暂无 Bad Case</p>
        )}
      </div>

      <div>
        <p className="mb-2 font-medium">项目检查项（{data.checklistBadCases.length}）</p>
        {data.checklistBadCases.length ? (
          <ul className="space-y-1 text-xs text-muted-foreground">
            {data.checklistBadCases.map(item => (
              <li key={item.id} className="rounded-(--radius-ui-btn) border px-3 py-2">
                {item.lesson || item.content}
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-xs text-muted-foreground">暂无已沉淀检查项</p>
        )}
      </div>

      <div className="text-xs text-muted-foreground">
        最近活动 {data.activities.length} 条 · 所属项目：{data.project.name} · 计划：
        {data.plan?.name || <EmptyValue />}
      </div>
    </div>
  )
}

interface TaskDetailDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  record: PmTaskVO | null
}

export function TaskDetailDialog({ open, onOpenChange, record }: TaskDetailDialogProps) {
  const states = useProjectStates(record?.projectId)
  const tabs: DetailTab<PmTaskVO>[] = record
    ? [
        {
          key: 'basic',
          label: '基本信息',
          fields: [
            { label: '编号', key: 'key' },
            { label: '标题', key: 'title', span: 2 },
            { label: '类型', key: 'type', render: (r: PmTaskVO) => pmCodeLabel('taskType', r.type) },
            { label: '状态', key: 'status', render: (r: PmTaskVO) => <PmStateChip code={r.status} states={states} projectId={r.projectId} /> },
            { label: '优先级', key: 'priority', render: (r: PmTaskVO) => pmCodeLabel('priority', r.priority) },
            { label: '估点', key: 'estimate', render: (r: PmTaskVO) => r.estimate ?? <EmptyValue /> },
            { label: '执行人', key: 'assigneeId', render: (r: PmTaskVO) => r.assigneeId || <EmptyValue /> },
            { label: '报告人', key: 'reporterId', render: (r: PmTaskVO) => r.reporterId || <EmptyValue /> },
            { label: '父任务', key: 'parentId', render: (r: PmTaskVO) => r.parentId || <EmptyValue /> },
            { label: '所属计划', key: 'planId', render: (r: PmTaskVO) => r.planId || <EmptyValue /> },
            { label: '描述', key: 'description', span: 2 },
            { label: '创建时间', key: 'created', render: (r: PmTaskVO) => pmDateTime(r.created) },
            { label: '更新时间', key: 'updated', render: (r: PmTaskVO) => pmDateTime(r.updated) },
            { label: '版本', key: 'version' },
          ],
        },
        {
          key: 'standards',
          label: '验收标准与案例',
          load: (r: PmTaskVO): Promise<ReactNode> =>
            Promise.resolve(<TaskStandardsPanel taskId={r.id} />),
        },
        {
          key: 'activities',
          label: '评论与活动',
          load: (r: PmTaskVO): Promise<ReactNode> =>
            Promise.resolve(<TaskActivitiesPanel taskId={r.id} />),
        },
        {
          key: 'context',
          label: '附件与上下文',
          load: (r: PmTaskVO): Promise<ReactNode> =>
            Promise.resolve(<TaskContextPanel taskId={r.id} />),
        },
      ]
    : []

  return (
    <RecordDetailDialog<PmTaskVO>
      open={open}
      onOpenChange={onOpenChange}
      title="任务详情"
      record={record}
      recordName={record?.title}
      variant="tabs"
      width="80%"
      tabs={tabs}
    />
  )
}
