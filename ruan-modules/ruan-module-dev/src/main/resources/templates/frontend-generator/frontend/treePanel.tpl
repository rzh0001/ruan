'use client'

import React from 'react'
import { TreePanel, type TreeNode } from '@/components/TreePanel'
import { use#(className)Tree } from './#(entityName).hooks'
import type { #(className) } from './#(entityName).types'

interface #(className)TreePanelProps {
  selectedNodeId?: number | null
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: #(className)) => void
  onDelete?: (node: #(className)) => void
}

// 扩展#(className)接口以符合TreeNode
interface #(className)TreeNode extends #(className), TreeNode {
  children?: #(className)TreeNode[]
}

export function #(className)TreePanel({
  selectedNodeId,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete
}: #(className)TreePanelProps) {
  // 获取树形数据
  const { data: treeData, isLoading, error } = use#(className)Tree()

  return (
    <TreePanel<#(className)TreeNode>
      data={treeData as #(className)TreeNode[]}
      isLoading={isLoading}
      error={error}
      getNodeLabel={(node) => node.#(treeNameField)}
      searchPlaceholder="搜索#(tableComment)..."
      emptyText="暂无#(tableComment)数据"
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