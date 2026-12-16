'use client'

import React, { useEffect, useMemo, useRef, useState } from 'react'
import {ChevronDown, ChevronRight, Plus, Building2, Eye} from 'lucide-react'
import {Button} from '@/components/ui/button'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {Can} from '@/components/Can'
import {DictLabel} from '@/components/DictLabel'
import {TableDataState} from '@/components/DataState'
import { DICT } from '@/lib/dictCodes'
import { usePermission } from '@/hooks/usePermission'
import {useSysDeptTree, sysDeptApi} from './sysDept.data'
import type {SysDept, SysDeptTreeVO, SysDeptCreateDto, SysDeptUpdateDto} from './sysDept.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {TextField, NumberField, SelectClearField, PhoneField, DictClearField} from '@/components/form'
import {Table, TableBody, TableCell, TableHeader, TableRow} from '@/components/ui/table'
import {
  SortableTableHead,
  nextSortState,
  sortTreeByKey,
  type TableSortState,
} from '@/components/TableSortHead'
import {RecordDetailDialog, statusBadge, EmptyValue, type DetailField, type DetailTab} from '@/components/RecordDetailDialog'
/**
 * 展开/折叠控制信号（由父组件触发）
 */
export interface ExpandSignal {
  action: 'expand-all' | 'collapse-all'
  seq: number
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
function collectParentIds(nodes: SysDeptTreeVO[], result: Set<string>) {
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
function collectVisibleParentIds(nodes: SysDeptTreeVO[], result: Set<string>) {
  nodes.forEach(node => {
    if (node.children && node.children.length > 0) {
      result.add(node.id)
      collectVisibleParentIds(node.children, result)
    }
  })
}

/** 扁平化树节点（兼容接口返回层级或平铺结构） */
function flattenTreeNodes(nodes: SysDeptTreeVO[]): SysDeptTreeVO[] {
  const result: SysDeptTreeVO[] = []
  nodes.forEach(node => {
    result.push(node)
    if (node.children && node.children.length > 0) {
      result.push(...flattenTreeNodes(node.children))
    }
  })
  return result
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
  const { hasPermission } = usePermission()

  // 详情弹窗
  const [detailOpen, setDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysDeptTreeVO | null>(null)
  const openDetailDialog = (item: SysDeptTreeVO) => {
    setDetailItem(item)
    setDetailOpen(true)
  }

  const detailBasicFields: DetailField<SysDeptTreeVO>[] = [
    { label: '部门名称', key: 'deptName' },
    { label: '部门编码', key: 'deptCode' },
    { label: '上级部门', key: 'parentName' },
    { label: '部门主管', key: 'leaderName' },
    { label: '状态', key: 'status', render: (record) => statusBadge(record.status, DICT.ENABLE_STATUS) },
    { label: '显示顺序', key: 'sortOrder' },
  ]

  const detailTabs: DetailTab<SysDeptTreeVO>[] = [
    { key: 'basic', label: '基本信息', fields: detailBasicFields },
    {
      key: 'children',
      label: '下级部门',
      load: async (record) => {
        const response = await sysDeptApi.getTree()
        const nodes = (response.data ?? []) as SysDeptTreeVO[]
        const children = flattenTreeNodes(nodes).filter((node) => node.parentId === record.id)
        if (children.length === 0) {
          return <div className="py-6 text-center text-sm text-muted-foreground">暂无下级部门</div>
        }
        return (
          <div className="divide-y rounded-(--radius-ui-btn) border">
            {children.map((child) => (
              <div key={child.id} className="flex items-center gap-3 px-3 py-2 text-sm">
                <span className="font-medium">{child.deptName || <EmptyValue />}</span>
                <span className="text-muted-foreground">{child.deptCode || <EmptyValue />}</span>
                <span className="ml-auto">{statusBadge(child.status, DICT.ENABLE_STATUS)}</span>
              </div>
            ))}
          </div>
        )
      },
    },
  ]

  // 展开状态（默认全部展开）
  const [expandedKeys, setExpandedKeys] = useState<Set<string>>(() => new Set())
  const initializedRef = useRef(false)
  // 记录已处理信号的单调序号，用 ref 守卫避免同一信号因 allParentIds 变化被重复处理
  const lastExpandSignalSeqRef = useRef<number | null>(null)

  // 所有含子节点的 ID（用于「全部展开」）
  const allParentIds = useMemo(() => {
    const ids = new Set<string>()
    collectParentIds(treeData, ids)
    return ids
  }, [treeData])

  // 树数据加载完成后默认全部展开（仅首次）
  useEffect(() => {
    if (!initializedRef.current && treeData.length > 0) {
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setExpandedKeys(new Set(allParentIds))
      initializedRef.current = true
    }
  }, [treeData, allParentIds])

  // 监听父组件的展开/折叠信号（仅处理新信号，与上方初始化 effect 同样用 ref 守卫）
  useEffect(() => {
    if (expandSignal && lastExpandSignalSeqRef.current !== expandSignal.seq) {
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setExpandedKeys(expandSignal.action === 'expand-all' ? new Set(allParentIds) : new Set<string>())
      lastExpandSignalSeqRef.current = expandSignal.seq
    }
  }, [expandSignal, allParentIds])

  // 搜索过滤：有关键词时自动展开匹配路径
  const searching = Boolean(keyword && keyword.trim())
  const filteredTree = useMemo(() => {
    if (!searching) return treeData
    return filterTree(treeData, keyword ?? '')
  }, [treeData, keyword, searching])

  const searchExpandedIds = useMemo(() => {
    if (!searching) return new Set<string>()
    const ids = new Set<string>()
    collectVisibleParentIds(filteredTree, ids)
    return ids
  }, [searching, filteredTree])

  // 表头排序：当前数据客户端排序，升 → 降 → 取消
  const [sort, setSort] = useState<TableSortState | null>(null)
  const handleSort = React.useCallback((key: string) => {
    setSort(current => nextSortState(current, key))
  }, [])
  const sortedTree = useMemo(() => sortTreeByKey(filteredTree, sort), [filteredTree, sort])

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
    walk(sortedTree, 0)
    return result
  }, [sortedTree, expandedKeys, searching, searchExpandedIds])

  // 切换单个节点展开状态
  const toggleExpand = (id: string) => {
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

  // 编辑/删除操作配置（列表下拉与详情按钮组共用同一份定义）
  const getActionProps = (item: SysDeptTreeVO): ActionMenuProps<SysDeptTreeVO> => ({
    record: item,
    onEdit: (item) => onEdit?.(item),
    onDelete: (item) => onDelete?.(item),
    editPermission: 'system:dept:update',
    deletePermission: 'system:dept:delete',
  })

  const renderActions = (row: TreeRow) => (
    <div className="flex items-center justify-center gap-1">
      <Can code="system:dept:create">
        <Button
          variant="ghost"
          size="sm"
          className="h-7 px-2 text-muted-foreground hover:text-foreground"
          onClick={() => onAddChild?.(row.item)}
        >
          <Plus className="h-3.5 w-3.5 mr-0.5" />
          添加下级
        </Button>
      </Can>
      <Can code="system:dept:view">
        <Button
          variant="ghost"
          size="sm"
          className="h-7 px-1.5 text-muted-foreground hover:text-foreground"
          onClick={() => openDetailDialog(row.item)}
          title="详情"
        >
          <Eye className="h-3.5 w-3.5 mr-0.5" />
          详情
        </Button>
      </Can>
      <ActionMenu {...getActionProps(row.item)} />
    </div>
  )

  return (
    <div className="border bg-card relative rounded-(--radius-ui-card)">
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
              <SortableTableHead sortKey="deptName" sort={sort} onSort={handleSort} className="min-w-[240px]">部门名称</SortableTableHead>
              <SortableTableHead sortKey="deptCode" sort={sort} onSort={handleSort}>部门编码</SortableTableHead>
              <SortableTableHead sortKey="deptLevel" sort={sort} onSort={handleSort}>部门层级</SortableTableHead>
              <SortableTableHead sortKey="status" sort={sort} onSort={handleSort}>状态</SortableTableHead>
              <SortableTableHead sortKey="sortOrder" sort={sort} onSort={handleSort}>显示顺序</SortableTableHead>
              <SortableTableHead className="w-44">操作</SortableTableHead>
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
                <TableRow
                  key={row.item.id}
                  className="h-9 hover:bg-muted/50 cursor-pointer"
                  onDoubleClick={(event) => {
                    const target = event.target as HTMLElement
                    if (target.closest('button, a, input')) return
                    if (!hasPermission('system:dept:view')) return
                    openDetailDialog(row.item)
                  }}
                >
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
                      dictCode={DICT.ENABLE_STATUS}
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
      {/* 双击行 / 查看详情 */}
      <RecordDetailDialog
        open={detailOpen}
        onOpenChange={setDetailOpen}
        title="部门详情"
        record={detailItem}
        recordName={detailItem?.deptName}
        subtitle={
          detailItem
            ? `${detailItem.deptName ?? ''}${detailItem.deptCode ? ` · ${detailItem.deptCode}` : ''}`
            : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            部
          </div>
        }
        variant="tabs"
        tabs={detailTabs}
        footer={
          detailItem ? (
            <DetailActionButtons
              {...getActionProps(detailItem)}
              onBeforeAction={() => setDetailOpen(false)}
            />
          ) : null
        }
      />
    </div>
  )
}

// 表单验证模式
const sysDeptSchema = z.object({
  deptName: z.string().max(50, '长度不能超过50个字符').min(1, '部门名称不能为空'),
  parentId: z.string().nullable().optional(),
  deptCode: z.string().optional(), // 添加deptCode字段
  deptLevel: z.number().optional(), // 添加deptLevel字段
  deptPath: z.string().optional(), // 添加deptPath字段
  leaderAccountId: z.string().nullable().optional(),
  phone: z.string().max(20, '长度不能超过20个字符').optional(),
  email: z.union([z.string().email('请输入有效的邮箱地址').max(50, '长度不能超过50个字符'), z.literal('')]).optional(),
  status: z.number().int('请输入整数').optional(),
  sortOrder: z.number().int('请输入整数').optional(),
})

type SysDeptFormData = z.infer<typeof sysDeptSchema>

interface SysDeptFormProps {
  initialData?: SysDept
  parentId?: string // 预设的父节点ID，用于添加子项时自动带入上级节点
  onSubmit: (data: SysDeptCreateDto | SysDeptUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysDeptForm({ initialData, parentId, onSubmit, onCancel, loading }: SysDeptFormProps) {
  // 获取树形数据
  const { data: treeData = [], isLoading: treeLoading } = useSysDeptTree()

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: '' }]
    
    const flattenTree = (nodes: SysDeptTreeVO[], level = 0): void => {
      nodes.forEach(node => {
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${node.deptName}`,
          value: node.id
        })
        
        if (node.children && node.children.length > 0) {
          flattenTree(node.children, level + 1)
        }
      })
    }
    
    flattenTree(treeData)
    return options
  }, [treeData])

  const form = useForm<SysDeptFormData>({
    resolver: zodResolver(sysDeptSchema),
    defaultValues: {
      deptName: initialData?.deptName ?? '',
      parentId: initialData?.parentId ?? parentId ?? null,
      deptCode: initialData?.deptCode ?? '',
      deptLevel: initialData?.deptLevel ?? 0,
      deptPath: initialData?.deptPath ?? '',
      leaderAccountId: initialData?.leaderAccountId ?? null,
      phone: initialData?.phone ?? '',
      email: initialData?.email ?? '',
      status: initialData?.status ?? 1,
      sortOrder: initialData?.sortOrder ?? 0,
    },
  })

  const handleSubmit = (data: SysDeptFormData) => {
    const parentId = (data.parentId === '' || data.parentId == null) ? null : data.parentId
    const leaderAccountId = (data.leaderAccountId === '' || data.leaderAccountId == null) ? null : data.leaderAccountId
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        parentId,
        leaderAccountId,
        id: initialData.id,
        version: initialData.version,
      } as SysDeptUpdateDto)
    } else {
      // 创建模式
      onSubmit({ ...data, parentId, leaderAccountId } as SysDeptCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="deptName"
              label="部门名称"
              required
              placeholder="请输入部门名称"
              disabled={loading}
            />
            <SelectClearField
              control={form.control}
              name="parentId"
              label="上级部门"
              options={parentOptions}
              placeholder="请选择上级部门"
              disabled={loading || treeLoading}
            />
            
            {/* 显示自动生成的字段（只读） */}
            {initialData && (
              <>
                <TextField
                  control={form.control}
                  name="deptCode"
                  label="部门编码"
                  placeholder="系统自动生成"
                  disabled={true}
                />
                <NumberField
                  control={form.control}
                  name="deptLevel"
                  label="部门层级"
                  placeholder="系统自动生成"
                  disabled={true}
                />
                <TextField
                  control={form.control}
                  name="deptPath"
                  label="部门路径"
                  placeholder="系统自动生成"
                  disabled={true}
                />
              </>
            )}
            
            <TextField
              control={form.control}
              name="leaderAccountId"
              label="部门主管"
              placeholder="请输入部门主管账户UUID"
              disabled={loading}
            />
            <PhoneField
              control={form.control}
              name="phone"
              label="联系电话"
              placeholder="请输入联系电话"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="email"
              label="邮箱"
              type="text"
              placeholder="请输入邮箱"
              disabled={loading}
            />
            <DictClearField
              control={form.control}
              name="status"
              label="状态"
              dictCode={DICT.ENABLE_STATUS}
              placeholder="请选择状态"
              disabled={loading}
              valueType="number"
            />
            <NumberField
              control={form.control}
              name="sortOrder"
              label="显示顺序"
              placeholder="请输入显示顺序"
              disabled={loading}
            />
          </div>

          <div className="flex justify-end space-x-3 pt-6 border-t border-border">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '保存中...' : (initialData ? '更新' : '创建')}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}
