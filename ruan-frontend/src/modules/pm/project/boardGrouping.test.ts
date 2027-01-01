import { describe, expect, it } from '@jest/globals'

import type { PmTaskVO } from '@/modules/pm/task/task.data'
import {
  buildBoardGroups,
  filterBoardTasks,
  UNASSIGNED_GROUP_KEY,
  UNPLANNED_GROUP_KEY,
} from './boardGrouping'
import type { PmPlanVO, PmProjectMemberVO, PmTaskStateVO } from './project.data'

const states: PmTaskStateVO[] = [
  { id: 's1', projectId: null, code: 'todo', name: '待办', category: 'todo', sortOrder: 1, version: 0 },
  { id: 's2', projectId: null, code: 'done', name: '已完成', category: 'done', sortOrder: 9, version: 0 },
]

const members: PmProjectMemberVO[] = [
  { id: 'm1', projectId: 'p1', accountId: 'acc-a', roleId: 'r1', roleCode: 'project_member', version: 1, accountName: '成员甲' },
  { id: 'm2', projectId: 'p1', accountId: 'acc-b', roleId: 'r1', roleCode: 'project_member', version: 1, accountName: '成员乙' },
]

const plans: PmPlanVO[] = [
  { id: 'plan-1', projectId: 'p1', name: '迭代一', status: 'active', version: 1 },
  { id: 'plan-2', projectId: 'p1', name: '迭代二', status: 'active', version: 1 },
]

function makeTask(partial: Partial<PmTaskVO> & { id: string }): PmTaskVO {
  return {
    projectId: 'p1',
    num: 1,
    key: `P-${partial.id}`,
    type: 'task',
    title: partial.id,
    status: 'todo',
    priority: 3,
    version: 1,
    ...partial,
  }
}

const baseInput = { states, members, plans }

describe('buildBoardGroups 看板分组聚合', () => {
  it('按状态分组：保持状态字典驱动列，未配置状态不额外建列', () => {
    const tasks = [
      makeTask({ id: 't1', status: 'done' }),
      makeTask({ id: 't2', status: 'todo' }),
      makeTask({ id: 't3', status: 'custom-unknown' }),
    ]
    const groups = buildBoardGroups({
      ...baseInput,
      groupBy: 'status',
      filteredTasks: tasks,
      allTasks: tasks,
    })
    expect(groups.map((g) => [g.key, g.title])).toEqual([
      ['todo', '待办'],
      ['done', '已完成'],
    ])
    expect(groups[0].items.map((t) => t.id)).toEqual(['t2'])
    expect(groups[1].items.map((t) => t.id)).toEqual(['t1'])
  })

  it('按执行人分组：包含全部项目成员与未分配列，空成员列保留，非成员执行人补列不丢任务', () => {
    const allTasks = [
      makeTask({ id: 't1', assigneeId: 'acc-a', assigneeName: '成员甲' }),
      makeTask({ id: 't2', assigneeId: null, assigneeName: null }),
      makeTask({ id: 't3', assigneeId: 'acc-out', assigneeName: '外部执行人' }),
    ]
    const groups = buildBoardGroups({
      ...baseInput,
      groupBy: 'assignee',
      filteredTasks: allTasks,
      allTasks,
    })
    expect(groups.map((g) => [g.key, g.title])).toEqual([
      ['acc-a', '成员甲'],
      ['acc-b', '成员乙'],
      ['acc-out', '外部执行人'],
      [UNASSIGNED_GROUP_KEY, '未分配'],
    ])
    expect(groups[0].items.map((t) => t.id)).toEqual(['t1'])
    expect(groups[1].items).toHaveLength(0)
    expect(groups[2].items.map((t) => t.id)).toEqual(['t3'])
    expect(groups[3].items.map((t) => t.id)).toEqual(['t2'])
    expect(groups[3].isFallback).toBe(true)
  })

  it('按计划分组：包含全部计划与未归属计划列，未知 planId 补列不丢任务', () => {
    const allTasks = [
      makeTask({ id: 't1', planId: 'plan-2' }),
      makeTask({ id: 't2', planId: null }),
      makeTask({ id: 't3', planId: 'plan-gone' }),
    ]
    const groups = buildBoardGroups({
      ...baseInput,
      groupBy: 'plan',
      filteredTasks: allTasks,
      allTasks,
    })
    expect(groups.map((g) => [g.key, g.title])).toEqual([
      ['plan-1', '迭代一'],
      ['plan-2', '迭代二'],
      ['plan-gone', '未知计划'],
      [UNPLANNED_GROUP_KEY, '未归属计划'],
    ])
    expect(groups[0].items).toHaveLength(0)
    expect(groups[1].items.map((t) => t.id)).toEqual(['t1'])
    expect(groups[2].items.map((t) => t.id)).toEqual(['t3'])
    expect(groups[3].items.map((t) => t.id)).toEqual(['t2'])
  })

  it('筛选后空分组仍保留：列集合由成员/计划决定，列内卡片来自 filteredTasks', () => {
    const allTasks = [makeTask({ id: 't1', assigneeId: 'acc-a' })]
    const groups = buildBoardGroups({
      ...baseInput,
      groupBy: 'assignee',
      filteredTasks: [],
      allTasks,
    })
    expect(groups.map((g) => g.key)).toEqual([
      'acc-a',
      'acc-b',
      UNASSIGNED_GROUP_KEY,
    ])
    expect(groups.every((g) => g.items.length === 0)).toBe(true)
  })
})

describe('filterBoardTasks 组合筛选', () => {
  const tasks = [
    makeTask({ id: 't1', assigneeId: 'acc-a', priority: 2, planId: 'plan-1', type: 'bug' }),
    makeTask({ id: 't2', assigneeId: 'acc-a', priority: 3, planId: 'plan-1', type: 'task' }),
    makeTask({ id: 't3', assigneeId: 'acc-b', priority: 2, planId: 'plan-2', type: 'bug' }),
  ]

  it('四项筛选叠加生效，不修改原数组', () => {
    const result = filterBoardTasks(tasks, {
      assigneeId: 'acc-a',
      priority: '2',
      planId: 'plan-1',
      type: 'bug',
    })
    expect(result.map((t) => t.id)).toEqual(['t1'])
    expect(tasks).toHaveLength(3)
  })

  it('全部筛选为空时返回全部任务', () => {
    expect(
      filterBoardTasks(tasks, { assigneeId: '', priority: '', planId: '', type: '' }),
    ).toHaveLength(3)
  })
})
