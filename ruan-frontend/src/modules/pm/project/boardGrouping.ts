import type { PmTaskVO } from '@/modules/pm/task/task.data'
import type { PmPlanVO, PmProjectMemberVO, PmTaskStateVO } from './project.data'

export type PmBoardGroupBy = 'status' | 'assignee' | 'plan'

export const PM_BOARD_GROUP_OPTIONS: { value: PmBoardGroupBy; label: string }[] = [
  { value: 'status', label: '按状态' },
  { value: 'assignee', label: '按执行人' },
  { value: 'plan', label: '按计划' },
]

/** 未分配执行人 / 未归属计划兜底列 key（哨兵值不与 UUID 冲突） */
export const UNASSIGNED_GROUP_KEY = '__unassigned__'
export const UNPLANNED_GROUP_KEY = '__unplanned__'

export interface PmBoardGroup {
  /** 列唯一标识：状态 code、成员 accountId、计划 id 或兜底哨兵 */
  key: string
  title: string
  /** 仅按状态分组存在：列对应的状态字典项 */
  state?: PmTaskStateVO
  /** 执行人列成员 ID（头像 seed 用） */
  accountId?: string
  /** 是否为「未分配 / 未归属计划」兜底列 */
  isFallback?: boolean
  items: PmTaskVO[]
}

export interface BuildBoardGroupsInput {
  groupBy: PmBoardGroupBy
  /** 已按 sortOrder 排序的项目生效状态字典 */
  states: PmTaskStateVO[]
  members: PmProjectMemberVO[]
  plans: PmPlanVO[]
  /** 当前筛选条件下的任务（决定列内卡片） */
  filteredTasks: PmTaskVO[]
  /** 当前已加载的全部任务（用于补充不在成员/计划列表中的执行人/计划列，避免筛选项切换时列抖动） */
  allTasks: PmTaskVO[]
}

export function filterBoardTasks(
  tasks: PmTaskVO[],
  filters: { assigneeId: string; priority: string; planId: string; type: string },
): PmTaskVO[] {
  return tasks.filter((task) => {
    if (filters.assigneeId && task.assigneeId !== filters.assigneeId) return false
    if (filters.priority && String(task.priority) !== filters.priority) return false
    if (filters.planId && task.planId !== filters.planId) return false
    if (filters.type && task.type !== filters.type) return false
    return true
  })
}

export function buildBoardGroups(input: BuildBoardGroupsInput): PmBoardGroup[] {
  const { groupBy, states, members, plans, filteredTasks, allTasks } = input

  if (groupBy === 'status') {
    return states.map((state) => ({
      key: state.code,
      title: state.name,
      state,
      items: filteredTasks.filter((task) => task.status === state.code),
    }))
  }

  if (groupBy === 'assignee') {
    const columns: PmBoardGroup[] = []
    const seen = new Set<string>()
    for (const member of members) {
      if (!member.accountId || seen.has(member.accountId)) continue
      seen.add(member.accountId)
      columns.push({
        key: member.accountId,
        accountId: member.accountId,
        title: member.accountName || '未知成员',
        items: [],
      })
    }
    // 已移出成员或成员接口未覆盖但任务上存在的执行人，补充为独立列，避免任务丢失
    for (const task of allTasks) {
      if (!task.assigneeId || seen.has(task.assigneeId)) continue
      seen.add(task.assigneeId)
      columns.push({
        key: task.assigneeId,
        accountId: task.assigneeId,
        title: task.assigneeName || '未知成员',
        items: [],
      })
    }
    columns.push({
      key: UNASSIGNED_GROUP_KEY,
      title: '未分配',
      isFallback: true,
      items: [],
    })
    for (const column of columns) {
      column.items =
        column.key === UNASSIGNED_GROUP_KEY
          ? filteredTasks.filter((task) => !task.assigneeId)
          : filteredTasks.filter((task) => task.assigneeId === column.key)
    }
    return columns
  }

  const columns: PmBoardGroup[] = []
  const seen = new Set<string>()
  for (const plan of plans) {
    if (!plan.id || seen.has(plan.id)) continue
    seen.add(plan.id)
    columns.push({ key: plan.id, title: plan.name, items: [] })
  }
  for (const task of allTasks) {
    if (!task.planId || seen.has(task.planId)) continue
    seen.add(task.planId)
    columns.push({ key: task.planId, title: '未知计划', items: [] })
  }
  columns.push({
    key: UNPLANNED_GROUP_KEY,
    title: '未归属计划',
    isFallback: true,
    items: [],
  })
  for (const column of columns) {
    column.items =
      column.key === UNPLANNED_GROUP_KEY
        ? filteredTasks.filter((task) => !task.planId)
        : filteredTasks.filter((task) => task.planId === column.key)
  }
  return columns
}
