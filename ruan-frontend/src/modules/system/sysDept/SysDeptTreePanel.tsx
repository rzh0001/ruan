'use client'

import { useState } from 'react'
import { ChevronDown, ChevronRight, Building, Plus, Edit, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useDeptTree } from './sysDept.hooks'
import type { SysDept } from './sysDept.types'
import type { SysDeptTreeVO } from './sysDept.api'
import { cn } from '@/lib/utils'

interface SysDeptTreePanelProps {
  selectedDeptId: number | null
  onNodeSelect: (deptId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (dept: SysDept) => void
  onDelete?: (dept: SysDept) => void
}

export function SysDeptTreePanel({ 
  selectedDeptId, 
  onNodeSelect, 
  onAdd, 
  onEdit, 
  onDelete 
}: SysDeptTreePanelProps) {
  // 使用树形数据而不是列表数据
  const { data: treeData, isLoading: loading } = useDeptTree()
  
  const [expandedKeys, setExpandedKeys] = useState<Set<number>>(new Set())

  const toggleExpanded = (key: number) => {
    const newExpanded = new Set(expandedKeys)
    if (newExpanded.has(key)) {
      newExpanded.delete(key)
    } else {
      newExpanded.add(key)
    }
    setExpandedKeys(newExpanded)
  }

  // 直接使用树形数据，不需要构建
  const renderTreeNode = (nodes: SysDeptTreeVO[], level = 0) => {
    return nodes.map((node) => {
      const hasChildren = node.children && node.children.length > 0
      const isExpanded = expandedKeys.has(node.id)
      const isSelected = selectedDeptId === node.id

      return (
        <div key={node.id} className="select-none">
          <div 
            className={cn(
              'flex items-center justify-between py-0.5 px-2 rounded hover:bg-gray-50 group cursor-pointer transition-colors text-sm',
              isSelected && 'bg-blue-50 border border-blue-200'
            )}
            style={{ marginLeft: `${level * 10}px` }}
            onClick={() => onNodeSelect(node.id)}
          >
            <div className="flex items-center space-x-1 flex-1 min-w-0">
              {hasChildren ? (
                <Button
                  variant="ghost"
                  size="sm"
                  className="h-3 w-3 p-0 flex-shrink-0"
                  onClick={(e) => {
                    e.stopPropagation()
                    toggleExpanded(node.id)
                  }}
                >
                  {isExpanded ? (
                    <ChevronDown className="h-2.5 w-2.5" />
                  ) : (
                    <ChevronRight className="h-2.5 w-2.5" />
                  )}
                </Button>
              ) : (
                <div className="w-3 flex-shrink-0" />
              )}
              
              <Building className="h-2.5 w-2.5 text-blue-500 flex-shrink-0" />
              
              <div className="flex-1 min-w-0">
                <div className="flex items-center space-x-1">
                  <span className="font-medium text-gray-900 truncate text-xs">
                    {node.deptName}
                  </span>
                  {node.deptCode && (
                    <span className="px-1 py-0.5 text-xs bg-gray-100 text-gray-600 rounded flex-shrink-0">
                      {node.deptCode}
                    </span>
                  )}
                </div>
              </div>
            </div>

            <div className="flex items-center space-x-0.5 opacity-0 group-hover:opacity-100 transition-opacity flex-shrink-0">
              <Button
                variant="ghost"
                size="sm"
                className="h-5 w-5 p-0"
                onClick={(e) => {
                  e.stopPropagation()
                  onAdd?.(node.id)
                }}
                title="添加子部门"
              >
                <Plus className="h-2.5 w-2.5" />
              </Button>
              
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button 
                    variant="ghost" 
                    size="sm" 
                    className="h-5 w-5 p-0"
                    onClick={(e) => e.stopPropagation()}
                  >
                    <span className="sr-only">操作菜单</span>
                    <div className="flex items-center justify-center">
                      <div className="w-0.5 h-0.5 bg-gray-500 rounded-full"></div>
                      <div className="w-0.5 h-0.5 bg-gray-500 rounded-full mx-0.5"></div>
                      <div className="w-0.5 h-0.5 bg-gray-500 rounded-full"></div>
                    </div>
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end">
                  <DropdownMenuItem onClick={() => onEdit?.(node)}>
                    <Edit className="mr-2 h-2.5 w-2.5" />
                    编辑
                  </DropdownMenuItem>
                  <DropdownMenuItem 
                    onClick={() => onDelete?.(node)}
                    className="text-red-600"
                  >
                    <Trash2 className="mr-2 h-2.5 w-2.5" />
                    删除
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </div>
          </div>

          {hasChildren && isExpanded && (
            <div className="mt-0.5">
              {renderTreeNode(node.children!, level + 1)}
            </div>
          )}
        </div>
      )
    })
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-8">
        <div className="text-gray-500 text-sm">加载中...</div>
      </div>
    )
  }

  return (
    <div className="p-1 h-full overflow-y-auto">
      {/* 部门树 */}
      {treeData && treeData.length > 0 ? (
        <div className="space-y-0.5">
          {renderTreeNode(treeData)}
        </div>
      ) : treeData && treeData.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-8 text-gray-500">
          <Building className="h-6 w-6 mb-2 opacity-50" />
          <p className="text-xs">暂无部门数据</p>
          <Button 
            variant="outline" 
            size="sm" 
            className="mt-2 h-6 text-xs"
            onClick={() => onAdd?.(0)}
          >
            <Plus className="mr-1 h-2.5 w-2.5" />
            创建第一个部门
          </Button>
        </div>
      ) : (
        <div className="flex items-center justify-center py-8">
          <div className="text-gray-500 text-xs">加载中...</div>
        </div>
      )}
    </div>
  )
}