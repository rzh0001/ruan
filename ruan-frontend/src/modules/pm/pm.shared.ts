/**
 * PM 模块共享常量与展示辅助。
 *
 * 权限码与 V28 种子逐项对齐；业务码值标签集中配置，
 * 任务状态名称/颜色不从前端硬编码，统一取自 /api/pm/project/{projectId}/statuses。
 */

export { toApiDateTime, toLocalDateTime } from '@/modules/commons/utils/date-utils'

export const PM_PERMISSIONS = {
  MODULE_ACCESS: 'pm:module:access',
  PROJECT_CREATE: 'pm:project:create',
  PROJECT_MANAGE: 'pm:project:manage',
  PROJECT_UPDATE: 'pm:project:update',
  TASK_READ: 'pm:task:read',
  TASK_CREATE: 'pm:task:create',
  TASK_COMMENT: 'pm:task:comment',
  TASK_EDIT: 'pm:task:edit',
  TASK_DELETE: 'pm:task:delete',
  TASK_VERIFY: 'pm:task:verify',
  STANDARD_READ: 'pm:standard:read',
  STANDARD_CREATE: 'pm:standard:create',
  STANDARD_UPDATE: 'pm:standard:update',
  STANDARD_DELETE: 'pm:standard:delete',
  CASE_READ: 'pm:case:read',
  CASE_CREATE: 'pm:case:create',
  CASE_UPDATE: 'pm:case:update',
  CASE_DELETE: 'pm:case:delete',
  ATTACHMENT_UPLOAD: 'pm:attachment:upload',
  ATTACHMENT_READ: 'pm:attachment:read',
  ATTACHMENT_DELETE: 'pm:attachment:delete',
  BADCASE_READ: 'pm:badcase:read',
  BADCASE_CREATE: 'pm:badcase:create',
  BADCASE_UPDATE: 'pm:badcase:update',
  BADCASE_DELETE: 'pm:badcase:delete',
  MEMBER_READ: 'pm:member:read',
  MEMBER_INVITE: 'pm:member:invite',
  MEMBER_APPROVE: 'pm:member:approve',
  MEMBER_UPDATE: 'pm:member:update',
  MEMBER_REMOVE: 'pm:member:remove',
  PLAN_CREATE: 'pm:plan:create',
  PLAN_UPDATE: 'pm:plan:update',
  PLAN_DELETE: 'pm:plan:delete',
} as const

/** 业务码 → 中文标签的统一配置表 */
export type CodeLabels = Readonly<Record<string, string>>
export type PmCodeGroup =
  | 'taskType'
  | 'priority'
  | 'stateCategory'
  | 'planStatus'
  | 'joinType'
  | 'joinStatus'
  | 'projectRole'
  | 'standardStatus'
  | 'badcaseSource'
  | 'badcaseCategory'
  | 'badcaseStatus'
  | 'activityOperation'
  | 'actorType'
  | 'ownerType'

export const PM_CODE_LABELS: Record<PmCodeGroup, CodeLabels> = {
  taskType: {
    epic: '史诗',
    story: '用户故事',
    task: '任务',
    bug: '缺陷',
    subtask: '子任务',
  },
  priority: {
    1: '最高',
    2: '高',
    3: '中',
    4: '低',
    5: '最低',
  },
  stateCategory: {
    todo: '待处理',
    active: '进行中',
    done: '已完成',
  },
  planStatus: {
    planned: '待开始',
    active: '进行中',
    closed: '已关闭',
  },
  joinType: {
    apply: '申请加入',
    invite: '邀请加入',
  },
  joinStatus: {
    pending: '待处理',
    approved: '已通过',
    rejected: '已拒绝',
    expired: '已过期',
  },
  projectRole: {
    project_owner: '项目负责人',
    project_admin: '项目管理员',
    project_member: '项目成员',
  },
  standardStatus: {
    pending: '待验证',
    passed: '已通过',
    failed: '未通过',
  },
  badcaseSource: {
    frontend: '前端',
    backend: '后端',
    client: '客户端',
    docs: '文档',
    test: '测试',
    other: '其它',
  },
  badcaseCategory: {
    requirement: '需求理解',
    implementation: '实现',
    test_gap: '测试缺口',
    edge_case: '边界场景',
    convention: '规范约定',
    other: '其它',
  },
  badcaseStatus: {
    open: '待处理',
    processed: '已处理',
    checklist: '检查项',
  },
  activityOperation: {
    comment: '评论',
    attachment: '附件',
    edit: '编辑',
    system: '系统',
  },
  actorType: {
    user: '用户',
    agent: 'Agent',
    system: '系统',
  },
  ownerType: {
    activity: '活动',
    task: '任务',
    standard: '验收标准',
  },
}

/** 统一标签取值；未知码原样回显，避免空列。 */
export function pmCodeLabel(
  group: PmCodeGroup,
  code?: string | number | null,
): string {
  if (code === undefined || code === null || code === '') return '—'
  return PM_CODE_LABELS[group][String(code)] ?? String(code)
}

/** 下拉选项生成：统一由配置表派生，避免页面内重复手写选项列表。 */
export function pmCodeOptions(
  group: PmCodeGroup,
): { label: string; value: string }[] {
  return Object.entries(PM_CODE_LABELS[group]).map(([value, label]) => ({
    label,
    value,
  }))
}

/** 把后端日期字段规整为可显示的 yyyy-MM-dd HH:mm:ss（空值回退为 '—'） */
export function pmDateTime(value?: string | null): string {
  return value ? value.replace('T', ' ') : '—'
}

/** 列表列用的紧凑时间 yyyy-MM-dd HH:mm（完整秒数在详情弹窗展示） */
export function pmDateTimeShort(value?: string | null): string {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

/** 侧栏/列表用的更紧凑时间 MM-DD HH:mm */
export function pmTimeCompact(value?: string | null): string {
  return value ? value.replace('T', ' ').slice(5, 16) : '—'
}

/** 取名称首字符作为头像占位（中文取首字，英文转大写） */
export function pmInitial(name?: string | null): string {
  const trimmed = (name ?? '').trim()
  return trimmed ? trimmed.slice(0, 1).toUpperCase() : '?'
}

const PM_ACCENT_COLORS = ['#5e6ad2', '#2da872', '#d99a2b', '#3b82f6', '#8b5cf6', '#d94848'] as const

/** 按项目/账户标识派生稳定展示色（仅用于无后端颜色字段的项目圆点与头像） */
export function pmHashColor(seed?: string | null): string {
  if (!seed) return PM_ACCENT_COLORS[0]
  let hash = 0
  for (let i = 0; i < seed.length; i += 1) {
    hash = (hash * 31 + seed.charCodeAt(i)) >>> 0
  }
  return PM_ACCENT_COLORS[hash % PM_ACCENT_COLORS.length]
}

/** 优先级图形符号（配合 title 提供中文标签） */
export function pmPriorityGlyph(priority?: number | null): string {
  switch (priority) {
    case 1:
      return '▲▲▲'
    case 2:
      return '▲▲'
    case 3:
      return '▲'
    case 4:
      return '▽'
    case 5:
      return '▽▽'
    default:
      return '—'
  }
}
