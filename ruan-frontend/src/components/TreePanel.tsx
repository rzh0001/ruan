'use client'

import React, { useState, useCallback } from 'react'
import { ChevronRight, ChevronDown, Plus, Edit, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { ScrollArea } from '@/components/ui/scroll-area'
import { cn } from '@/lib/utils'

// 通用树形节点接口
export interface TreeNode {
  id: number
  children?: TreeNode[]
}

// 树形面板配置接口
export interface TreePanelConfig<T extends TreeNode> {
  // 数据相关
  data?: T[]
  isLoading?: boolean
  error?: any
  
  // 显示相关
  getNodeLabel: (node: T) => string
  searchPlaceholder?: string
  emptyText?: string
  loadingText?: string
  errorText?: string
  
  // 操作相关
  selectedNodeId?: number | null
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: T) => void
  onDelete?: (node: T) => void
  
  // 功能开关
  showSearch?: boolean
  showActions?: boolean
  showAddRoot?: boolean
  
  // 样式定制
  className?: string
  nodeClassName?: string
}

// 树形节点组件属性
interface TreeNodeProps<T extends TreeNode> {
  node: T
  level: number
  selectedNodeId?: number | null
  expandedNodes: Set<number>
  onToggleExpand: (nodeId: number) => void
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: T) => void
  onDelete?: (node: T) => void
  getNodeLabel: (node: T) => string
  showActions?: boolean
  nodeClassName?: string
}

// 通用树形节点组件
function TreeNodeComponent<T extends TreeNode>({
  node,
  level,
  selectedNodeId,
  expandedNodes,
  onToggleExpand,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete,
  getNodeLabel,
  showActions = true,
  nodeClassName
}: TreeNodeProps<T>) {
  const [isHovered, setIsHovered] = useState(false)
  
  const hasChildren = node.children && node.children.length > 0
  const isExpanded = expandedNodes.has(node.id)
  const isSelected = selectedNodeId === node.id

  const handleToggleExpand = useCallback((e: React.MouseEvent) => {
    e.stopPropagation()
    if (hasChildren) {
      onToggleExpand(node.id)
    }
  }, [hasChildren, onToggleExpand, node.id])

  const handleNodeClick = useCallback(() => {
    onNodeSelect?.(node.id)
  }, [onNodeSelect, node.id])

  const handleAdd = useCallback((e: React.MouseEvent) => {
    e.stopPropagation()
    onAdd?.(node.id)
  }, [onAdd, node.id])

  const handleEdit = useCallback((e: React.MouseEvent) => {
    e.stopPropagation()
    onEdit?.(node)
  }, [onEdit, node])

  const handleDelete = useCallback((e: React.MouseEvent) => {
    e.stopPropagation()
    onDelete?.(node)
  }, [onDelete, node])

  return (
    <div>
      <div
        className={cn(
          'flex items-center gap-1 py-2 px-3 cursor-pointer transition-colors border-b border-gray-100',
          'hover:bg-gray-50',
          isSelected && 'bg-blue-50 border-l-2 border-blue-500',
          nodeClassName
        )}
        style={{ paddingLeft: `${level * 16 + 12}px` }}
        onMouseEnter={() => setIsHovered(true)}
        onMouseLeave={() => setIsHovered(false)}
        onClick={handleNodeClick}
      >
        {/* 展开/收起图标 */}
        <div
          className="w-4 h-4 flex items-center justify-center shrink-0"
          onClick={handleToggleExpand}
        >
          {hasChildren ? (
            isExpanded ? (
              <ChevronDown className="w-3 h-3 text-gray-500" />
            ) : (
              <ChevronRight className="w-3 h-3 text-gray-500" />
            )
          ) : (
            <div className="w-3 h-3" />
          )}
        </div>

        {/* 节点名称 */}
        <span className="flex-1 text-sm truncate" title={getNodeLabel(node)}>
          {getNodeLabel(node)}
        </span>

        {/* 操作按钮 */}
        {showActions && isHovered && (
          <div className="flex items-center gap-1 shrink-0">
            {onAdd && (
              <Button
                variant="ghost"
                size="sm"
                className="h-6 w-6 p-0 hover:bg-green-100"
                onClick={handleAdd}
                title="添加子项"
              >
                <Plus className="w-3 h-3 text-green-600" />
              </Button>
            )}
            {onEdit && (
              <Button
                variant="ghost"
                size="sm"
                className="h-6 w-6 p-0 hover:bg-blue-100"
                onClick={handleEdit}
                title="编辑"
              >
                <Edit className="w-3 h-3 text-blue-600" />
              </Button>
            )}
            {onDelete && (
              <Button
                variant="ghost"
                size="sm"
                className="h-6 w-6 p-0 hover:bg-red-100"
                onClick={handleDelete}
                title="删除"
              >
                <Trash2 className="w-3 h-3 text-red-600" />
              </Button>
            )}
          </div>
        )}
      </div>

      {/* 子节点 */}
      {hasChildren && isExpanded && (
        <div>
          {node.children!.map((child) => (
            <TreeNodeComponent
              key={child.id}
              node={child as T}
              level={level + 1}
              selectedNodeId={selectedNodeId}
              expandedNodes={expandedNodes}
              onToggleExpand={onToggleExpand}
              onNodeSelect={onNodeSelect}
              onAdd={onAdd}
              onEdit={onEdit}
              onDelete={onDelete}
              getNodeLabel={getNodeLabel}
              showActions={showActions}
              nodeClassName={nodeClassName}
            />
          ))}
        </div>
      )}
    </div>
  )
}

// 通用树形面板组件
export function TreePanel<T extends TreeNode>({
  data,
  isLoading = false,
  error,
  getNodeLabel,
  searchPlaceholder = '搜索...',
  emptyText = '暂无数据',
  loadingText = '加载中...',
  errorText = '加载失败',
  selectedNodeId,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete,
  showSearch = true,
  showActions = true,
  showAddRoot = true,
  className,
  nodeClassName
}: TreePanelConfig<T>) {
  const [searchTerm, setSearchTerm] = useState('')
  const [expandedNodes, setExpandedNodes] = useState<Set<number>>(new Set())

  // 切换节点展开状态
  const toggleExpand = useCallback((nodeId: number) => {
    setExpandedNodes(prev => {
      const newSet = new Set(prev)
      if (newSet.has(nodeId)) {
        newSet.delete(nodeId)
      } else {
        newSet.add(nodeId)
      }
      return newSet
    })
  }, [])

  // 展开所有节点
  const expandAll = useCallback(() => {
    if (!data) return
    
    const getAllNodeIds = (nodes: T[]): number[] => {
      const ids: number[] = []
      nodes.forEach(node => {
        ids.push(node.id)
        if (node.children && node.children.length > 0) {
          ids.push(...getAllNodeIds(node.children as T[]))
        }
      })
      return ids
    }
    
    setExpandedNodes(new Set(getAllNodeIds(data)))
  }, [data])

  // 收起所有节点
  const collapseAll = useCallback(() => {
    setExpandedNodes(new Set())
  }, [])

  // 过滤树形数据
  const filterTreeData = useCallback((nodes: T[], searchTerm: string): T[] => {
    if (!searchTerm) return nodes
    
    return nodes.filter(node => {
      const matchesSearch = getNodeLabel(node).toLowerCase().includes(searchTerm.toLowerCase())
      const hasMatchingChildren = node.children && filterTreeData(node.children as T[], searchTerm).length > 0
      
      if (matchesSearch || hasMatchingChildren) {
        return {
          ...node,
          children: node.children ? filterTreeData(node.children as T[], searchTerm) : []
        }
      }
      return false
    }).map(node => ({
      ...node,
      children: node.children ? filterTreeData(node.children as T[], searchTerm) : []
    })) as T[]
  }, [getNodeLabel])

  // 过滤后的数据
  const filteredData = data ? filterTreeData(data, searchTerm) : []

  // 加载状态
  if (isLoading) {
    return (
      <div className="p-4 text-center text-gray-500">
        {loadingText}
      </div>
    )
  }

  // 错误状态
  if (error) {
    return (
      <div className="p-4 text-center text-red-500">
        {errorText}
      </div>
    )
  }

  return (
    <div className={cn("h-full flex flex-col bg-white", className)}>
      {/* 搜索框 */}
      {showSearch && (
        <div className="p-3 border-b border-gray-200">
          <Input
            placeholder={searchPlaceholder}
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="text-sm"
          />
        </div>
      )}

      {/* 操作按钮 */}
      <div className="p-2 border-b border-gray-200 flex gap-2">
        <Button
          variant="ghost"
          size="sm"
          onClick={expandAll}
          className="text-xs"
        >
          展开
        </Button>
        <Button
          variant="ghost"
          size="sm"
          onClick={collapseAll}
          className="text-xs"
        >
          收起
        </Button>
        {showAddRoot && onAdd && (
          <Button
            variant="ghost"
            size="sm"
            onClick={() => onAdd(0)}
            className="text-xs text-green-600 hover:text-green-700"
          >
            <Plus className="w-3 h-3 mr-1" />
            根节点
          </Button>
        )}
      </div>

      {/* 树形结构 */}
      <ScrollArea className="flex-1">
        <div className="p-2">
          {filteredData.length > 0 ? (
            filteredData.map((node) => (
              <TreeNodeComponent
                key={node.id}
                node={node}
                level={0}
                selectedNodeId={selectedNodeId}
                expandedNodes={expandedNodes}
                onToggleExpand={toggleExpand}
                onNodeSelect={onNodeSelect}
                onAdd={onAdd}
                onEdit={onEdit}
                onDelete={onDelete}
                getNodeLabel={getNodeLabel}
                showActions={showActions}
                nodeClassName={nodeClassName}
              />
            ))
          ) : (
            <div className="text-center text-gray-500 py-8">
              {searchTerm ? '没有找到匹配的数据' : emptyText}
            </div>
          )}
        </div>
      </ScrollArea>
    </div>
  )
}