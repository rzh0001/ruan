'use client'

import { useState } from 'react'
import { ChevronRight, ChevronDown, Folder, FileText, Settings, Plus, Edit, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { useMenuTree } from './menu.hooks'
import type { SysMenuTreeVO } from './menu.types'

interface MenuTreePanelProps {
  selectedMenuId?: number | null
  onNodeSelect?: (menuId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (menu: any) => void
  onDelete?: (menu: any) => void
}

interface MenuTreeNodeProps {
  menu: SysMenuTreeVO
  level: number
  selectedMenuId?: number | null
  onNodeSelect?: (menuId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (menu: any) => void
  onDelete?: (menu: any) => void
}

function MenuTreeNode({ 
  menu, 
  level, 
  selectedMenuId, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: MenuTreeNodeProps) {
  const [isExpanded, setIsExpanded] = useState(true)
  const hasChildren = menu.children && menu.children.length > 0
  const isSelected = selectedMenuId === menu.id

  const handleToggle = () => {
    if (hasChildren) {
      setIsExpanded(!isExpanded)
    }
  }

  const handleSelect = () => {
    onNodeSelect?.(menu.id)
  }

  const getMenuIcon = () => {
    switch (menu.menuType) {
      case 1: // 目录
        return <Folder className="w-4 h-4 text-blue-500" />
      case 2: // 菜单
        return <FileText className="w-4 h-4 text-green-500" />
      case 3: // 按钮
        return <Settings className="w-4 h-4 text-purple-500" />
      default:
        return <FileText className="w-4 h-4 text-gray-500" />
    }
  }

  const getStatusColor = () => {
    return menu.status === 1 ? 'text-gray-900' : 'text-gray-400'
  }

  // 转换TreeVO为普通对象供编辑使用
  const convertToEditableMenu = () => ({
    id: menu.id,
    menuName: menu.menuName,
    menuCode: menu.menuCode,
    parentId: menu.parentId,
    menuType: menu.menuType,
    path: menu.path,
    component: menu.component,
    icon: menu.icon,
    title: menu.title,
    isHidden: menu.isHidden,
    isCache: menu.isCache,
    isAffix: menu.isAffix,
    permissionCode: menu.permissionCode,
    sortOrder: menu.sortOrder,
    status: menu.status,
  })

  return (
    <div>
      <div
        className={cn(
          'flex items-center gap-2 py-1.5 px-2 rounded cursor-pointer hover:bg-gray-50 group min-w-0',
          isSelected && 'bg-blue-50 border border-blue-200'
        )}
        style={{ paddingLeft: `${level * 16 + 8}px` }}
      >
        {/* 展开/收起按钮 */}
        <div className="w-4 h-4 flex items-center justify-center flex-shrink-0">
          {hasChildren ? (
            <Button
              variant="ghost"
              size="sm"
              className="w-4 h-4 p-0 hover:bg-transparent"
              onClick={handleToggle}
            >
              {isExpanded ? (
                <ChevronDown className="w-3 h-3" />
              ) : (
                <ChevronRight className="w-3 h-3" />
              )}
            </Button>
          ) : null}
        </div>

        {/* 菜单图标 */}
        <div className="flex-shrink-0">
          {getMenuIcon()}
        </div>

        {/* 菜单名称 - 简化显示，只保留名称 */}
        <div 
          className={cn('flex-1 text-sm min-w-0 mr-2', getStatusColor())}
          onClick={handleSelect}
          title={`${menu.menuName} (${menu.menuCode || ''})`}
        >
          <div className="truncate">
            {menu.menuName}
          </div>
        </div>

        {/* 操作按钮 */}
        <div className="flex-shrink-0 opacity-0 group-hover:opacity-100 transition-opacity">
          <div className="flex items-center gap-1">
            {onAdd && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-green-600 hover:text-green-700 hover:bg-green-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onAdd(menu.id)
                }}
                title="添加子菜单"
              >
                <Plus className="w-3 h-3" />
              </Button>
            )}
            {onEdit && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-blue-600 hover:text-blue-700 hover:bg-blue-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onEdit(convertToEditableMenu())
                }}
                title="编辑菜单"
              >
                <Edit className="w-3 h-3" />
              </Button>
            )}
            {onDelete && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-red-600 hover:text-red-700 hover:bg-red-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onDelete(convertToEditableMenu())
                }}
                title="删除菜单"
              >
                <Trash2 className="w-3 h-3" />
              </Button>
            )}
          </div>
        </div>
      </div>

      {/* 子菜单 */}
      {hasChildren && isExpanded && (
        <div>
          {menu.children!.map((child) => (
            <MenuTreeNode
              key={child.id}
              menu={child}
              level={level + 1}
              selectedMenuId={selectedMenuId}
              onNodeSelect={onNodeSelect}
              onAdd={onAdd}
              onEdit={onEdit}
              onDelete={onDelete}
            />
          ))}
        </div>
      )}
    </div>
  )
}

export function MenuTreePanel({ 
  selectedMenuId, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: MenuTreePanelProps) {
  const { data: treeResponse, isLoading: loading, error } = useMenuTree()
  const treeData = treeResponse?.data || []

  if (loading) {
    return (
      <div className="p-4 text-center text-gray-500">
        <div className="animate-spin w-6 h-6 border-2 border-blue-500 border-t-transparent rounded-full mx-auto mb-2"></div>
        加载中...
      </div>
    )
  }

  if (error) {
    return (
      <div className="p-4 text-center text-red-500">
        <div className="mb-2">加载失败</div>
        <div className="text-sm text-gray-500">{error.message}</div>
      </div>
    )
  }

  if (!treeData || treeData.length === 0) {
    return (
      <div className="p-4 text-center text-gray-500">
        <div className="mb-2">暂无菜单数据</div>
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col">
      {/* 菜单树 - 确保树内容不超出容器 */}
      <div className="flex-1 min-h-0 overflow-auto p-2">
        {treeData.map((menu) => (
          <MenuTreeNode
            key={menu.id}
            menu={menu}
            level={0}
            selectedMenuId={selectedMenuId}
            onNodeSelect={onNodeSelect}
            onAdd={onAdd}
            onEdit={onEdit}
            onDelete={onDelete}
          />
        ))}
      </div>
    </div>
  )
}