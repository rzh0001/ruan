'use client'

import { useState } from 'react'
import { ChevronDown, ChevronRight, Building, Plus, Edit, Trash2, Eye } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { StatusBadge, commonStatusOptions } from '@/modules/commons/components/StatusBadge'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useDeptTree } from './sysDept.hooks'
import type { SysDeptTreeVO } from './sysDept.api'
import type { SysDept } from './sysDept.types'
import { cn } from '@/lib/utils'

interface SysDeptTreeViewProps {
  onAdd?: (parentId?: number) => void
  onEdit?: (dept: SysDept) => void
  onDelete?: (dept: SysDept) => void
  onView?: (dept: SysDept) => void
}

export function SysDeptTreeView({ onAdd, onEdit, onDelete, onView }: SysDeptTreeViewProps) {
  const { data: deptTree, isLoading } = useDeptTree()
  const [expandedKeys, setExpandedKeys] = useState<Set<number>>(new Set([0]))

  const toggleExpanded = (key: number) => {
    const newExpanded = new Set(expandedKeys)
    if (newExpanded.has(key)) {
      newExpanded.delete(key)
    } else {
      newExpanded.add(key)
    }
    setExpandedKeys(newExpanded)
  }

  const renderTreeNode = (nodes: SysDeptTreeVO[], level = 0) => {
    return nodes.map((node) => {
      const hasChildren = node.children && node.children.length > 0
      const isExpanded = expandedKeys.has(node.id)

      return (
        <div key={node.id} className={cn('select-none', level > 0 && 'ml-6')}>
          <div className="flex items-center justify-between py-2 px-3 rounded-lg hover:bg-gray-50 group">
            <div className="flex items-center space-x-2 flex-1">
              {hasChildren ? (
                <Button
                  variant="ghost"
                  size="sm"
                  className="h-6 w-6 p-0"
                  onClick={() => toggleExpanded(node.id)}
                >
                  {isExpanded ? (
                    <ChevronDown className="h-4 w-4" />
                  ) : (
                    <ChevronRight className="h-4 w-4" />
                  )}
                </Button>
              ) : (
                <div className="w-6" />
              )}
              
              <Building className="h-4 w-4 text-blue-500" />
              
              <span className="font-medium text-gray-900">{node.deptName}</span>
              
              {node.deptCode && (
                <span className="px-2 py-1 text-xs bg-gray-100 text-gray-600 rounded">
                  {node.deptCode}
                </span>
              )}
              
              <StatusBadge 
                status={node.status || 0} 
                options={commonStatusOptions.enableDisable}
              />
            </div>

            <div className="flex items-center space-x-1 opacity-0 group-hover:opacity-100 transition-opacity">
              <Button
                variant="ghost"
                size="sm"
                className="h-8 w-8 p-0"
                onClick={() => onAdd?.(node.id)}
                title="添加子部门"
              >
                <Plus className="h-4 w-4" />
              </Button>
              
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button variant="ghost" size="sm" className="h-8 w-8 p-0">
                    <span className="sr-only">操作菜单</span>
                    <div className="h-4 w-4 flex items-center justify-center">
                      <div className="w-1 h-1 bg-gray-500 rounded-full"></div>
                      <div className="w-1 h-1 bg-gray-500 rounded-full mx-1"></div>
                      <div className="w-1 h-1 bg-gray-500 rounded-full"></div>
                    </div>
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end">
                  <DropdownMenuItem onClick={() => onView?.(node)}>
                    <Eye className="mr-2 h-4 w-4" />
                    查看详情
                  </DropdownMenuItem>
                  <DropdownMenuItem onClick={() => onEdit?.(node)}>
                    <Edit className="mr-2 h-4 w-4" />
                    编辑
                  </DropdownMenuItem>
                  <DropdownMenuItem 
                    onClick={() => onDelete?.(node)}
                    className="text-red-600"
                  >
                    <Trash2 className="mr-2 h-4 w-4" />
                    删除
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </div>
          </div>

          {hasChildren && isExpanded && (
            <div className="mt-1">
              {renderTreeNode(node.children!, level + 1)}
            </div>
          )}
        </div>
      )
    })
  }

  if (isLoading) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>部门树形结构</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="flex items-center justify-center py-8">
            <div className="text-gray-500">加载中...</div>
          </div>
        </CardContent>
      </Card>
    )
  }

  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between">
        <CardTitle>部门树形结构</CardTitle>
        <Button onClick={() => onAdd?.(0)} size="sm">
          <Plus className="mr-2 h-4 w-4" />
          添加顶级部门
        </Button>
      </CardHeader>
      <CardContent>
        {deptTree && deptTree.length > 0 ? (
          <div className="space-y-1">
            {renderTreeNode(deptTree)}
          </div>
        ) : (
          <div className="flex items-center justify-center py-8 text-gray-500">
            暂无部门数据
          </div>
        )}
      </CardContent>
    </Card>
  )
}