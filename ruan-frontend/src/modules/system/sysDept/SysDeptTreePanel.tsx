'use client'

import React from 'react'
import { TreePanel, type TreeNode } from '@/components/TreePanel'
import { useSysDeptTree } from './sysDept.hooks'
import type { SysDept } from './sysDept.types'

interface SysDeptTreePanelProps {
  selectedNodeId?: number | null
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: SysDept) => void
  onDelete?: (node: SysDept) => void
}

// 扩展SysDept接口以符合TreeNode
interface SysDeptTreeNode extends SysDept, TreeNode {
  children?: SysDeptTreeNode[]
}

export function SysDeptTreePanel({
  selectedNodeId,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete
}: SysDeptTreePanelProps) {
  // 获取树形数据
  const { data: treeData, isLoading, error } = useSysDeptTree()

  return (
    <TreePanel<SysDeptTreeNode>
      data={treeData as SysDeptTreeNode[]}
      isLoading={isLoading}
      error={error}
      getNodeLabel={(node) => node.deptName}
      searchPlaceholder="搜索部门表..."
      emptyText="暂无部门数据"
      selectedNodeId={selectedNodeId}
      onNodeSelect={onNodeSelect}
      onAdd={onAdd}
      onEdit={onEdit}
      onDelete={onDelete}
      showSearch={true}
      showActions={true}
      showAddRoot={true}
    />
  )
}