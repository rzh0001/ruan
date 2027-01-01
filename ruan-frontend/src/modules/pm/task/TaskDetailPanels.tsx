'use client'

import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Button } from '@/components/ui/button'
import { FileUpload } from '@/components/FileUpload'
import { Textarea } from '@/components/ui/textarea'
import { EmptyValue } from '@/components/RecordDetailDialog'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmSelect } from '@/modules/pm/PmSelect'
import { pmCodeLabel, pmCodeOptions, pmTimeCompact } from '@/modules/pm/pm.shared'
import { projectApi, useProjectMembers, type PmTaskStateVO } from '@/modules/pm/project/project.data'
import {
  useTaskDetail,
  useTaskContext,
  useTaskActivities,
  useCreateTaskComment,
  useChangeTaskStatus,
  useCommentWithStatus,
  useUploadPmAttachment,
  taskApi,
} from './task.data'
import { TaskEvidenceList } from './TaskEvidenceList'

export function useProjectStates(projectId?: string) {
  const query = useQuery({
    queryKey: ['pm', 'project', 'statuses', projectId],
    queryFn: () => projectApi.listStatuses(projectId as string),
    enabled: Boolean(projectId),
  })
  return [...(query.data?.data ?? [])].sort((a, b) => a.sortOrder - b.sortOrder) as PmTaskStateVO[]
}

/** 验收标准与测试案例：勾选状态（comments-with-status）+ 验收证据上传（owner=standard） */
export function TaskStandardsPanel({ taskId }: { taskId: string }) {
  const detail = useTaskDetail(taskId)
  const context = useTaskContext(taskId)
  const states = useProjectStates(detail.data?.data?.task.projectId)
  const commentWithStatus = useCommentWithStatus()
  const upload = useUploadPmAttachment()
  const task = detail.data?.data?.task
  const standards = detail.data?.data?.standards ?? []
  const attachments = useMemo(() => context.data?.data?.attachments ?? [], [context.data])
  const [uploadErrors, setUploadErrors] = useState<Record<string, string>>({})

  const setStandardStatus = (
    standardId: string,
    version: number,
    status: 'pending' | 'passed' | 'failed',
  ) => {
    void commentWithStatus
      .mutateAsync({
        id: taskId,
        data: { standards: [{ id: standardId, status, version }] },
      })
      .catch(() => undefined)
  }

  const uploadEvidence = async (standardId: string, file: File) => {
    if (!task) return
    setUploadErrors((prev) => {
      if (!(standardId in prev)) return prev
      const next = { ...prev }
      delete next[standardId]
      return next
    })
    try {
      await upload.mutateAsync({
        projectId: task.projectId,
        file,
        ownerType: 'standard',
        ownerId: standardId,
      })
    } catch (error) {
      // 失败原因留在证据区持久可见，不只是一闪而过的 toast
      setUploadErrors((prev) => ({
        ...prev,
        [standardId]: error instanceof Error ? error.message : '上传失败',
      }))
      throw error
    }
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

          <div className="mt-3 space-y-1.5">
            <div className="flex items-center gap-2">
              <label className="text-xs text-muted-foreground">验收证据</label>
              <FileUpload
                variant="button"
                ariaLabel={`上传验收证据：${standard.content.slice(0, 20)}`}
                buttonLabel="上传证据"
                className="h-7 w-64 text-xs"
                disabled={upload.isPending}
                silentError
                onUpload={(file) => uploadEvidence(standard.id, file)}
              />
            </div>
            {uploadErrors[standard.id] && (
              <p role="alert" className="text-xs text-destructive">
                上传失败：{uploadErrors[standard.id]}
              </p>
            )}
            <TaskEvidenceList
              attachments={attachments.filter(
                (att) => att.ownerType === 'standard' && att.ownerId === standard.id,
              )}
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

interface ActivityFieldChange {
  field: string
  from?: string | null
  to?: string | null
}

interface ActivityAttachmentMeta {
  ownerType?: string
  ownerId?: string
  fileName?: string
}

const ACTIVITY_FIELD_LABELS: Record<string, string> = {
  status: '状态',
  assigneeId: '执行人',
  reporterId: '报告人',
  priority: '优先级',
  title: '标题',
  description: '描述',
  type: '类型',
  planId: '计划',
  parentId: '父任务',
  dueDate: '截止日期',
  estimate: '估点',
}

function parseActivityMetadata(metadata?: string | null): ActivityFieldChange[] | ActivityAttachmentMeta | null {
  if (!metadata) return null
  try {
    const parsed: unknown = JSON.parse(metadata)
    if (Array.isArray(parsed)) {
      return parsed.filter(
        (item): item is ActivityFieldChange =>
          Boolean(item) && typeof item === 'object' && typeof (item as ActivityFieldChange).field === 'string',
      )
    }
    if (parsed && typeof parsed === 'object') {
      return parsed as ActivityAttachmentMeta
    }
  } catch {
    return null
  }
  return null
}

function formatActivityValue(
  field: string,
  value?: string | null,
  states: PmTaskStateVO[] = [],
  memberNames: Map<string, string> = new Map(),
): string {
  if (value === null || value === undefined || value === '') return '—'
  if (field === 'status') {
    return states.find((state) => state.code === value)?.name ?? value
  }
  if (field === 'priority') {
    return pmCodeLabel('priority', value)
  }
  if (field === 'assigneeId' || field === 'reporterId') {
    return memberNames.get(value) || '未知成员'
  }
  return value.length > 48 ? `${value.slice(0, 48)}…` : value
}

function describeActivityChange(
  change: ActivityFieldChange,
  states: PmTaskStateVO[],
  memberNames: Map<string, string> = new Map(),
): string {
  const label = ACTIVITY_FIELD_LABELS[change.field] ?? change.field
  const from = formatActivityValue(change.field, change.from, states, memberNames)
  const to = formatActivityValue(change.field, change.to, states, memberNames)
  return `${label} ${from} → ${to}`
}

function describeActivityAction(
  operation: string,
  changes: ActivityFieldChange[],
  states: PmTaskStateVO[],
): string {
  if (operation === 'comment') return '提交评论'
  if (operation === 'attachment') return '上传附件'
  if (operation === 'system') return '创建任务'
  const statusChange = changes.find((change) => change.field === 'status')
  if (statusChange) {
    return `改状态 → ${formatActivityValue('status', statusChange.to, states)}`
  }
  if (changes.some((change) => change.field === 'assigneeId')) return '转派任务'
  if (changes.length > 0) return `编辑 ${changes.length} 个字段`
  return pmCodeLabel('activityOperation', operation)
}

/** 评论与活动流：评论（含附件）、改状态、评论+状态/验收一步提交 */
export function TaskActivitiesPanel({ taskId }: { taskId: string }) {
  const detail = useTaskDetail(taskId)
  const [loadedCount, setLoadedCount] = useState(10)
  const activities = useTaskActivities(taskId, { pageNum: 1, pageSize: loadedCount })
  const states = useProjectStates(detail.data?.data?.task.projectId)
  const upload = useUploadPmAttachment()
  const createComment = useCreateTaskComment()
  const changeStatus = useChangeTaskStatus()
  const commentWithStatus = useCommentWithStatus()

  const [note, setNote] = useState('')
  const [status, setStatus] = useState('')
  const [attachmentIds, setAttachmentIds] = useState<string[]>([])
  const task = detail.data?.data?.task
  const membersQuery = useProjectMembers(task?.projectId)
  const memberNames = useMemo(() => {
    const map = new Map<string, string>()
    ;(membersQuery.data?.data ?? []).forEach((member) => {
      if (member.accountId) {
        map.set(member.accountId, member.accountName || '未知成员')
      }
    })
    return map
  }, [membersQuery.data])

  const uploadCommentAttachment = (file: File) => {
    if (!task) return Promise.resolve()
    return upload.mutateAsync({ projectId: task.projectId, file }).then((result) => {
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
  const timelineItems = [...items].reverse()
  const latestId = items[0]?.id

  return (
    <div className="space-y-4">
      <div className="space-y-2 rounded-(--radius-ui-btn) border p-3">
        <Textarea
          aria-label="评论内容"
          placeholder="留下评论… 支持挂载附件 / 同时改状态"
          rows={3}
          value={note}
          onChange={(event) => setNote(event.target.value)}
        />
        <div className="flex flex-wrap items-center gap-2">
          <PmSelect
            ariaLabel="目标状态"
            emptyLabel="不改状态"
            className="h-8 text-xs"
            value={status}
            onValueChange={setStatus}
            options={states.map((item) => ({ value: item.code, label: item.name }))}
          />
          <FileUpload
            variant="button"
            ariaLabel="上传评论附件"
            buttonLabel="添加附件"
            className="h-8 w-56 text-xs"
            disabled={upload.isPending}
            silentError
            onUpload={uploadCommentAttachment}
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

      <div>
        <div className="mb-2 text-[11px] text-muted-foreground">
          按时间线 · {total} 个节点
        </div>
        {timelineItems.length === 0 ? (
          <p className="text-sm text-muted-foreground">暂无活动记录</p>
        ) : (
          <div className="relative ml-1 border-l border-border pl-6">
            {timelineItems.map((item) => {
              const parsed = parseActivityMetadata(item.metadata)
              const changes = Array.isArray(parsed) ? parsed : []
              const attachmentMeta = parsed && !Array.isArray(parsed) ? parsed : null
              const isCurrent = item.id === latestId
              const actorLabel = item.actorName || pmCodeLabel('actorType', item.actorType)
              const action = describeActivityAction(item.operation, changes, states)
              const metaChips: string[] = []
              if (isCurrent) metaChips.push('当前节点')
              changes.forEach((change) => metaChips.push(describeActivityChange(change, states, memberNames)))
              if (attachmentMeta?.fileName) {
                metaChips.push(
                  `附件 ${pmCodeLabel('ownerType', attachmentMeta.ownerType || 'task')} · ${attachmentMeta.fileName}`,
                )
              }
              if (item.sessionId) metaChips.push(`session_id: ${item.sessionId.slice(0, 18)}…`)
              if (item.model) metaChips.push(`model: ${item.model}`)
              return (
                <div key={item.id} className="relative pb-4 last:pb-0">
                  <span
                    className={`absolute -left-[30px] top-1 h-2.5 w-2.5 rounded-full border-2 bg-background ring-[3px] ring-background ${
                      isCurrent ? 'border-primary bg-primary ring-primary/15' : 'border-muted-foreground/50'
                    }`}
                    aria-hidden="true"
                  />
                  <div className="flex flex-wrap items-center gap-1.5 text-[11.5px]">
                    <PmAvatar name={actorLabel} seed={item.actorId} size={18} />
                    <strong className="font-semibold text-foreground">{actorLabel}</strong>
                    <span
                      className={`rounded-full px-2 py-px text-[10.5px] font-medium ${
                        isCurrent ? 'bg-primary/10 text-primary' : 'bg-muted text-foreground'
                      }`}
                    >
                      {action}
                    </span>
                    <span className="ml-auto font-mono text-[10.5px] text-muted-foreground">
                      {pmTimeCompact(item.created)}
                    </span>
                  </div>
                  <div className="mt-1.5 rounded-(--radius-ui-btn) border border-border bg-muted/30 px-2.5 py-2 text-[12px]">
                    {item.body ? (
                      <p className="whitespace-pre-wrap text-foreground">{item.body}</p>
                    ) : (
                      <p className="text-muted-foreground">{action}</p>
                    )}
                    {metaChips.length > 0 && (
                      <div className="mt-2 flex flex-wrap gap-1.5 border-t border-dashed border-border pt-1.5">
                        {metaChips.map((chip, index) => (
                          <span
                            key={`${item.id}-chip-${index}`}
                            className="inline-flex items-center gap-1 rounded-full bg-muted px-2 py-px font-mono text-[10.5px] text-muted-foreground"
                          >
                            <span className="h-1 w-1 rounded-full bg-muted-foreground/50" />
                            {chip}
                          </span>
                        ))}
                      </div>
                    )}
                    {changes.length > 1 && (
                      <details className="mt-1.5 text-[11px] text-muted-foreground">
                        <summary className="cursor-pointer">展开同节点字段编辑明细（{changes.length} 项）</summary>
                        <ul className="mt-1 list-disc pl-4">
                          {changes.map((change, index) => (
                            <li key={`${item.id}-change-${index}`}>
                              {describeActivityChange(change, states, memberNames)}
                            </li>
                          ))}
                        </ul>
                      </details>
                    )}
                  </div>
                </div>
              )
            })}
          </div>
        )}
        {(items.length < total || total > loadedCount) && (
          <div className="mt-3 flex items-center justify-end gap-2 text-[11px] text-muted-foreground">
            <span>已显示 {items.length} / {total} 条</span>
            {items.length < total && loadedCount < 100 && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="h-7"
                disabled={activities.isFetching}
                onClick={() => setLoadedCount((count) => Math.min(count + 10, 100))}
              >
                加载更早
              </Button>
            )}
            {total > 100 && <span>仅展示最近 100 条</span>}
          </div>
        )}
      </div>
    </div>
  )
}

/** Agent 上下文包：附件与受控下载、本任务 Bad Case、同项目检查项 */
export function TaskContextPanel({ taskId }: { taskId: string }) {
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
          <FileUpload
            variant="button"
            ariaLabel="上传任务附件"
            buttonLabel="上传附件"
            className="h-7 w-56 text-xs"
            disabled={upload.isPending}
            silentError
            onUpload={(file) =>
              upload.mutateAsync({
                projectId: data.task.projectId,
                file,
                ownerType: 'task',
                ownerId: taskId,
              })
            }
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
