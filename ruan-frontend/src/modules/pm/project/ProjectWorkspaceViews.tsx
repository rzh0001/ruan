'use client'

import { useMemo, useState } from 'react'
import { useRouter } from 'next/navigation'
import { Plus } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { DeleteConfirmDialog } from '@/components/DeleteConfirmDialog'
import { useAuthStore } from '@/stores/auth'
import { PmAvatar } from '@/modules/pm/PmAvatar'
import { PmSelect } from '@/modules/pm/PmSelect'
import { PmViewHead } from '@/modules/pm/PmViewHead'
import { pmCodeLabel, pmDateTimeShort, toApiDateTime } from '@/modules/pm/pm.shared'
import {
  projectRoleLabel,
  useApplyJoin,
  useAssignableProjectRoles,
  useCreatePlan,
  useCreateProjectStatus,
  useDecideJoinRequest,
  useDeletePlan,
  useDeleteProjectStatus,
  useInviteMember,
  useProjectDetail,
  useProjectJoinRequests,
  useProjectMembers,
  useProjectPlans,
  useProjectStatuses,
  useRemoveMember,
  useTransferOwner,
  useUpdateMemberRole,
  useUpdatePlan,
  useUpdateProjectStatus,
  type PmPlanVO,
  type PmProjectMemberVO,
  type PmProjectMemberManageVO,
  type PmProjectRoleOption,
  type PmTaskStateVO,
} from './project.data'
import {
  InviteForm,
  PlanForm,
  StatusForm,
  type InviteFormData,
  type StatusFormData,
} from './ProjectDetailPanels'

const tableClass = 'w-full border-collapse text-[11.5px] [&_tr:hover_td]:bg-muted/40'
const thClass =
  'whitespace-nowrap border-b border-border/60 px-2 py-[7px] text-left text-[10.5px] font-semibold text-muted-foreground/80'
const tdClass = 'border-b border-border/60 px-2 py-2 align-middle'
const cardClass = 'mx-4 mb-2 rounded-(--radius-ui-btn) border border-border px-3 py-2'
const linkBtn = 'text-[11px] text-primary hover:underline'
const dangerLinkBtn = 'text-[11px] text-destructive hover:underline'

// ---------------- 计划 ----------------

export function ProjectPlansView({ projectId }: { projectId: string }) {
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
      void updatePlan
        .mutateAsync({ id: editing.id, data: { ...payload, version: editing.version } })
        .then(() => setFormOpen(false))
    } else {
      void createPlan
        .mutateAsync({ projectId, data: payload })
        .then(() => setFormOpen(false))
    }
  }

  return (
    <div className="flex h-full flex-col">
      <PmViewHead
        title="计划"
        subtitle={`项目排期 · ${plans.length} 条`}
        actions={
          <Button
            size="sm"
            onClick={() => {
              setEditing(null)
              setFormOpen(true)
            }}
          >
            <Plus className="h-3.5 w-3.5" />
            新建计划
          </Button>
        }
      />
      <div className="min-h-0 flex-1 overflow-auto px-4 pb-2">
        {isLoading && <p className="text-sm text-muted-foreground">加载计划中...</p>}
        {error && <p className="text-sm text-destructive">{error.message}</p>}
        {!isLoading && plans.length > 0 && (
          <table className={tableClass}>
            <thead>
              <tr>
                <th className={thClass}>名称</th>
                <th className={thClass}>开始</th>
                <th className={thClass}>截止</th>
                <th className={thClass}>状态</th>
                <th className={thClass}>目标</th>
                <th className={thClass}>操作</th>
              </tr>
            </thead>
            <tbody>
              {plans.map((plan) => (
                <tr key={plan.id}>
                  <td className={tdClass}>
                    <span className="font-semibold text-foreground">{plan.name}</span>
                  </td>
                  <td className={tdClass}>{plan.startDate || '—'}</td>
                  <td className={tdClass}>{plan.endDate || '—'}</td>
                  <td className={tdClass}>
                    <span className="rounded-(--radius-ui-xs) border border-border px-1.5 py-px text-[10px] text-muted-foreground">
                      {pmCodeLabel('planStatus', plan.status)}
                    </span>
                  </td>
                  <td className={`${tdClass} max-w-[280px]`}>
                    {plan.goal ? (
                      <span className="line-clamp-1 text-muted-foreground">{plan.goal}</span>
                    ) : (
                      '—'
                    )}
                  </td>
                  <td className={tdClass}>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        className={linkBtn}
                        onClick={() => {
                          setEditing(plan)
                          setFormOpen(true)
                        }}
                      >
                        编辑
                      </button>
                      <button
                        type="button"
                        className={dangerLinkBtn}
                        onClick={() => setDeleteTarget(plan)}
                      >
                        删除
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {!isLoading && plans.length === 0 && (
          <p className="text-sm text-muted-foreground">暂无计划</p>
        )}
      </div>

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

// ---------------- 成员 ----------------

export function ProjectMembersView({ projectId }: { projectId: string }) {
  const { data, isLoading, error } = useProjectMembers(projectId)
  const detailQuery = useProjectDetail(projectId)
  const roles = useAssignableProjectRoles()
  const updateRole = useUpdateMemberRole()
  const removeMember = useRemoveMember()
  const transferOwner = useTransferOwner()
  const router = useRouter()
  const members = useMemo(() => data?.data ?? [], [data])
  const projectVersion = detailQuery.data?.data?.version

  const roleOptions = useMemo(() => {
    if (roles.length) return roles
    const seen = new Map<string, PmProjectRoleOption>()
    members.forEach((m) => {
      if (!seen.has(m.roleId)) {
        seen.set(m.roleId, {
          id: m.roleId,
          roleName: projectRoleLabel(m.roleCode),
          roleCode: m.roleCode,
        })
      }
    })
    return Array.from(seen.values()).filter((r) => r.roleCode !== 'project_owner')
  }, [roles, members])

  const [removeTarget, setRemoveTarget] = useState<PmProjectMemberVO | null>(null)
  const [transferTarget, setTransferTarget] = useState<PmProjectMemberVO | null>(null)

  return (
    <div className="flex h-full flex-col">
      <PmViewHead
        title="成员"
        subtitle={`${members.length} 人 · 含角色与 owner 转让`}
        actions={
          <Button
            size="sm"
            onClick={() => router.push(`/pm/project/${projectId}/join-requests`)}
          >
            <Plus className="h-3.5 w-3.5" />
            邀请成员
          </Button>
        }
      />
      <div className="min-h-0 flex-1 overflow-auto px-4 pb-2">
        {isLoading && <p className="text-sm text-muted-foreground">加载成员中...</p>}
        {error && <p className="text-sm text-destructive">{error.message}</p>}
        {!isLoading && members.length === 0 && (
          <p className="text-sm text-muted-foreground">暂无成员</p>
        )}
        {members.length > 0 && (
          <table className={tableClass}>
            <thead>
              <tr>
                <th className={thClass}>成员</th>
                <th className={thClass}>项目角色</th>
                <th className={thClass}>加入时间</th>
                <th className={thClass}>操作</th>
              </tr>
            </thead>
            <tbody>
              {members.map((member) => {
                const isOwner = member.roleCode === 'project_owner'
                return (
                  <tr key={member.id}>
                    <td className={tdClass}>
                      <div className="flex items-center gap-2">
                        <PmAvatar
                          name={member.accountName || member.accountId}
                          seed={member.accountId}
                          size={20}
                        />
                        <div className="min-w-0">
                          <div className="truncate font-medium text-foreground">
                            {member.accountName || member.accountId}
                          </div>
                          {member.accountName && (
                            <div className="max-w-[220px] truncate font-mono text-[10px] text-muted-foreground" title={member.accountId}>
                              {member.accountId}
                            </div>
                          )}
                        </div>
                      </div>
                    </td>
                    <td className={tdClass}>
                      {isOwner ? (
                        <span className="rounded-(--radius-ui-xs) bg-emerald-500/10 px-1.5 py-px text-[10px] font-medium text-emerald-600">
                          owner
                        </span>
                      ) : (
                        <PmSelect
                          ariaLabel={`修改 ${member.accountId} 的项目角色`}
                          className="h-6 min-w-[100px] text-[11px]"
                          value={member.roleId}
                          disabled={updateRole.isPending}
                          onValueChange={(roleId) => {
                            if (!roleId || roleId === member.roleId) return
                            void updateRole.mutateAsync({
                              projectId,
                              memberId: member.id,
                              data: { version: member.version, roleId },
                            })
                          }}
                          options={[
                            ...(!roleOptions.some((role) => role.id === member.roleId)
                              ? [{ value: member.roleId, label: projectRoleLabel(member.roleCode, roles) }]
                              : []),
                            ...roleOptions.map((role) => ({ value: role.id, label: role.roleName })),
                          ]}
                        />
                      )}
                    </td>
                    <td className={tdClass}>{pmDateTimeShort(member.joinedAt)}</td>
                    <td className={tdClass}>
                      <div className="flex gap-2">
                        {!isOwner && (
                          <button
                            type="button"
                            className={linkBtn}
                            onClick={() => setTransferTarget(member)}
                          >
                            转让 owner
                          </button>
                        )}
                        {!isOwner && (
                          <button
                            type="button"
                            className={dangerLinkBtn}
                            onClick={() => setRemoveTarget(member)}
                          >
                            移出
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
        <p className="mt-2 text-[10.5px] text-muted-foreground">
          角色选项来自系统项目角色列表（排除 owner）；转让负责人仅当前 owner 可操作。
        </p>
      </div>

      <DeleteConfirmDialog<PmProjectMemberVO>
        open={Boolean(removeTarget)}
        onOpenChange={(open) => !open && setRemoveTarget(null)}
        target={removeTarget}
        title="确认移出成员"
        loading={removeMember.isPending}
        getRecordName={(item) => item.accountId}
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

      <DeleteConfirmDialog<PmProjectMemberVO>
        open={Boolean(transferTarget)}
        onOpenChange={(open) => !open && setTransferTarget(null)}
        target={transferTarget}
        title="确认转让项目负责人"
        description={
          transferTarget
            ? `确定将项目负责人转让给「${transferTarget.accountId}」吗？原负责人将变为普通成员。`
            : undefined
        }
        loading={transferOwner.isPending}
        getRecordName={(item) => item.accountId}
        onConfirm={async () => {
          if (!transferTarget || projectVersion === undefined) return
          await transferOwner.mutateAsync({
            projectId,
            data: { version: projectVersion, newOwnerAccountId: transferTarget.accountId },
          })
          setTransferTarget(null)
        }}
      />
    </div>
  )
}

// ---------------- 申请与邀请 ----------------

export function ProjectJoinRequestsView({ projectId }: { projectId: string }) {
  const { data, isLoading, error } = useProjectJoinRequests(projectId)
  const roles = useAssignableProjectRoles()
  const applyJoin = useApplyJoin()
  const invite = useInviteMember()
  const decide = useDecideJoinRequest()
  const currentUserId = useAuthStore((state) => state.user?.id)
  const [applyMessage, setApplyMessage] = useState('')
  const [inviteOpen, setInviteOpen] = useState(false)
  const [decisionRoles, setDecisionRoles] = useState<Record<string, string>>({})
  const records = useMemo(() => data?.data ?? [], [data])
  const pendingApplies = records.filter(
    (record) => record.type === 'apply' && record.status === 'pending',
  )
  const invites = records.filter((record) => record.type === 'invite')

  const decideRecord = (record: PmProjectMemberManageVO, status: 'approved' | 'rejected') => {
    void decide.mutateAsync({
      id: record.id,
      data: {
        version: record.version,
        status,
        targetRoleId:
          status === 'approved' && record.type === 'apply'
            ? decisionRoles[record.id] || undefined
            : undefined,
      },
    })
  }

  return (
    <div className="flex h-full flex-col">
      <PmViewHead
        title="申请与邀请"
        subtitle={`待处理申请 ${pendingApplies.length} · 邀请记录 ${invites.length}`}
        actions={
          <Button size="sm" onClick={() => setInviteOpen(true)}>
            <Plus className="h-3.5 w-3.5" />
            邀请成员
          </Button>
        }
      />

      <div className="min-h-0 flex-1 overflow-auto pb-4">
        {isLoading && <p className="px-4 text-sm text-muted-foreground">加载申请与邀请中...</p>}
        {error && <p className="px-4 text-sm text-destructive">{error.message}</p>}

        <div className={cardClass}>
          <div className="mb-2 text-[11.5px] font-semibold text-foreground">申请加入本项目</div>
          <div className="flex flex-wrap items-center gap-1.5">
            <Input
              aria-label="申请理由"
              className="h-7 max-w-sm text-xs"
              placeholder="申请理由（可选）"
              value={applyMessage}
              onChange={(event) => setApplyMessage(event.target.value)}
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
              提交申请
            </Button>
          </div>
        </div>

        <div className={cardClass}>
          <div className="mb-2 text-[11.5px] font-semibold text-foreground">
            待处理申请{' '}
            <span className="font-normal text-muted-foreground">{pendingApplies.length}</span>
          </div>
          {pendingApplies.length === 0 ? (
            <p className="text-xs text-muted-foreground">暂无待处理申请</p>
          ) : (
            <table className={tableClass}>
              <thead>
                <tr>
                  <th className={thClass}>申请人</th>
                  <th className={thClass}>说明</th>
                  <th className={thClass}>类型</th>
                  <th className={thClass}>状态</th>
                  <th className={thClass}>时间</th>
                  <th className={thClass}>操作</th>
                </tr>
              </thead>
              <tbody>
                {pendingApplies.map((record) => (
                  <tr key={record.id}>
                    <td className={tdClass}>
                      <div className="flex items-center gap-1.5">
                        <PmAvatar
                          name={record.accountName || record.accountId}
                          seed={record.accountId}
                          size={18}
                        />
                        <div className="min-w-0">
                          <div className="truncate font-medium text-foreground">
                            {record.accountName || record.accountId}
                          </div>
                          {record.accountName && (
                            <div className="max-w-[180px] truncate font-mono text-[10px] text-muted-foreground" title={record.accountId}>
                              {record.accountId}
                            </div>
                          )}
                        </div>
                      </div>
                    </td>
                    <td className={tdClass}>{record.message || '—'}</td>
                    <td className={tdClass}>{pmCodeLabel('joinType', record.type)}</td>
                    <td className={tdClass}>
                      <span className="rounded-(--radius-ui-xs) bg-amber-500/10 px-1.5 py-px text-[10px] font-medium text-amber-600">
                        {pmCodeLabel('joinStatus', record.status)}
                      </span>
                    </td>
                    <td className={tdClass}>{pmDateTimeShort(record.created)}</td>
                    <td className={tdClass}>
                      <div className="flex flex-wrap items-center gap-2">
                        {roles.length > 0 && (
                          <PmSelect
                            ariaLabel={`审批 ${record.accountId} 的角色`}
                            className="h-6 min-w-[100px] text-[11px]"
                            emptyLabel="默认项目成员"
                            value={decisionRoles[record.id] ?? ''}
                            onValueChange={(value) =>
                              setDecisionRoles((prev) => ({ ...prev, [record.id]: value }))
                            }
                            options={roles.map((role) => ({ value: role.id, label: role.roleName }))}
                          />
                        )}
                        <button
                          type="button"
                          className={linkBtn}
                          disabled={decide.isPending}
                          onClick={() => decideRecord(record, 'approved')}
                        >
                          批准
                        </button>
                        <button
                          type="button"
                          className={dangerLinkBtn}
                          disabled={decide.isPending}
                          onClick={() => decideRecord(record, 'rejected')}
                        >
                          拒绝
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <div className={cardClass}>
          <div className="mb-2 text-[11.5px] font-semibold text-foreground">
            邀请记录 <span className="font-normal text-muted-foreground">{invites.length}</span>
          </div>
          {invites.length === 0 ? (
            <p className="text-xs text-muted-foreground">暂无邀请记录</p>
          ) : (
            <table className={tableClass}>
              <thead>
                <tr>
                  <th className={thClass}>被邀请人</th>
                  <th className={thClass}>邀请人</th>
                  <th className={thClass}>状态</th>
                  <th className={thClass}>时间</th>
                  <th className={thClass}>操作</th>
                </tr>
              </thead>
              <tbody>
                {invites.map((record) => (
                  <tr key={record.id}>
                    <td className={tdClass}>
                      <div className="flex items-center gap-1.5">
                        <PmAvatar
                          name={record.accountName || record.accountId}
                          seed={record.accountId}
                          size={18}
                        />
                        <div className="min-w-0">
                          <div className="truncate font-medium text-foreground">
                            {record.accountName || record.accountId}
                          </div>
                          {record.accountName && (
                            <div className="max-w-[180px] truncate font-mono text-[10px] text-muted-foreground" title={record.accountId}>
                              {record.accountId}
                            </div>
                          )}
                        </div>
                      </div>
                    </td>
                    <td className={tdClass}>
                      <span className="text-foreground">
                        {record.requestedByName || record.requestedBy || '—'}
                      </span>
                    </td>
                    <td className={tdClass}>
                      <span
                        className={
                          record.status === 'approved'
                            ? 'rounded-(--radius-ui-xs) bg-emerald-500/10 px-1.5 py-px text-[10px] font-medium text-emerald-600'
                            : record.status === 'rejected'
                              ? 'rounded-(--radius-ui-xs) bg-destructive/10 px-1.5 py-px text-[10px] font-medium text-destructive'
                              : 'rounded-(--radius-ui-xs) bg-muted px-1.5 py-px text-[10px] font-medium text-muted-foreground'
                        }
                      >
                        {pmCodeLabel('joinStatus', record.status)}
                      </span>
                    </td>
                    <td className={tdClass}>{pmDateTimeShort(record.created)}</td>
                    <td className={tdClass}>
                      {record.status === 'pending' && record.accountId === currentUserId && (
                        <div className="flex gap-2">
                          <button
                            type="button"
                            className={linkBtn}
                            disabled={decide.isPending}
                            onClick={() => decideRecord(record, 'approved')}
                          >
                            接受
                          </button>
                          <button
                            type="button"
                            className={dangerLinkBtn}
                            disabled={decide.isPending}
                            onClick={() => decideRecord(record, 'rejected')}
                          >
                            拒绝
                          </button>
                        </div>
                      )}
                      {record.status === 'pending' && record.accountId !== currentUserId && (
                        <span className="text-[10.5px] text-muted-foreground">等待被邀请人处理</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div className="mt-2 flex items-center gap-2">
            <Button size="sm" variant="outline" onClick={() => setInviteOpen(true)}>
              发送邀请
            </Button>
            <span className="text-[10.5px] text-muted-foreground">
              填写被邀请账户、目标项目角色与过期时间
            </span>
          </div>
        </div>
      </div>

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
              roleOptions={roles}
              loading={invite.isPending}
              onCancel={() => setInviteOpen(false)}
              onSubmit={(values: InviteFormData) => {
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

export function ProjectStatusesView({ projectId }: { projectId: string }) {
  const { data, isLoading, error } = useProjectStatuses(projectId)
  const createStatus = useCreateProjectStatus()
  const updateStatus = useUpdateProjectStatus()
  const deleteStatus = useDeleteProjectStatus()
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<PmTaskStateVO | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<PmTaskStateVO | null>(null)
  const states = useMemo(
    () => [...(data?.data ?? [])].sort((a, b) => a.sortOrder - b.sortOrder),
    [data],
  )
  const overrides = states.filter((state) => state.projectId === projectId)
  const globalTemplates = states.filter((state) => state.projectId === null)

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
    <div className="flex h-full flex-col">
      <PmViewHead
        title="状态字典"
        subtitle={`生效状态 ${states.length} 个 · 项目覆盖 ${overrides.length} 个`}
        actions={
          <Button
            size="sm"
            onClick={() => {
              setEditing(null)
              setFormOpen(true)
            }}
          >
            <Plus className="h-3.5 w-3.5" />
            新增状态覆盖
          </Button>
        }
      />
      <div className="min-h-0 flex-1 overflow-auto pb-4">
        {isLoading && <p className="px-4 text-sm text-muted-foreground">加载状态字典中...</p>}
        {error && <p className="px-4 text-sm text-destructive">{error.message}</p>}

        <div className={cardClass}>
          <div className="mb-2 text-[11.5px] font-semibold text-foreground">
            项目覆盖 <span className="font-normal text-muted-foreground">{overrides.length}</span>
          </div>
          {overrides.length === 0 ? (
            <p className="text-xs text-muted-foreground">暂无项目覆盖，全部使用全局模板</p>
          ) : (
            <table className={tableClass}>
              <thead>
                <tr>
                  <th className={thClass}>名称</th>
                  <th className={thClass}>颜色</th>
                  <th className={thClass}>分类</th>
                  <th className={thClass}>顺序</th>
                  <th className={thClass}>操作</th>
                </tr>
              </thead>
              <tbody>
                {overrides.map((state) => (
                  <tr key={state.id}>
                    <td className={tdClass}>
                      <span className="font-semibold text-foreground">{state.name}</span>
                      <span className="ml-1.5 font-mono text-[10.5px] text-muted-foreground">
                        {state.code}
                      </span>
                    </td>
                    <td className={tdClass}>
                      <span className="inline-flex items-center gap-1.5">
                        <span
                          className="h-2.5 w-2.5 rounded-(--radius-ui-xs)"
                          style={{ backgroundColor: state.color || 'currentColor' }}
                          aria-hidden="true"
                        />
                        <span className="font-mono text-[10.5px]">{state.color || '—'}</span>
                      </span>
                    </td>
                    <td className={tdClass}>{pmCodeLabel('stateCategory', state.category)}</td>
                    <td className={tdClass}>{state.sortOrder}</td>
                    <td className={tdClass}>
                      <div className="flex gap-2">
                        <button
                          type="button"
                          className={linkBtn}
                          onClick={() => {
                            setEditing(state)
                            setFormOpen(true)
                          }}
                        >
                          编辑
                        </button>
                        <button
                          type="button"
                          className={dangerLinkBtn}
                          onClick={() => setDeleteTarget(state)}
                        >
                          删除覆盖
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <div className={cardClass}>
          <div className="mb-2 text-[11.5px] font-semibold text-foreground">
            全局模板（未覆盖，只读）{' '}
            <span className="font-normal text-muted-foreground">{globalTemplates.length}</span>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {globalTemplates.map((state) => (
              <span
                key={state.id}
                className="inline-flex items-center gap-1.5 rounded-(--radius-ui-xs) border border-border px-1.5 py-0.5 text-[10.5px] text-muted-foreground"
              >
                <span
                  className="h-2 w-2 rounded-full"
                  style={{ backgroundColor: state.color || 'currentColor' }}
                  aria-hidden="true"
                />
                {state.name}
              </span>
            ))}
            {globalTemplates.length === 0 && (
              <span className="text-xs text-muted-foreground">暂无全局模板状态</span>
            )}
          </div>
        </div>
      </div>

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
