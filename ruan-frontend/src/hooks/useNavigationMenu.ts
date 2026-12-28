'use client'

import { useQuery } from '@tanstack/react-query'
import { sysMenuApi } from '@/modules/system/sysMenu/sysMenu.data'
import type { SysMenuTreeVO } from '@/modules/system/sysMenu/sysMenu.data'

/**
 * 导航菜单Hook
 * 按应用编码获取当前用户可见的前端导航菜单数据；不传 appCode 时后端默认 ruan-admin
 */
export function useNavigationMenu(appCode?: string) {
  return useQuery({
    queryKey: ['navigation-menu', appCode ?? 'ruan-admin'],
    queryFn: async () => {
      const response = await sysMenuApi.getNavigationTree(appCode)
      return response.data // 返回响应数据而不是整个响应对象
    },
    staleTime: 5 * 60 * 1000, // 5分钟内不重新请求（菜单数据相对稳定）
    gcTime: 10 * 60 * 1000, // 10分钟后清除缓存
    refetchOnWindowFocus: false, // 窗口聚焦时不重新请求（避免频繁请求）
    refetchOnMount: false, // 页面切换时不重新请求（菜单数据在 staleTime 内稳定）
    refetchOnReconnect: true, // 网络重连时重新请求
    retry: 3, // 失败重试3次（菜单数据很重要）
    retryDelay: attemptIndex => Math.min(1000 * 2 ** attemptIndex, 30000), // 指数退避
  })
}

/**
 * 将菜单树转换为路由映射
 * @param menuTree 菜单树
 * @returns 路由到菜单的映射
 */
export function createRouteMenuMap(menuTree: SysMenuTreeVO[]): Map<string, SysMenuTreeVO> {
  const routeMap = new Map<string, SysMenuTreeVO>()
  
  // 如果菜单树为空或未定义，返回空的Map
  if (!menuTree || !Array.isArray(menuTree)) {
    return routeMap
  }
  
  function traverse(menus: SysMenuTreeVO[]) {
    // 确保 menus 是一个数组
    if (!menus || !Array.isArray(menus)) {
      return
    }

    for (const menu of menus) {
      if (menu.path) {
        routeMap.set(menu.path, menu)
      }
      if (menu.children && Array.isArray(menu.children) && menu.children.length > 0) {
        traverse(menu.children)
      }
    }
  }
  
  traverse(menuTree)
  return routeMap
}

/**
 * 根据路径查找菜单项
 * @param menuTree 菜单树
 * @param path 路径
 * @returns 匹配的菜单项
 */
export function findMenuByPath(menuTree: SysMenuTreeVO[], path: string): SysMenuTreeVO | null {
  // 如果菜单树为空或未定义，返回null
  if (!menuTree || !Array.isArray(menuTree)) {
    return null
  }

  for (const menu of menuTree) {
    if (menu.path === path) {
      return menu
    }
    if (menu.children && Array.isArray(menu.children) && menu.children.length > 0) {
      const found = findMenuByPath(menu.children, path)
      if (found) {
        return found
      }
    }
  }
  return null
}

/**
 * 获取菜单的面包屑路径
 * @param menuTree 菜单树
 * @param targetPath 目标路径
 * @returns 面包屑路径数组
 */
export function getMenuBreadcrumb(menuTree: SysMenuTreeVO[], targetPath: string): SysMenuTreeVO[] {
  // 如果菜单树为空或未定义，直接返回空数组
  if (!menuTree || !Array.isArray(menuTree) || menuTree.length === 0) {
    return []
  }

  let bestPath: SysMenuTreeVO[] = []
  let bestLength = -1

  function findPath(menus: SysMenuTreeVO[], currentPath: SysMenuTreeVO[] = []) {
    if (!menus || !Array.isArray(menus)) return
    for (const menu of menus) {
      const newPath = [...currentPath, menu]
      const menuPath = menu.path?.trim()
      if (menuPath) {
        const matched =
          targetPath === menuPath ||
          (menuPath === '/' ? targetPath.startsWith('/') : targetPath.startsWith(`${menuPath}/`))
        if (matched && menuPath.length > bestLength) {
          bestPath = newPath
          bestLength = menuPath.length
        }
      }
      if (menu.children && Array.isArray(menu.children) && menu.children.length > 0) {
        findPath(menu.children, newPath)
      }
    }
  }

  findPath(menuTree)
  return bestPath
}
