'use client'

import React from 'react'
import { useRouter } from 'next/navigation'
import { ChevronDown, ChevronRight } from 'lucide-react'
import { useState } from 'react'
import { cn } from '@/lib/utils'
import { useTabsStore } from '@/stores/tabs'
import { useNavigationMenu } from '@/hooks/useNavigationMenu'
import { getIcon } from '@/utils/icon-mapper'
import { Loading } from '@/components/Loading'
import type { SysMenuTreeVO } from '@/modules/system/sysMenu/sysMenu.data'

interface SidebarProps {
  currentPath: string
  collapsed?: boolean
  /** 当前应用编码，用于按应用拉取菜单树 */
  appCode?: string
  /** 当前应用默认落地页：该路径对应标签不可关闭 */
  defaultPath?: string
}

export function Sidebar({ currentPath, collapsed = false, appCode, defaultPath }: SidebarProps) {
  const router = useRouter()
  const { addTab } = useTabsStore()
  
  // 从后端获取当前应用的导航菜单
  const { data: menuTree, isLoading, error } = useNavigationMenu(appCode)

  // 当前路径命中的最深菜单路径（支持动态子路由前缀匹配，避免父级与子级同时高亮）
  const activeMenuPath = React.useMemo(() => {
    let best = ''
    const walk = (menus: SysMenuTreeVO[]) => {
      menus.forEach((menu) => {
        const path = menu.path?.trim()
        if (
          path &&
          (currentPath === path ||
            (path !== '/' && currentPath.startsWith(`${path}/`))) &&
          path.length > best.length
        ) {
          best = path
        }
        if (menu.children && menu.children.length > 0) {
          walk(menu.children)
        }
      })
    }
    if (menuTree && Array.isArray(menuTree)) walk(menuTree)
    return best
  }, [menuTree, currentPath])
  
  // 根据当前路径自动确定应该展开的菜单项
  const getInitialExpandedItems = React.useCallback((menus: SysMenuTreeVO[] = []) => {
    const expandedItems: string[] = []
    
    // 确保 menus 是一个有效的数组
    if (!menus || !Array.isArray(menus)) {
      return expandedItems
    }
    
    function checkPath(menuItems: SysMenuTreeVO[]) {
      // 确保 menuItems 是一个有效的数组
      if (!menuItems || !Array.isArray(menuItems)) {
        return
      }

      for (const menu of menuItems) {
        if (menu.children && Array.isArray(menu.children) && menu.children.length > 0) {
          // 检查子菜单是否包含当前路径
          const hasActiveChild = menu.children.some(child => 
            child.path && (currentPath === child.path || currentPath.startsWith(child.path + '/'))
          )
          if (hasActiveChild) {
            expandedItems.push(menu.menuName)
          }
          // 递归检查子菜单
          checkPath(menu.children)
        }
      }
    }
    
    checkPath(menus)
    return expandedItems
  }, [currentPath])
  
  const [expandedItems, setExpandedItems] = useState<string[]>([])
  
  // 当菜单数据加载完成或路径变化时，更新展开状态
  React.useEffect(() => {
    if (!menuTree) return
    const newExpandedItems = getInitialExpandedItems(menuTree)
    const timer = window.setTimeout(() => {
      setExpandedItems(prev => {
        // 合并当前展开的项目和新的展开项目，避免折叠用户手动展开的菜单
        const combined = [...new Set([...prev, ...newExpandedItems])]
        return combined
      })
    }, 0)
    return () => window.clearTimeout(timer)
  }, [currentPath, menuTree, getInitialExpandedItems])

  // 鼠标悬停时预加载目标页面
  const prefetchMenu = (menu: SysMenuTreeVO) => {
    if (menu.path) {
      router.prefetch(menu.path)
    }
  }

  const toggleExpanded = (menuName: string) => {
    setExpandedItems(prev => 
      prev.includes(menuName) 
        ? prev.filter(item => item !== menuName)
        : [...prev, menuName]
    )
  }

  const handleMenuClick = (menu: SysMenuTreeVO) => {
    if (menu.path) {
      // 添加到tab并导航
      addTab({
        title: menu.menuName,
        href: menu.path,
        closable: menu.path !== defaultPath,
      })
      router.push(menu.path)
    }
  }

  const isActive = (path: string) => {
    return activeMenuPath === path
  }

  const isParentActive = (children: SysMenuTreeVO[]) => {
    // 确保 children 是一个有效的数组
    if (!children || !Array.isArray(children)) {
      return false
    }
    return children.some(child => child.path && isActive(child.path))
  }

  const renderMenuItem = (menu: SysMenuTreeVO, level = 0) => {
    const hasChildren = menu.children && Array.isArray(menu.children) && menu.children.length > 0
    const isExpanded = expandedItems.includes(menu.menuName)
    const isItemActive = menu.path ? isActive(menu.path) : false
    const isParentItemActive = hasChildren ? isParentActive(menu.children!) : false
    
    // 获取图标组件
    const IconComponent = getIcon(menu.icon)

    // 在折叠状态下，如果是有子菜单的父级菜单，则渲染其子菜单项
    if (collapsed && hasChildren) {
      return (
        <div key={menu.id}>
          {menu.children!.map(child => {
            if (child.path) {
              const ChildIconComponent = getIcon(child.icon)
              return (
                <button
                  key={child.id}
                  onClick={() => handleMenuClick(child)}
                  onMouseEnter={() => prefetchMenu(child)}
                  className={cn(
                    'w-full flex items-center justify-center px-3 py-2 text-sm font-medium mb-1',
                    isActive(child.path)
                      ? 'text-primary bg-primary/10'
                      : 'text-foreground hover:text-primary hover:bg-muted'
                  )}
                  title={child.menuName}
                >
                  <ChildIconComponent className="h-4 w-4 shrink-0" />
                </button>
              )
            }
            return null
          })}
        </div>
      )
    }

    // 在折叠状态下，如果是没有子菜单的叶子节点，正常渲染
    if (collapsed && !hasChildren && menu.path) {
      return (
        <button
          key={menu.id}
          onClick={() => handleMenuClick(menu)}
          onMouseEnter={() => prefetchMenu(menu)}
          className={cn(
            'w-full flex items-center justify-center px-3 py-2 text-sm font-medium mb-1',
            isItemActive
              ? 'text-primary bg-primary/10'
              : 'text-foreground hover:text-primary hover:bg-muted'
          )}
          title={menu.menuName}
        >
          <IconComponent className="h-4 w-4 shrink-0" />
        </button>
      )
    }

    // 在折叠状态下，如果是没有路径的父级菜单，不渲染
    if (collapsed && hasChildren && !menu.path) {
      return null
    }

    // 展开状态下的正常渲染逻辑
    if (hasChildren) {
      return (
        <div key={menu.id} className="mb-1">
          <button
            onClick={() => toggleExpanded(menu.menuName)}
            className={cn(
              'w-full flex items-center justify-between px-3 py-2 text-left text-sm font-medium',
              isParentItemActive 
                ? 'text-primary bg-primary/5' 
                : 'text-foreground hover:text-primary hover:bg-muted'
            )}
          >
            <div className="flex items-center">
              <IconComponent className="mr-3 h-4 w-4 shrink-0" />
              <span className="whitespace-nowrap">{menu.menuName}</span>
            </div>
            {isExpanded ? (
              <ChevronDown className="h-4 w-4 shrink-0" />
            ) : (
              <ChevronRight className="h-4 w-4 shrink-0" />
            )}
          </button>
          {isExpanded && (
            <div className="mt-1 ml-6 space-y-1">
              {menu.children!.map(child => renderMenuItem(child, level + 1))}
            </div>
          )}
        </div>
      )
    }

    return (
      <button
        key={menu.id}
        onClick={() => handleMenuClick(menu)}
        onMouseEnter={() => prefetchMenu(menu)}
        className={cn(
          'w-full flex items-center px-3 py-2 text-sm font-medium text-left border-l-2',
          level > 0 ? 'pl-6' : 'pl-3',
          isItemActive
            ? 'border-primary text-primary bg-primary/10'
            : 'border-transparent text-foreground hover:text-primary hover:bg-muted'
        )}
      >
        <IconComponent className="mr-3 h-4 w-4 shrink-0" />
        <span className="flex-1 whitespace-nowrap">{menu.menuName}</span>
      </button>
    )
  }

  // 加载状态
  if (isLoading) {
    return (
      <nav className="flex-1 px-3 py-4">
        <div className="flex items-center justify-center h-32">
          <Loading size="sm" />
        </div>
      </nav>
    )
  }

  // 错误状态：不再只提示刷新，明确可能是后端服务不可用
  if (error) {
    return (
      <nav className="flex-1 px-3 py-4">
        <div className="text-center text-red-500 text-sm">
          <p>菜单加载失败</p>
          <p className="text-xs text-muted-foreground mt-1">
            后端服务不可用或菜单加载失败，请检查服务并刷新
          </p>
        </div>
      </nav>
    )
  }

  // 无菜单数据
  if (!menuTree || menuTree.length === 0) {
    return (
      <nav className="flex-1 px-3 py-4">
        <div className="text-center text-muted-foreground text-sm">
          <p>暂无菜单数据</p>
        </div>
      </nav>
    )
  }

  return (
    <nav className="flex-1 px-3 py-4">
      <div className="space-y-1">
        {menuTree.map(menu => renderMenuItem(menu))}
      </div>
    </nav>
  )
}
