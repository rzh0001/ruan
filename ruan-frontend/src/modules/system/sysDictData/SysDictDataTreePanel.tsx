'use client'

import React from 'react'
import { TreePanel, type TreeNode } from '@/components/TreePanel'
import { useSysDictDataTree } from './sysDictData.hooks'
import type { SysDictData } from './sysDictData.types'

interface SysDictDataTreePanelProps {
  selectedNodeId?: number | null
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: SysDictData) => void
  onDelete?: (node: SysDictData) => void
}

// 扩展SysDictData接口以符合TreeNode
interface SysDictDataTreeNode extends SysDictData, TreeNode {
  children?: SysDictDataTreeNode[]
}

export function SysDictDataTreePanel({
  selectedNodeId,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete
}: SysDictDataTreePanelProps) {
  // 获取树形数据
  const { data: treeData, isLoading, error } = useSysDictDataTree()

  return (
    <TreePanel<SysDictDataTreeNode>
      data={treeData as SysDictDataTreeNode[]}
      isLoading={isLoading}
      error={error}
      getNodeLabel={(node) => node.dictLabel}
      searchPlaceholder="搜索字典数据表..."
      emptyText="暂无字典数据表数据"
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