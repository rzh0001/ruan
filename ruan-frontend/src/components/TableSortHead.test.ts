import { describe, expect, it } from '@jest/globals'
import { nextSortState, sortRowsByKey, sortTreeByKey } from './TableSortHead'

describe('nextSortState', () => {
  it('cycles ascending → descending → none, and resets when column changes', () => {
    expect(nextSortState(null, 'name')).toEqual({ key: 'name', direction: 'asc' })
    expect(nextSortState({ key: 'name', direction: 'asc' }, 'name')).toEqual({ key: 'name', direction: 'desc' })
    expect(nextSortState({ key: 'name', direction: 'desc' }, 'name')).toBeNull()
    expect(nextSortState({ key: 'name', direction: 'asc' }, 'code')).toEqual({ key: 'code', direction: 'asc' })
  })
})

describe('sortRowsByKey', () => {
  const rows = [
    { name: '用户管理', sortOrder: 2 },
    { name: '角色管理', sortOrder: 1 },
    { name: '部门管理', sortOrder: 3 },
  ]

  it('sorts numbers and strings without mutating input', () => {
    expect(sortRowsByKey(rows, { key: 'sortOrder', direction: 'asc' }).map(r => r.name)).toEqual([
      '角色管理', '用户管理', '部门管理',
    ])
    expect(sortRowsByKey(rows, { key: 'name', direction: 'asc' }).map(r => r.sortOrder)).toEqual([
      3, 1, 2,
    ])
    expect(rows[0].name).toBe('用户管理')
  })

  it('returns the original array when no sort is active', () => {
    expect(sortRowsByKey(rows, null)).toBe(rows)
  })
})

describe('sortTreeByKey', () => {
  const tree = [
    { id: 'b', name: '用户管理', children: [{ id: 'b2', name: '新增', children: undefined }] },
    { id: 'a', name: '部门管理', children: [{ id: 'a2', name: '编辑', children: undefined }] },
  ]

  it('sorts every level and keeps parent-child relationships', () => {
    const sorted = sortTreeByKey(tree, { key: 'name', direction: 'asc' })
    expect(sorted.map(n => n.id)).toEqual(['a', 'b'])
    expect(sorted[0].children?.[0].id).toBe('a2')
    expect(sorted[1].children?.[0].id).toBe('b2')
    expect(tree[0].id).toBe('b')
  })
})
