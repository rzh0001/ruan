'use client'

import { useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { Form } from '@/components/ui/form'
import { SelectField, TextField, TextareaField, NumberField } from '@/components/form'
import { PmSelect } from '@/modules/pm/PmSelect'
import { InviteCandidatePicker } from './InviteCandidatePicker'
import {
  pmCodeLabel,
  pmCodeOptions,
  pmDateTime,
  toApiDateTime,
} from '@/modules/pm/pm.shared'
import {
  useProjectPlans,
  useProjectMembers,
  useProjectJoinRequests,
  useProjectStatuses,
  useAssignableProjectRoles,
  useCreatePlan,
  useUpdatePlan,
  useDeletePlan,
  useUpdateMemberRole,
  useRemoveMember,
  useTransferOwner,
  useApplyJoin,
  useInviteMember,
  useDecideJoinRequest,
  useCreateProjectStatus,
  useUpdateProjectStatus,
  useDeleteProjectStatus,
  projectRoleLabel,
  type PmPlanVO,
  type PmProjectMemberVO,
  type PmProjectMemberManageVO,
  type PmTaskStateVO,
  type PmProjectRoleOption,
} from './project.data'

const rowClass = 'flex flex-wrap items-center justify-between gap-2 rounded-(--radius-ui-btn) border px-3 py-2 text-xs'

// ---------------- 计划 ----------------

const planSchema = z.object({
  name: z.string().min(1, '计划名称不能为空').max(100, '计划名称不能超过 100'),
  goal: z.string().max(500, '计划目标不能超过 500').optional(),
  startDate: z.string().optional(),
  endDate: z.string().optional(),
  status: z.string().optional(),
})
export type PlanFormData = z.infer<typeof planSchema>

export function PlanForm({
  initialData,
  onSubmit,
  onCancel,
  loading,
}: {
  initialData?: PmPlanVO | null
  onSubmit: (data: Record<string, unknown>) => void
  onCancel: () => void
  loading?: boolean
}) {
  const form = useForm<PlanFormData>({
    resolver: zodResolver(planSchema),
    defaultValues: {
      name: initialData?.name ?? '',
      goal: initialData?.goal ?? '',
      startDate: initialData?.startDate ?? '',
      endDate: initialData?.endDate ?? '',
      status: initialData?.status ?? 'planned',
    },
  })
  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-3 py-2">
        <TextField control={form.control} name="name" label="计划名称" required disabled={loading} />
        <TextareaField control={form.control} name="goal" label="计划目标" rows={2} disabled={loading} />
        <TextField control={form.control} name="startDate" label="开始日期" type="date" disabled={loading} />
        <TextField control={form.control} name="endDate" label="结束日期" type="date" disabled={loading} />
        <SelectField
          control={form.control}
          name="status"
          label="计划状态"
          options={pmCodeOptions('planStatus')}
          allowClear={false}
          disabled={loading}
        />
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="outline" onClick={onCancel}>取消</Button>
          <Button type="submit" disabled={loading}>{initialData ? '更新' : '创建'}</Button>
        </div>
      </form>
    </Form>
  )
}

export function ProjectPlansPanel({ projectId }: { projectId: string }) {
  const { data, isLoading, error } = useProjectPlans(projectId)
  const createPlan = useCreatePlan()
  const updatePlan = useUpdatePlan()
  const deletePlan = useDeletePlan()
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<PmPlanVO | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<PmPlanVO | null>(null)
  const plans = data?.data ?? []

  const submit = (values: Record<string, unknown>) => {
    const payload = {
      name: String(values.name ?? '').trim(),
      goal: values.goal ? String(values.goal).trim() : undefined,
      startDate: values.startDate ? String(values.startDate) : undefined,
      endDate: values.endDate ? String(values.endDate) : undefined,
      status: values.status ? String(values.status) : undefined,
    }
    if (editing) {
      void updatePlan.mutateAsync({ id: editing.id, data: { ...payload, version: editing.version } })
        .then(() => setFormOpen(false))
    } else {
      void createPlan.mutateAsync({ projectId, data: payload })
        .then(() => setFormOpen(false))
    }
  }

  return (
    <div className="space-y-3">
      <div className="flex justify-end">
        <Button
          size="sm"
          onClick={() => {
            setEditing(null)
            setFormOpen(true)
          }}
        >
          新建计划
        </Button>
      </div>
      {isLoading && <p className="text-sm text-muted-foreground">加载计划中...</p>}
      {error && <p className="text-sm text-destructive">{error.message}</p>}
      {plans.map((plan) => (
        <div key={plan.id} className={rowClass}>
          <div className="space-y-1">
            <p className="font-medium text-foreground">{plan.name}</p>
            <p className="text-muted-foreground">
              {pmCodeLabel('planStatus', plan.status)} · {plan.startDate || '—'} ~ {plan.endDate || '—'}
              {plan.goal ? ` · ${plan.goal}` : ''}
            </p>
          </div>
          <div className="flex gap-2">
            <Button
              size="sm"
              variant="outline"
              onClick={() => {
                setEditing(plan)
                setFormOpen(true)
              }}
            >
              编辑
            </Button>
            <Button size="sm" variant="ghost" onClick={() => setDeleteTarget(plan)}>
              删除
            </Button>
          </div>
        </div>
      ))}
      {!isLoading && plans.length === 0 && (
        <p className="text-sm text-muted-foreground">暂无计划</p>
      )}
      <Dialog open={formOpen} onOpenChange={setFormOpen}>
        <DialogContent className="max-w-xl">
          <DialogHeader>
            <DialogTitle>{editing ? '编辑计划' : '新建计划'}</DialogTitle>
          </DialogHeader>
          <PlanForm
            initialData={editing}
            onSubmit={submit}
            onCancel={() => setFormOpen(false)}
            loading={createPlan.isPending || updatePlan.isPending}
          />
        </DialogContent>
      </Dialog>
      <DeleteConfirmDialog<PmPlanVO>
        open={Boolean(deleteTarget)}
        onOpenChange={(open) => !open && setDeleteTarget(null)}
        target={deleteTarget}
        loading={deletePlan.isPending}
        getRecordName={(item) => item.name}
        onConfirm={async () => {
          if (!deleteTarget) return
          await deletePlan.mutateAsync({ id: deleteTarget.id, version: deleteTarget.version })
          setDeleteTarget(null)
        }}
      />
    </div>
  )
}

// ---------------- 成员与 owner ----------------

export function ProjectMembersPanel({
  projectId,
  projectVersion,
}: {
  projectId: string
  projectVersion?: number
}) {
  const { data, isLoading, error } = useProjectMembers(projectId)
  const roles = useAssignableProjectRoles()
  const updateRole = useUpdateMemberRole()
  const removeMember = useRemoveMember()
  const transferOwner = useTransferOwner()
  const members = useMemo(() => data?.data ?? [], [data])

  const roleOptions = useMemo(() => {
    if (roles.length) return roles
    const seen = new Map<string, PmProjectRoleOption>()
    members.forEach((m) => {
      if (!seen.has(m.roleId)) {
        seen.set(m.roleId, { id: m.roleId, roleName: projectRoleLabel(m.roleCode), roleCode: m.roleCode })
      }
    })
    return Array.from(seen.values()).filter((r) => r.roleCode !== 'project_owner')
  }, [roles, members])

  const [selectedRole, setSelectedRole] = useState<Record<string, string>>({})
  const [removeTarget, setRemoveTarget] = useState<PmProjectMemberVO | null>(null)
  const [newOwnerId, setNewOwnerId] = useState('')

  const transferableMembers = members.filter((m) => m.roleCode !== 'project_owner')

  return (
    <div className="space-y-3">
      {isLoading && <p className="text-sm text-muted-foreground">加载成员中...</p>}
      {error && <p className="text-sm text-destructive">{error.message}</p>}
      {members.map((member) => (
        <div key={member.id} className={rowClass}>
          <div className="space-y-1">
            <p className="font-medium text-foreground">
              {member.accountName || '未知成员'}
              <span className="ml-2 font-normal text-muted-foreground">
                {projectRoleLabel(member.roleCode, roles)}
              </span>
            </p>
            <p className="text-muted-foreground">加入时间：{pmDateTime(member.joinedAt)} · 版本 {member.version}</p>
          </div>
          {member.roleCode !== 'project_owner' && (
            <div className="flex items-center gap-2">
              <PmSelect
                ariaLabel={`修改 ${member.accountName || '成员'} 的角色`}
                className="h-8 text-xs"
                emptyLabel="选择新角色"
                value={selectedRole[member.id] ?? ''}
                onValueChange={(value) =>
                  setSelectedRole((prev) => ({ ...prev, [member.id]: value }))
                }
                options={roleOptions.map((role) => ({ value: role.id, label: role.roleName }))}
              />
              <Button
                size="sm"
                variant="outline"
                disabled={!selectedRole[member.id] || updateRole.isPending}
                onClick={() => {
                  const roleId = selectedRole[member.id]
                  void updateRole
                    .mutateAsync({
                      projectId,
                      memberId: member.id,
                      data: { version: member.version, roleId },
                    })
                    .then(() => setSelectedRole((prev) => ({ ...prev, [member.id]: '' })))
                }}
              >
                改角色
              </Button>
              <Button size="sm" variant="ghost" onClick={() => setRemoveTarget(member)}>
                移除
              </Button>
            </div>
          )}
        </div>
      ))}
      {!isLoading && members.length === 0 && (
        <p className="text-sm text-muted-foreground">暂无成员</p>
      )}

      <div className="rounded-(--radius-ui-btn) border bg-muted/20 p-3">
        <p className="mb-2 font-medium">转让项目负责人（仅当前 owner 可操作）</p>
        <div className="flex items-center gap-2">
          <PmSelect
            ariaLabel="新负责人"
            className="h-8 flex-1 text-xs"
            emptyLabel="选择当前项目成员"
            value={newOwnerId}
            onValueChange={setNewOwnerId}
            options={transferableMembers.map((member) => ({
              value: member.accountId,
              label: `${member.accountName || '未知成员'}（${projectRoleLabel(member.roleCode, roles)}）`,
            }))}
          />
          <Button
            size="sm"
            disabled={!newOwnerId || projectVersion === undefined || transferOwner.isPending}
            onClick={() => {
              if (projectVersion === undefined) return
              void transferOwner
                .mutateAsync({
                  projectId,
                  data: { version: projectVersion, newOwnerAccountId: newOwnerId },
                })
                .then(() => setNewOwnerId(''))
            }}
          >
            转让
          </Button>
        </div>
      </div>

      <DeleteConfirmDialog<PmProjectMemberVO>
        open={Boolean(removeTarget)}
        onOpenChange={(open) => !open && setRemoveTarget(null)}
        target={removeTarget}
        title="确认移出成员"
        loading={removeMember.isPending}
        getRecordName={(item) => item.accountName || '未知成员'}
        onConfirm={async () => {
          if (!removeTarget) return
          await removeMember.mutateAsync({
            projectId,
            memberId: removeTarget.id,
            version: removeTarget.version,
          })
          setRemoveTarget(null)
        }}
      />
    </div>
  )
}

// ---------------- 申请与邀请 ----------------

const inviteSchema = z.object({
  accountId: z.string().min(1, '请选择被邀请人'),
  targetRoleId: z.string().min(1, '目标项目角色不能为空'),
  expiresAt: z.string().min(1, '过期时间不能为空'),
  message: z.string().max(500, '邀请附言不能超过 500').optional(),
})
export type InviteFormData = z.infer<typeof inviteSchema>

export function InviteForm({
  projectId,
  roleOptions,
  onSubmit,
  onCancel,
  loading,
}: {
  projectId: string
  roleOptions: PmProjectRoleOption[]
  onSubmit: (data: InviteFormData) => void
  onCancel: () => void
  loading?: boolean
}) {
  const form = useForm<InviteFormData>({
    resolver: zodResolver(inviteSchema),
    defaultValues: { accountId: '', targetRoleId: '', expiresAt: '', message: '' },
  })
  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-3 py-2">
        <div className="space-y-1">
          <span className="text-sm font-medium">
            被邀请人 <span className="text-red-500">*</span>
          </span>
          <InviteCandidatePicker
            projectId={projectId}
            onChange={(nextAccountId) =>
              form.setValue('accountId', nextAccountId, { shouldValidate: true })
            }
            disabled={loading}
          />
          {form.formState.errors.accountId && (
            <p className="text-xs text-destructive">{form.formState.errors.accountId.message}</p>
          )}
        </div>
        <SelectField
          control={form.control}
          name="targetRoleId"
          label="目标角色"
          required
          options={roleOptions.map((r) => ({ label: r.roleName, value: r.id }))}
          placeholder="请选择项目角色（不可为 owner）"
          allowClear={false}
          disabled={loading}
        />
        <TextField control={form.control} name="expiresAt" label="过期时间" type="datetime-local" required disabled={loading} />
        <TextareaField control={form.control} name="message" label="邀请附言" rows={2} disabled={loading} />
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="outline" onClick={onCancel}>取消</Button>
          <Button type="submit" disabled={loading}>发送邀请</Button>
        </div>
      </form>
    </Form>
  )
}

export function ProjectJoinRequestsPanel({ projectId }: { projectId: string }) {
  const { data, isLoading, error } = useProjectJoinRequests(projectId)
  const roles = useAssignableProjectRoles()
  const applyJoin = useApplyJoin()
  const invite = useInviteMember()
  const decide = useDecideJoinRequest()
  const [applyMessage, setApplyMessage] = useState('')
  const [inviteOpen, setInviteOpen] = useState(false)
  const [decisionRoles, setDecisionRoles] = useState<Record<string, string>>({})
  const records = data?.data ?? []

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center gap-2 rounded-(--radius-ui-btn) border bg-muted/20 p-3">
        <Input
          aria-label="申请理由"
          className="h-8 max-w-sm text-xs"
          placeholder="申请理由（可选）"
          value={applyMessage}
          onChange={(e) => setApplyMessage(e.target.value)}
        />
        <Button
          size="sm"
          variant="outline"
          disabled={applyJoin.isPending}
          onClick={() => {
            void applyJoin
              .mutateAsync({ projectId, data: { message: applyMessage.trim() || undefined } })
              .then(() => setApplyMessage(''))
          }}
        >
          申请加入
        </Button>
        <Button size="sm" className="ml-auto" onClick={() => setInviteOpen(true)}>
          邀请加入
        </Button>
      </div>

      {isLoading && <p className="text-sm text-muted-foreground">加载申请与邀请中...</p>}
      {error && <p className="text-sm text-destructive">{error.message}</p>}
      {records.map((record: PmProjectMemberManageVO) => (
        <div key={record.id} className={rowClass}>
          <div className="space-y-1">
            <p className="font-medium text-foreground">
              {pmCodeLabel('joinType', record.type)} · {pmCodeLabel('joinStatus', record.status)} · {record.accountName || '未知成员'}
            </p>
            <p className="text-muted-foreground">
              {record.message || '无附言'} · 过期：{pmDateTime(record.expiresAt)} · 版本 {record.version}
            </p>
          </div>
          {record.status === 'pending' && (
            <div className="flex flex-wrap items-center gap-2">
              {record.type === 'apply' && roles.length > 0 && (
                <PmSelect
                  ariaLabel={`审批 ${record.accountName || '申请者'} 的角色`}
                  className="h-8 text-xs"
                  emptyLabel="默认项目成员"
                  value={decisionRoles[record.id] ?? ''}
                  onValueChange={(value) =>
                    setDecisionRoles((prev) => ({ ...prev, [record.id]: value }))
                  }
                  options={roles.map((role) => ({ value: role.id, label: role.roleName }))}
                />
              )}
              <Button
                size="sm"
                disabled={decide.isPending}
                onClick={() =>
                  void decide.mutateAsync({
                    id: record.id,
                    data: {
                      version: record.version,
                      status: 'approved',
                      targetRoleId: record.type === 'apply' ? decisionRoles[record.id] || undefined : undefined,
                    },
                  })
                }
              >
                通过
              </Button>
              <Button
                size="sm"
                variant="outline"
                disabled={decide.isPending}
                onClick={() =>
                  void decide.mutateAsync({
                    id: record.id,
                    data: { version: record.version, status: 'rejected' },
                  })
                }
              >
                拒绝
              </Button>
            </div>
          )}
        </div>
      ))}
      {!isLoading && records.length === 0 && (
        <p className="text-sm text-muted-foreground">暂无申请或邀请记录</p>
      )}

      <Dialog open={inviteOpen} onOpenChange={setInviteOpen}>
        <DialogContent className="max-w-xl">
          <DialogHeader>
            <DialogTitle>邀请加入项目</DialogTitle>
          </DialogHeader>
          {roles.length === 0 ? (
            <p className="text-sm text-muted-foreground">
              未获取到可授予的项目角色，请确认当前账户具备项目角色管理权限。
            </p>
          ) : (
            <InviteForm
              projectId={projectId}
              roleOptions={roles}
              loading={invite.isPending}
              onCancel={() => setInviteOpen(false)}
              onSubmit={(values) => {
                void invite
                  .mutateAsync({
                    projectId,
                    data: {
                      accountId: values.accountId.trim(),
                      targetRoleId: values.targetRoleId,
                      expiresAt: toApiDateTime(values.expiresAt) ?? '',
                      message: values.message?.trim() || undefined,
                    },
                  })
                  .then(() => setInviteOpen(false))
              }}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  )
}

// ---------------- 状态字典 ----------------

const statusSchema = z.object({
  code: z
    .string()
    .min(1, '状态 code 不能为空')
    .max(32, '状态 code 不能超过 32')
    .regex(/^[A-Za-z][A-Za-z0-9_-]*$/, '状态 code 须以字母开头，仅含字母/数字/下划线/连字符'),
  name: z.string().min(1, '状态名称不能为空').max(64, '状态名称不能超过 64'),
  color: z.string().max(32, '颜色长度不能超过 32').optional(),
  category: z.string().min(1, '语义分类不能为空'),
  sortOrder: z.number().int().optional(),
})
export type StatusFormData = z.infer<typeof statusSchema>

export function StatusForm({
  initialData,
  onSubmit,
  onCancel,
  loading,
}: {
  initialData?: PmTaskStateVO | null
  onSubmit: (data: StatusFormData) => void
  onCancel: () => void
  loading?: boolean
}) {
  const form = useForm<StatusFormData>({
    resolver: zodResolver(statusSchema),
    defaultValues: {
      code: initialData?.code ?? '',
      name: initialData?.name ?? '',
      color: initialData?.color ?? '',
      category: initialData?.category ?? 'todo',
      sortOrder: initialData?.sortOrder ?? 0,
    },
  })
  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-3 py-2">
        <TextField control={form.control} name="code" label="状态 code" required disabled={loading || Boolean(initialData)} />
        <TextField control={form.control} name="name" label="显示名" required disabled={loading} />
        <TextField control={form.control} name="color" label="显示色" placeholder="如 #3B82F6" disabled={loading} />
        <SelectField
          control={form.control}
          name="category"
          label="语义分类"
          required
          options={pmCodeOptions('stateCategory')}
          allowClear={false}
          disabled={loading}
        />
        <NumberField control={form.control} name="sortOrder" label="显示顺序" disabled={loading} />
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="outline" onClick={onCancel}>取消</Button>
          <Button type="submit" disabled={loading}>{initialData ? '更新' : '保存'}</Button>
        </div>
      </form>
    </Form>
  )
}

export function ProjectStatusesPanel({ projectId }: { projectId: string }) {
  const { data, isLoading, error } = useProjectStatuses(projectId)
  const createStatus = useCreateProjectStatus()
  const updateStatus = useUpdateProjectStatus()
  const deleteStatus = useDeleteProjectStatus()
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<PmTaskStateVO | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<PmTaskStateVO | null>(null)
  const states = [...(data?.data ?? [])].sort((a, b) => a.sortOrder - b.sortOrder)

  const submit = (values: StatusFormData) => {
    const payload = {
      name: values.name.trim(),
      color: values.color?.trim() || undefined,
      category: values.category,
      sortOrder: values.sortOrder,
    }
    if (editing) {
      void updateStatus
        .mutateAsync({ id: editing.id, data: { ...payload, version: editing.version } })
        .then(() => setFormOpen(false))
    } else {
      void createStatus
        .mutateAsync({ projectId, data: { ...payload, code: values.code.trim() } })
        .then(() => setFormOpen(false))
    }
  }

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <span className="text-xs text-muted-foreground">全局模板可同名覆盖；仅项目覆盖行支持修改与删除</span>
        <Button
          size="sm"
          onClick={() => {
            setEditing(null)
            setFormOpen(true)
          }}
        >
          新增/覆盖状态
        </Button>
      </div>
      {isLoading && <p className="text-sm text-muted-foreground">加载状态字典中...</p>}
      {error && <p className="text-sm text-destructive">{error.message}</p>}
      {states.map((state) => (
        <div key={state.id} className={rowClass}>
          <div className="flex items-center gap-2">
            <span
              className="h-2.5 w-2.5 rounded-full"
              style={{ backgroundColor: state.color || 'currentColor' }}
              aria-hidden="true"
            />
            <span className="font-medium text-foreground">{state.name}</span>
            <span className="font-mono text-muted-foreground">{state.code}</span>
            <span className="text-muted-foreground">
              {pmCodeLabel('stateCategory', state.category)} · 顺序 {state.sortOrder} ·{' '}
              {state.projectId ? '项目覆盖' : '全局模板'}
            </span>
          </div>
          {state.projectId && (
            <div className="flex gap-2">
              <Button
                size="sm"
                variant="outline"
                onClick={() => {
                  setEditing(state)
                  setFormOpen(true)
                }}
              >
                编辑
              </Button>
              <Button size="sm" variant="ghost" onClick={() => setDeleteTarget(state)}>
                删除
              </Button>
            </div>
          )}
        </div>
      ))}

      <Dialog open={formOpen} onOpenChange={setFormOpen}>
        <DialogContent className="max-w-xl">
          <DialogHeader>
            <DialogTitle>{editing ? '修改项目覆盖状态' : '新增/覆盖项目状态'}</DialogTitle>
          </DialogHeader>
          <StatusForm
            initialData={editing}
            onSubmit={submit}
            onCancel={() => setFormOpen(false)}
            loading={createStatus.isPending || updateStatus.isPending}
          />
        </DialogContent>
      </Dialog>

      <DeleteConfirmDialog<PmTaskStateVO>
        open={Boolean(deleteTarget)}
        onOpenChange={(open) => !open && setDeleteTarget(null)}
        target={deleteTarget}
        title="确认删除项目覆盖状态"
        description={deleteTarget ? `删除「${deleteTarget.name}」后将回退到全局同名状态。` : undefined}
        loading={deleteStatus.isPending}
        getRecordName={(item) => item.name}
        onConfirm={async () => {
          if (!deleteTarget) return
          await deleteStatus.mutateAsync({ id: deleteTarget.id, version: deleteTarget.version })
          setDeleteTarget(null)
        }}
      />
    </div>
  )
}
