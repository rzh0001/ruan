'use client'

import React, { useEffect, useMemo, useRef, useState } from 'react'
import { ChevronDown, ChevronRight, Plus, Building2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { ActionMenu } from '@/components/ActionMenu'
import { DictLabel } from '@/components/DictLabel'
import { TableDataState } from '@/components/DataState'
import { useSysDeptTree } from './sysDept.hooks'
import type { SysDept, SysDeptTreeVO } from './sysDept.types'

/**
 * 展开/折叠控制信号（由父组件触发）
 */
export interface ExpandSignal {
  action: 'expand-all' | 'collapse-all'
  ts: number
}

interface SysDeptTreeTableProps {
  /** 搜索关键词（客户端过滤，匹配部门名称/编码） */
  keyword?: string
  /** 展开/折叠控制信号 */
  expandSignal?: ExpandSignal
  onEdit?: (item: SysDept) => void
  onDelete?: (item: SysDept) => void
  onAddChild?: (parent: SysDept) => void
}

interface TreeRow {
  item: SysDeptTreeVO
  depth: number
  hasChildren: boolean
  isExpanded: boolean
}

/** 递归收集所有有子节点的 ID */
function collectParentIds(nodes: SysDeptTreeVO[], result: Set<number>) {
  nodes.forEach(node => {
    if (node.children && node.children.length > 0) {
      result.add(node.id)
      collectParentIds(node.children, result)
    }
  })
}

/** 按关键词过滤树：保留匹配节点及其子树、以及匹配节点的祖先链 */
function filterTree(nodes: SysDeptTreeVO[], keyword: string): SysDeptTreeVO[] {
  const kw = keyword.toLowerCase()
  const result: SysDeptTreeVO[] = []
  nodes.forEach(node => {
    const nameMatch = node.deptName?.toLowerCase().includes(kw) ?? false
    const codeMatch = node.deptCode?.toLowerCase().includes(kw) ?? false
    const children = node.children && node.children.length > 0 ? filterTree(node.children, keyword) : []
    if (nameMatch || codeMatch || children.length > 0) {
      result.push({ ...node, children })
    }
  })
  return result
}

/** 递归收集过滤后可见节点的所有父节点 ID（用于搜索时自动展开） */
function collectVisibleParentIds(nodes: SysDeptTreeVO[], result: Set<number>) {
  nodes.forEach(node => {
    if (node.children && node.children.length > 0) {
      result.add(node.id)
      collectVisibleParentIds(node.children, result)
    }
  })
}

/**
 * 部门树形表格
 * 以表格形式展示部门层级结构，支持缩进、展开/折叠、搜索过滤
 */
export function SysDeptTreeTable({
  keyword,
  expandSignal,
  onEdit,
  onDelete,
  onAddChild,
}: SysDeptTreeTableProps) {
  const { data: treeData = [], isLoading } = useSysDeptTree()

  // 展开状态（默认全部展开）
  const [expandedKeys, setExpandedKeys] = useState<Set<number>>(() => new Set())
  const initializedRef = useRef(false)

  // 所有含子节点的 ID（用于「全部展开」）
  const allParentIds = useMemo(() => {
    const ids = new Set<number>()
    collectParentIds(treeData, ids)
    return ids
  }, [treeData])

  // 树数据加载完成后默认全部展开（仅首次）
  useEffect(() => {
    if (!initializedRef.current && treeData.length > 0) {
      setExpandedKeys(new Set(allParentIds))
      initializedRef.current = true
    }
  }, [treeData, allParentIds])

  // 监听父组件的展开/折叠信号
  useEffect(() => {
    if (!expandSignal) return
    if (expandSignal.action === 'expand-all') {
      setExpandedKeys(new Set(allParentIds))
    } else {
      setExpandedKeys(new Set())
    }
  }, [expandSignal, allParentIds])

  // 搜索过滤：有关键词时自动展开匹配路径
  const searching = Boolean(keyword && keyword.trim())
  const filteredTree = useMemo(() => {
    if (!searching) return treeData
    return filterTree(treeData, keyword.trim())
  }, [treeData, keyword, searching])

  const searchExpandedIds = useMemo(() => {
    if (!searching) return new Set<number>()
    const ids = new Set<number>()
    collectVisibleParentIds(filteredTree, ids)
    return ids
  }, [searching, filteredTree])

  // 扁平化可见行
  const rows = useMemo(() => {
    const expanded = searching ? searchExpandedIds : expandedKeys
    const result: TreeRow[] = []
    const walk = (nodes: SysDeptTreeVO[], depth: number) => {
      nodes.forEach(node => {
        const hasChildren = !!node.children && node.children.length > 0
        const isExpanded = hasChildren && expanded.has(node.id)
        result.push({ item: node, depth, hasChildren, isExpanded })
        if (isExpanded && node.children) {
          walk(node.children, depth + 1)
        }
      })
    }
    walk(filteredTree, 0)
    return result
  }, [filteredTree, expandedKeys, searching, searchExpandedIds])

  // 切换单个节点展开状态
  const toggleExpand = (id: number) => {
    setExpandedKeys(prev => {
      const next = new Set(prev)
      if (next.has(id)) {
        next.delete(id)
      } else {
        next.add(id)
      }
      return next
    })
  }

  const renderActions = (row: TreeRow) => (
    <div className="flex items-center justify-center gap-1">
      <Button
        variant="ghost"
        size="sm"
        className="h-7 px-2 text-muted-foreground hover:text-foreground"
        onClick={() => onAddChild?.(row.item)}
      >
        <Plus className="h-3.5 w-3.5 mr-0.5" />
        添加下级
      </Button>
      <ActionMenu
        record={row.item}
        showView={false}
        onEdit={(item) => onEdit?.(item)}
        onDelete={(item) => onDelete?.(item)}
      />
    </div>
  )

  return (
    <div className="border bg-card relative">
      {/* 加载遮罩 */}
      {isLoading && (
        <div className="absolute inset-0 bg-card/75 flex items-center justify-center z-20">
          <div className="flex items-center space-x-2">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-primary"></div>
            <span className="text-muted-foreground">加载中...</span>
          </div>
        </div>
      )}
      <div className="overflow-x-auto">
        <Table className="w-full">
          <TableHeader>
            <TableRow>
              <TableHead className="py-2 px-3 whitespace-nowrap min-w-[240px]">部门名称</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">部门编码</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">部门层级</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">状态</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">显示顺序</TableHead>
              <TableHead className="py-2 px-3 text-center whitespace-nowrap w-44">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableDataState
              colSpan={6}
              loading={isLoading}
              error={null}
              empty={rows.length === 0}
              emptyText={searching ? '未找到匹配的部门' : '暂无部门数据'}
            >
              {rows.map((row) => (
                <TableRow key={row.item.id} className="h-9 hover:bg-muted/50">
                  {/* 部门名称：缩进 + 展开箭头 + 图标 */}
                  <TableCell
                    className="py-1.5 px-3 whitespace-nowrap"
                    style={{ paddingLeft: `${16 + row.depth * 24}px` }}
                  >
                    <div className="flex items-center gap-1.5">
                      {row.hasChildren ? (
                        <Button
                          variant="ghost"
                          size="icon"
                          className="h-5 w-5 p-0 shrink-0"
                          onClick={() => toggleExpand(row.item.id)}
                          title={row.isExpanded ? '折叠' : '展开'}
                        >
                          {row.isExpanded
                            ? <ChevronDown className="h-4 w-4" />
                            : <ChevronRight className="h-4 w-4" />}
                        </Button>
                      ) : (
                        <span className="w-5 shrink-0" />
                      )}
                      <Building2 size={16} className="shrink-0 text-muted-foreground" />
                      <span className="font-medium">{row.item.deptName || '-'}</span>
                    </div>
                  </TableCell>
                  {/* 部门编码 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap text-muted-foreground">
                    {row.item.deptCode || '-'}
                  </TableCell>
                  {/* 部门层级 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap">
                    {row.item.deptLevel ?? '-'}
                  </TableCell>
                  {/* 状态 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap">
                    <DictLabel
                      dictCode="YES_NO"
                      value={row.item.status}
                      mode="badge"
                      useTagColor={true}
                    />
                  </TableCell>
                  {/* 显示顺序 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap">
                    {row.item.sortOrder ?? '-'}
                  </TableCell>
                  {/* 操作 */}
                  <TableCell className="py-1.5 px-3 text-center whitespace-nowrap">
                    {renderActions(row)}
                  </TableCell>
                </TableRow>
              ))}
            </TableDataState>
          </TableBody>
        </Table>
      </div>
    </div>
  )
}
