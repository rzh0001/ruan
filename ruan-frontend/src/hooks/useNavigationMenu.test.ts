import { describe, expect, it } from '@jest/globals'

import { getMenuBreadcrumb } from './useNavigationMenu'
import type { SysMenuTreeVO } from '@/modules/system/sysMenu/sysMenu.data'

const tree: SysMenuTreeVO[] = [
  {
    id: 'root',
    appId: 'app-pm',
    menuName: '项目管理',
    path: '/pm',
    children: [
      { id: 'project', appId: 'app-pm', parentId: 'root', menuName: '项目列表', path: '/pm/project' },
      { id: 'task', appId: 'app-pm', parentId: 'root', menuName: '任务看板', path: '/pm/task' },
    ],
  },
]

describe('getMenuBreadcrumb 最长前缀匹配', () => {
  it('精确匹配返回祖先链', () => {
    expect(getMenuBreadcrumb(tree, '/pm/task').map((m) => m.menuName)).toEqual([
      '项目管理',
      '任务看板',
    ])
  })

  it('动态子路由按最长前缀命中对应菜单', () => {
    expect(getMenuBreadcrumb(tree, '/pm/task/123').map((m) => m.menuName)).toEqual([
      '项目管理',
      '任务看板',
    ])
  })

  it('未命中返回空数组', () => {
    expect(getMenuBreadcrumb(tree, '/system/account')).toEqual([])
  })
})
