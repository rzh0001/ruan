'use client'

import React, { useState } from 'react'
import { ChevronRight, ChevronDown, Folder, FileText, Settings } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import type { SysMenuTreeVO } from './menu.types'

interface MenuTreeProps {
  data: SysMenuTreeVO[]
  selectedId?: number | null
  onSelect?: (menu: SysMenuTreeVO) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (menu: SysMenuTreeVO) => void
  onDelete?: (menu: SysMenuTreeVO) => void
  loading?: boolean
}

interface MenuTreeNodeProps {
  menu: SysMenuTreeVO
  level: number
  selectedId?: number | null
  onSelect?: (menu: SysMenuTreeVO) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (menu: SysMenuTreeVO) => void
  onDelete?: (menu: SysMenuTreeVO) => void
}

function MenuTreeNode({ 
  menu, 
  level, 
  selectedId, 
  onSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: MenuTreeNodeProps) {
  const [isExpanded, setIsExpanded] = useState(true)
  const hasChildren = menu.children && menu.children.length > 0
  const isSelected = selectedId === menu.id

  const handleToggle = () => {
    if (hasChildren) {
      setIsExpanded(!isExpanded)
    }
  }

  const handleSelect = () => {
    onSelect?.(menu)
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

  return (
    <div>
      <div
        className={cn(
          'flex items-center gap-1 py-1 px-2 rounded cursor-pointer hover:bg-gray-100 group',
          isSelected && 'bg-blue-50 border border-blue-200',
          level > 0 && 'ml-4'
        )}
        style={{ paddingLeft: `${level * 16 + 8}px` }}
      >
        {/* 展开/收起按钮 */}
        <div className="w-4 h-4 flex items-center justify-center">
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

        {/* 菜单名称 */}
        <div 
          className={cn('flex-1 text-sm truncate', getStatusColor())}
          onClick={handleSelect}
          title={`${menu.menuName}${menu.menuCode ? ` (${menu.menuCode})` : ''}`}
        >
          {menu.menuName}
          {menu.menuCode && (
            <span className="ml-1 text-xs text-gray-500">({menu.menuCode})</span>
          )}
        </div>

        {/* 菜单类型标识 */}
        <div className="flex-shrink-0">
          <span className={cn(
            'inline-flex items-center px-1.5 py-0.5 rounded text-xs font-medium',
            menu.menuType === 1 ? 'bg-blue-100 text-blue-800' :
            menu.menuType === 2 ? 'bg-green-100 text-green-800' :
            menu.menuType === 3 ? 'bg-purple-100 text-purple-800' :
            'bg-gray-100 text-gray-800'
          )}>
            {menu.menuType === 1 ? '目录' :
             menu.menuType === 2 ? '菜单' :
             menu.menuType === 3 ? '按钮' : '未知'}
          </span>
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
                <span className="text-xs">+</span>
              </Button>
            )}
            {onEdit && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-blue-600 hover:text-blue-700 hover:bg-blue-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onEdit(menu)
                }}
                title="编辑菜单"
              >
                <span className="text-xs">✎</span>
              </Button>
            )}
            {onDelete && (
              <Button
                variant="ghost"
                size="sm"
                className="w-6 h-6 p-0 text-red-600 hover:text-red-700 hover:bg-red-50"
                onClick={(e) => {
                  e.stopPropagation()
                  onDelete(menu)
                }}
                title="删除菜单"
              >
                <span className="text-xs">×</span>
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
              selectedId={selectedId}
              onSelect={onSelect}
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

export function MenuTree({ 
  data, 
  selectedId, 
  onSelect, 
  onAdd, 
  onEdit, 
  onDelete, 
  loading 
}: MenuTreeProps) {
  if (loading) {
    return (
      <div className="p-4 text-center text-gray-500">
        加载中...
      </div>
    )
  }

  if (!data || data.length === 0) {
    return (
      <div className="p-4 text-center text-gray-500">
        <div className="mb-2">暂无菜单数据</div>
        {onAdd && (
          <Button
            variant="outline"
            size="sm"
            onClick={() => onAdd()}
            className="text-blue-600 border-blue-200 hover:bg-blue-50"
          >
            添加根菜单
          </Button>
        )}
      </div>
    )
  }

  return (
    <div className="space-y-1">
      {/* 添加根菜单按钮 */}
      {onAdd && (
        <div className="p-2 border-b">
          <Button
            variant="outline"
            size="sm"
            onClick={() => onAdd()}
            className="w-full text-blue-600 border-blue-200 hover:bg-blue-50"
          >
            + 添加根菜单
          </Button>
        </div>
      )}
      
      {/* 菜单树 */}
      <div className="p-2">
        {data.map((menu) => (
          <MenuTreeNode
            key={menu.id}
            menu={menu}
            level={0}
            selectedId={selectedId}
            onSelect={onSelect}
            onAdd={onAdd}
            onEdit={onEdit}
            onDelete={onDelete}
          />
        ))}
      </div>
    </div>
  )
}