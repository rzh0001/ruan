'use client'

import React, { useState } from 'react'
import { ChevronRight, ChevronDown, Plus, Edit, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { ScrollArea } from '@/components/ui/scroll-area'
import { cn } from '@/lib/utils'

import { use#(className)Tree } from './#(entityName).hooks'
import type { #(className) } from './#(entityName).types'

interface #(className)TreePanelProps {
  selectedNodeId?: number | null
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: #(className)) => void
  onDelete?: (node: #(className)) => void
}

interface TreeNodeProps {
  node: #(className) & { children?: #(className)[] }
  level: number
  selectedNodeId?: number | null
  expandedNodes: Set<number>
  onToggleExpand: (nodeId: number) => void
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: #(className)) => void
  onDelete?: (node: #(className)) => void
}

function TreeNode({
  node,
  level,
  selectedNodeId,
  expandedNodes,
  onToggleExpand,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete
}: TreeNodeProps) {
  const [isHovered, setIsHovered] = useState(false)
  const hasChildren = node.children && node.children.length > 0
  const isExpanded = expandedNodes.has(node.id)
  const isSelected = selectedNodeId === node.id

  const handleToggleExpand = (e: React.MouseEvent) => {
    e.stopPropagation()
    if (hasChildren) {
      onToggleExpand(node.id)
    }
  }

  const handleNodeClick = () => {
    onNodeSelect?.(node.id)
  }

  const handleAdd = (e: React.MouseEvent) => {
    e.stopPropagation()
    onAdd?.(node.id)
  }

  const handleEdit = (e: React.MouseEvent) => {
    e.stopPropagation()
    onEdit?.(node)
  }

  const handleDelete = (e: React.MouseEvent) => {
    e.stopPropagation()
    onDelete?.(node)
  }

  return (
    <div>
      <div
        className={cn(
          'flex items-center gap-1 py-2 px-3 cursor-pointer transition-colors border-b border-gray-100',
          'hover:bg-gray-50',
          isSelected && 'bg-blue-50 border-l-2 border-blue-500'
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
        <span className="flex-1 text-sm truncate" title={node.#(treeNameField)}>
          {node.#(treeNameField)}
        </span>

        {/* 操作按钮 */}
        {isHovered && (
          <div className="flex items-center gap-1 shrink-0">
            <Button
              variant="ghost"
              size="sm"
              className="h-6 w-6 p-0 hover:bg-green-100"
              onClick={handleAdd}
              title="添加子项"
            >
              <Plus className="w-3 h-3 text-green-600" />
            </Button>
            <Button
              variant="ghost"
              size="sm"
              className="h-6 w-6 p-0 hover:bg-blue-100"
              onClick={handleEdit}
              title="编辑"
            >
              <Edit className="w-3 h-3 text-blue-600" />
            </Button>
            <Button
              variant="ghost"
              size="sm"
              className="h-6 w-6 p-0 hover:bg-red-100"
              onClick={handleDelete}
              title="删除"
            >
              <Trash2 className="w-3 h-3 text-red-600" />
            </Button>
          </div>
        )}
      </div>

      {/* 子节点 */}
      {hasChildren && isExpanded && (
        <div>
          {node.children!.map((child) => (
            <TreeNode
              key={child.id}
              node={child}
              level={level + 1}
              selectedNodeId={selectedNodeId}
              expandedNodes={expandedNodes}
              onToggleExpand={onToggleExpand}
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

export function #(className)TreePanel({
  selectedNodeId,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete
}: #(className)TreePanelProps) {
  const [searchTerm, setSearchTerm] = useState('')
  const [expandedNodes, setExpandedNodes] = useState<Set<number>>(new Set())

  // 获取树形数据
  const { data: treeData, isLoading, error } = use#(className)Tree()

  // 切换节点展开状态
  const handleToggleExpand = (nodeId: number) => {
    setExpandedNodes(prev => {
      const newSet = new Set(prev)
      if (newSet.has(nodeId)) {
        newSet.delete(nodeId)
      } else {
        newSet.add(nodeId)
      }
      return newSet
    })
  }

  // 展开所有节点
  const expandAll = () => {
    if (!treeData) return
    
    const getAllNodeIds = (nodes: any[]): number[] => {
      const ids: number[] = []
      nodes.forEach(node => {
        ids.push(node.id)
        if (node.children && node.children.length > 0) {
          ids.push(...getAllNodeIds(node.children))
        }
      })
      return ids
    }
    
    setExpandedNodes(new Set(getAllNodeIds(treeData)))
  }

  // 收起所有节点
  const collapseAll = () => {
    setExpandedNodes(new Set())
  }

  // 过滤树形数据
  const filterTreeData = (nodes: any[], searchTerm: string): any[] => {
    if (!searchTerm) return nodes
    
    return nodes.filter(node => {
      const matchesSearch = node.#(treeNameField).toLowerCase().includes(searchTerm.toLowerCase())
      const hasMatchingChildren = node.children && filterTreeData(node.children, searchTerm).length > 0
      
      if (matchesSearch || hasMatchingChildren) {
        return {
          ...node,
          children: node.children ? filterTreeData(node.children, searchTerm) : []
        }
      }
      return false
    }).map(node => ({
      ...node,
      children: node.children ? filterTreeData(node.children, searchTerm) : []
    }))
  }

  const filteredData = treeData ? filterTreeData(treeData, searchTerm) : []

  if (isLoading) {
    return (
      <div className="p-4 text-center text-gray-500">
        加载中...
      </div>
    )
  }

  if (error) {
    return (
      <div className="p-4 text-center text-red-500">
        加载失败
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col bg-white">
      {/* 搜索框 */}
      <div className="p-3 border-b border-gray-200">
        <Input
          placeholder="搜索#(tableComment)..."
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          className="text-sm"
        />
      </div>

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
        <Button
          variant="ghost"
          size="sm"
          onClick={() => onAdd?.(0)}
          className="text-xs text-green-600 hover:text-green-700"
        >
          <Plus className="w-3 h-3 mr-1" />
          根节点
        </Button>
      </div>

      {/* 树形结构 */}
      <ScrollArea className="flex-1">
        <div className="p-2">
          {filteredData.length > 0 ? (
            filteredData.map((node) => (
              <TreeNode
                key={node.id}
                node={node}
                level={0}
                selectedNodeId={selectedNodeId}
                expandedNodes={expandedNodes}
                onToggleExpand={handleToggleExpand}
                onNodeSelect={onNodeSelect}
                onAdd={onAdd}
                onEdit={onEdit}
                onDelete={onDelete}
              />
            ))
          ) : (
            <div className="text-center text-gray-500 py-8">
              {searchTerm ? '没有找到匹配的数据' : '暂无数据'}
            </div>
          )}
        </div>
      </ScrollArea>
    </div>
  )
}