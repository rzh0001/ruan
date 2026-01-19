import { describe, it, expect } from '@jest/globals'
import { createRouteMenuMap, findMenuByPath, getMenuBreadcrumb } from '../../hooks/useNavigationMenu'
import type { SysMenuTreeVO } from '@/modules/system/sysMenu/sysMenu.types'

// 模拟菜单数据
const mockMenuTree: SysMenuTreeVO[] = [
  {
    id: 1,
    menuName: '首页',
    path: '/dashboard',
    icon: 'Home',
    title: '首页',
    menuType: 2,
    status: 1,
    isHidden: 0,
    sortOrder: 1,
  },
  {
    id: 2,
    menuName: '系统管理',
    path: '/system',
    icon: 'Shield',
    title: '系统管理',
    menuType: 1,
    status: 1,
    isHidden: 0,
    sortOrder: 2,
    children: [
      {
        id: 11,
        menuName: '账户管理',
        path: '/system/account',
        icon: 'Users',
        title: '账户管理',
        menuType: 2,
        status: 1,
        isHidden: 0,
        sortOrder: 1,
        parentId: 2,
      },
      {
        id: 12,
        menuName: '角色管理',
        path: '/system/role',
        icon: 'Shield',
        title: '角色管理',
        menuType: 2,
        status: 1,
        isHidden: 0,
        sortOrder: 2,
        parentId: 2,
      },
    ],
  },
]

describe('useNavigationMenu utils', () => {
  describe('createRouteMenuMap', () => {
    it('should create correct route to menu mapping', () => {
      const routeMap = createRouteMenuMap(mockMenuTree)
      
      expect(routeMap.size).toBe(4)
      expect(routeMap.get('/dashboard')?.menuName).toBe('首页')
      expect(routeMap.get('/system')?.menuName).toBe('系统管理')
      expect(routeMap.get('/system/account')?.menuName).toBe('账户管理')
      expect(routeMap.get('/system/role')?.menuName).toBe('角色管理')
    })

    it('should handle empty or invalid menu tree', () => {
      expect(createRouteMenuMap([]).size).toBe(0)
      expect(createRouteMenuMap(null as any).size).toBe(0)
      expect(createRouteMenuMap(undefined as any).size).toBe(0)
    })
  })

  describe('findMenuByPath', () => {
    it('should find menu by exact path', () => {
      const menu = findMenuByPath(mockMenuTree, '/system/account')
      expect(menu?.menuName).toBe('账户管理')
    })

    it('should return null for non-existent path', () => {
      const menu = findMenuByPath(mockMenuTree, '/non-existent')
      expect(menu).toBeNull()
    })

    it('should find top-level menu', () => {
      const menu = findMenuByPath(mockMenuTree, '/dashboard')
      expect(menu?.menuName).toBe('首页')
    })

    it('should handle empty or invalid menu tree', () => {
      expect(findMenuByPath([], '/dashboard')).toBeNull()
      expect(findMenuByPath(null as any, '/dashboard')).toBeNull()
      expect(findMenuByPath(undefined as any, '/dashboard')).toBeNull()
    })
  })

  describe('getMenuBreadcrumb', () => {
    it('should return correct breadcrumb for nested menu', () => {
      const breadcrumb = getMenuBreadcrumb(mockMenuTree, '/system/account')
      
      expect(breadcrumb).toHaveLength(2)
      expect(breadcrumb[0].menuName).toBe('系统管理')
      expect(breadcrumb[1].menuName).toBe('账户管理')
    })

    it('should return single item breadcrumb for top-level menu', () => {
      const breadcrumb = getMenuBreadcrumb(mockMenuTree, '/dashboard')
      
      expect(breadcrumb).toHaveLength(1)
      expect(breadcrumb[0].menuName).toBe('首页')
    })

    it('should return empty array for non-existent path', () => {
      const breadcrumb = getMenuBreadcrumb(mockMenuTree, '/non-existent')
      expect(breadcrumb).toHaveLength(0)
    })

    it('should handle empty or invalid menu tree', () => {
      expect(getMenuBreadcrumb([], '/dashboard')).toHaveLength(0)
      expect(getMenuBreadcrumb(null as any, '/dashboard')).toHaveLength(0)
      expect(getMenuBreadcrumb(undefined as any, '/dashboard')).toHaveLength(0)
    })
  })
})