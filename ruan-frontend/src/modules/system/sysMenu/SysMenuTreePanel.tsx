'use client'

import React from 'react'
import { TreePanel, type TreeNode } from '@/components/TreePanel'
import { useSysMenuTree } from './sysMenu.hooks'
import type { SysMenu } from './sysMenu.types'

interface SysMenuTreePanelProps {
  selectedNodeId?: number | null
  onNodeSelect?: (nodeId: number | null) => void
  onAdd?: (parentId?: number) => void
  onEdit?: (node: SysMenu) => void
  onDelete?: (node: SysMenu) => void
}

// 扩展SysMenu接口以符合TreeNode
interface SysMenuTreeNode extends SysMenu, TreeNode {
  children?: SysMenuTreeNode[]
}

export function SysMenuTreePanel({
  selectedNodeId,
  onNodeSelect,
  onAdd,
  onEdit,
  onDelete
}: SysMenuTreePanelProps) {
  // 获取树形数据
  const { data: treeData, isLoading, error } = useSysMenuTree()

  return (
    <TreePanel<SysMenuTreeNode>
      data={treeData as SysMenuTreeNode[]}
      isLoading={isLoading}
      error={error}
      getNodeLabel={(node) => node.menuName}
      searchPlaceholder="搜索菜单表..."
      emptyText="暂无菜单数据"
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