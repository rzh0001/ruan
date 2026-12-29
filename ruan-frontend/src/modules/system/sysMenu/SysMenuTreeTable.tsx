'use client'

import React, { forwardRef, useImperativeHandle, useMemo, useState } from 'react'
import {ChevronDown, ChevronRight, Plus, Eye} from 'lucide-react'
import {Button} from '@/components/ui/button'
import { ActionMenu, type ActionMenuProps } from '@/components/ActionMenu'
import { DetailActionButtons } from '@/components/DetailActionButtons'
import {DictLabel} from '@/components/DictLabel'
import {TableDataState} from '@/components/DataState'
import {Icon} from '@/components/ui/Icon'
import { DICT } from '@/lib/dictCodes'
import { usePermission } from '@/hooks/usePermission'
import {useSysMenuTree, sysMenuApi} from './sysMenu.data'
import type {SysMenu, SysMenuTreeVO, SysMenuCreateDto, SysMenuUpdateDto} from './sysMenu.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {TextField, NumberField, SelectClearField, DictClearField, IconField} from '@/components/form'
import {Table, TableBody, TableCell, TableHeader, TableRow} from '@/components/ui/table'
import {
  SortableTableHead,
  nextSortState,
  sortTreeByKey,
  type TableSortState,
} from '@/components/TableSortHead'
import {RecordDetailDialog, statusBadge, EmptyValue, type DetailField, type DetailTab} from '@/components/RecordDetailDialog'
export interface SysMenuTreeTableRef {
  expandAll: () => void
  collapseAll: () => void
}

interface SysMenuTreeTableProps {
  /** 搜索关键词（客户端过滤，匹配菜单名称/编码） */
  keyword?: string
  onEdit?: (item: SysMenu) => void
  onDelete?: (item: SysMenu) => void
  onAddChild?: (parent: SysMenu) => void
  /** 当前选中的应用ID：列表/树/表单按应用隔离 */
  appId?: string
  /** 当前选中的应用名称（详情展示用） */
  appName?: string
}

interface TreeRow {
  item: SysMenuTreeVO
  depth: number
  hasChildren: boolean
  isExpanded: boolean
}

/** 递归收集所有有子节点的 ID */
function collectParentIds(nodes: SysMenuTreeVO[], result: Set<string>) {
  nodes.forEach(node => {
    if (node.children && node.children.length > 0) {
      result.add(node.id)
      collectParentIds(node.children, result)
    }
  })
}

/** 按关键词过滤树：保留匹配节点及其子树、以及匹配节点的祖先链 */
function filterTree(nodes: SysMenuTreeVO[], keyword: string): SysMenuTreeVO[] {
  const kw = keyword.toLowerCase()
  const result: SysMenuTreeVO[] = []
  nodes.forEach(node => {
    const nameMatch = node.menuName?.toLowerCase().includes(kw) ?? false
    const codeMatch = node.menuCode?.toLowerCase().includes(kw) ?? false
    const children = node.children && node.children.length > 0 ? filterTree(node.children, keyword) : []
    if (nameMatch || codeMatch || children.length > 0) {
      result.push({ ...node, children })
    }
  })
  return result
}

/** 递归收集过滤后可见节点的所有父节点 ID（用于搜索时自动展开） */
function collectVisibleParentIds(nodes: SysMenuTreeVO[], result: Set<string>) {
  nodes.forEach(node => {
    if (node.children && node.children.length > 0) {
      result.add(node.id)
      collectVisibleParentIds(node.children, result)
    }
  })
}

/** 扁平化树节点（兼容接口返回层级或平铺结构） */
function flattenTreeNodes(nodes: SysMenuTreeVO[]): SysMenuTreeVO[] {
  const result: SysMenuTreeVO[] = []
  nodes.forEach(node => {
    result.push(node)
    if (node.children && node.children.length > 0) {
      result.push(...flattenTreeNodes(node.children))
    }
  })
  return result
}

/**
 * 菜单树形表格
 * 以表格形式展示菜单层级结构，支持缩进、展开/折叠、搜索过滤
 */
export const SysMenuTreeTable = forwardRef<SysMenuTreeTableRef, SysMenuTreeTableProps>(function SysMenuTreeTable(
  { keyword, onEdit, onDelete, onAddChild, appId, appName },
  ref
) {
  const { data: treeData = [], isLoading } = useSysMenuTree(appId)
  const { hasPermission } = usePermission()

  // 详情弹窗
  const [detailOpen, setDetailOpen] = useState(false)
  const [detailItem, setDetailItem] = useState<SysMenuTreeVO | null>(null)
  const openDetailDialog = (item: SysMenuTreeVO) => {
    setDetailItem(item)
    setDetailOpen(true)
  }

  // 菜单实体在当前类型定义中无 status 字段，按后端实际返回 conditionally 展示
  const menuHasStatus =
    detailItem != null && (detailItem as SysMenuTreeVO & { status?: number }).status !== undefined

  const detailBasicFields: DetailField<SysMenuTreeVO>[] = [
    { label: '菜单名称', key: 'menuName' },
    { label: '菜单编码', key: 'menuCode' },
    ...(appName
      ? [{ label: '归属应用', key: 'appId', render: () => appName } as DetailField<SysMenuTreeVO>]
      : []),
    { label: '上级菜单', key: 'parentName' },
    {
      label: '菜单类型',
      key: 'menuType',
      render: (record) => (
        <DictLabel
          dictCode={DICT.MENU_TYPE}
          value={record.menuType}
          mode="badge"
          useTagColor={true}
        />
      ),
    },
    { label: '显示顺序', key: 'sortOrder' },
    ...(menuHasStatus
      ? [{
          label: '状态',
          key: 'status',
          render: (record: SysMenuTreeVO) =>
            statusBadge((record as SysMenuTreeVO & { status?: number }).status, DICT.ENABLE_STATUS),
        }]
      : []),
  ]

  const detailTabs: DetailTab<SysMenuTreeVO>[] = [
    { key: 'basic', label: '基本信息', fields: detailBasicFields },
    {
      key: 'children',
      label: '下级菜单',
      load: async (record) => {
        const response = await sysMenuApi.getTree(appId)
        const nodes = (response.data ?? []) as SysMenuTreeVO[]
        const children = flattenTreeNodes(nodes).filter((node) => node.parentId === record.id)
        if (children.length === 0) {
          return <div className="py-6 text-center text-sm text-muted-foreground">暂无下级菜单</div>
        }
        return (
          <div className="divide-y rounded-(--radius-ui-btn) border">
            {children.map((child) => (
              <div key={child.id} className="flex items-center gap-3 px-3 py-2 text-sm">
                <span className="font-medium">{child.menuName || <EmptyValue />}</span>
                <span className="text-muted-foreground">{child.menuCode || <EmptyValue />}</span>
                <span className="ml-auto flex items-center gap-2">
                  <DictLabel
                    dictCode={DICT.MENU_TYPE}
                    value={child.menuType}
                    mode="badge"
                    useTagColor={true}
                  />
                  {menuHasStatus && statusBadge((child as SysMenuTreeVO & { status?: number }).status, DICT.ENABLE_STATUS)}
                </span>
              </div>
            ))}
          </div>
        )
      },
    },
  ]

  // 所有含子节点的 ID（用于「全部展开」）
  const allParentIds = useMemo(() => {
    const ids = new Set<string>()
    collectParentIds(treeData, ids)
    return ids
  }, [treeData])

  const [userExpandedKeys, setUserExpandedKeys] = useState<Set<string> | null>(null)
  const expandedKeys = useMemo(
    () => userExpandedKeys ?? new Set(allParentIds),
    [userExpandedKeys, allParentIds]
  )

  useImperativeHandle(ref, () => ({
    expandAll: () => setUserExpandedKeys(new Set(allParentIds)),
    collapseAll: () => setUserExpandedKeys(new Set<string>()),
  }), [allParentIds])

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
    const walk = (nodes: SysMenuTreeVO[], depth: number) => {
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

  const toggleExpand = (id: string) => {
    setUserExpandedKeys(prev => {
      const base = prev ?? new Set(allParentIds)
      const next = new Set(base)
      if (next.has(id)) {
        next.delete(id)
      } else {
        next.add(id)
      }
      return next
    })
  }

  // 编辑/删除操作配置（列表下拉与详情按钮组共用同一份定义）
  const getListActionProps = (item: SysMenuTreeVO): ActionMenuProps<SysMenuTreeVO> => ({
    record: item,
    onEdit: (item) => onEdit?.(item),
    onDelete: (item) => onDelete?.(item),
    editPermission: 'system:menu:update',
    deletePermission: 'system:menu:delete',
    customActions: [
      ...(hasPermission('system:menu:create') && item.menuType !== 3
        ? [{
            key: 'add-child',
            label: '添加下级',
            icon: <Plus className="h-4 w-4" />,
            onClick: () => onAddChild?.(item),
          }]
        : []),
      ...(hasPermission('system:menu:view')
        ? [{
            key: 'detail',
            label: '详情',
            icon: <Eye className="h-4 w-4" />,
            onClick: () => openDetailDialog(item),
          }]
        : []),
    ],
  })

  // 详情弹窗 footer 只保留编辑/删除，不复用列表的「详情/添加下级」下拉项（避免自指操作）
  const getDetailActionProps = (item: SysMenuTreeVO): ActionMenuProps<SysMenuTreeVO> => ({
    ...getListActionProps(item),
    customActions: [],
  })

  const renderActions = (row: TreeRow) => (
    <div className="flex items-center justify-center">
      <ActionMenu {...getListActionProps(row.item)} />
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
        {/* table-fixed + width:100% + minWidth：仅名称列留 auto 吸收宽屏剩余空间，
            其余列显式定宽；窄屏由 minWidth 触发横向滚动（与共享 DataTable 同口径） */}
        <Table className="w-full table-fixed" style={{ minWidth: 664 }}>
          <colgroup>
            <col />
            <col style={{ width: 160 }} />
            <col style={{ width: 100 }} />
            <col style={{ width: 100 }} />
            <col style={{ width: 64 }} />
          </colgroup>
          <TableHeader>
            <TableRow>
              <SortableTableHead sortKey="menuName" sort={sort} onSort={handleSort}>菜单名称</SortableTableHead>
              <SortableTableHead sortKey="menuCode" sort={sort} onSort={handleSort}>菜单编码</SortableTableHead>
              <SortableTableHead sortKey="menuType" sort={sort} onSort={handleSort}>菜单类型</SortableTableHead>
              <SortableTableHead sortKey="sortOrder" sort={sort} onSort={handleSort}>显示顺序</SortableTableHead>
              <SortableTableHead className="text-center">操作</SortableTableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableDataState
              colSpan={5}
              loading={isLoading}
              error={null}
              empty={rows.length === 0}
              emptyText={searching ? '未找到匹配的菜单' : '暂无菜单数据'}
            >
              {rows.map((row) => (
                <TableRow
                  key={row.item.id}
                  className="h-9 hover:bg-muted/50 cursor-pointer"
                  onDoubleClick={(event) => {
                    const target = event.target as HTMLElement
                    if (target.closest('button, a, input')) return
                    if (!hasPermission('system:menu:view')) return
                    openDetailDialog(row.item)
                  }}
                >
                  {/* 菜单名称：缩进 + 展开箭头 + 类型图标 */}
                  <TableCell
                    className="py-1.5 px-3 whitespace-nowrap overflow-hidden"
                    style={{ paddingLeft: `${16 + row.depth * 24}px` }}
                  >
                    <div className="flex items-center gap-1.5 min-w-0">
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
                      {/* 菜单配置的图标 */}
                      <Icon name={row.item.icon} size={16} className="shrink-0 text-muted-foreground" />
                      <span className="font-medium truncate" title={row.item.menuName}>{row.item.menuName || '-'}</span>
                    </div>
                  </TableCell>
                  {/* 菜单编码 */}
                  <TableCell
                    className="py-1.5 px-3 whitespace-nowrap overflow-hidden text-ellipsis text-muted-foreground"
                    title={row.item.menuCode || undefined}
                  >
                    {row.item.menuCode || '-'}
                  </TableCell>
                  {/* 菜单类型 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap">
                    <DictLabel
                      dictCode={DICT.MENU_TYPE}
                      value={row.item.menuType}
                      mode="badge"
                      useTagColor={true}
                    />
                  </TableCell>
                  {/* 显示顺序 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap">
                    {row.item.sortOrder ?? '-'}
                  </TableCell>
                  {/* 操作：固定 64px 并居中（与共享 DataTable 一致） */}
                  <TableCell className="py-1.5 px-0 text-center whitespace-nowrap">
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
        title="菜单详情"
        record={detailItem}
        recordName={detailItem?.menuName}
        subtitle={
          detailItem
            ? `${detailItem.menuName ?? ''}${detailItem.menuCode ? ` · ${detailItem.menuCode}` : ''}`
            : undefined
        }
        icon={
          <div className="flex h-9 w-9 items-center justify-center rounded-(--radius-ui-card) bg-foreground text-sm font-semibold text-background">
            菜
          </div>
        }
        variant="tabs"
        tabs={detailTabs}
        footer={
          detailItem ? (
            <DetailActionButtons
              {...getDetailActionProps(detailItem)}
              onBeforeAction={() => setDetailOpen(false)}
            />
          ) : null
        }
      />
    </div>
  )
})

// 表单验证模式
const sysMenuSchema = z.object({
  appId: z.string().min(1, '所属应用不能为空'),
  menuName: z.string().max(50, '长度不能超过50个字符').min(1, '菜单名称不能为空'),
  menuCode: z.string().max(100, '长度不能超过100个字符').optional(),
  parentId: z.string().nullable().optional(),
  menuType: z.number().int('请输入整数'),
  path: z.string().max(200, '长度不能超过200个字符').optional(),
  component: z.string().max(200, '长度不能超过200个字符').optional(),
  redirect: z.string().max(200, '长度不能超过200个字符').optional(),
  icon: z.string().max(50, '长度不能超过50个字符').min(1, '图标不能为空'),
  isHidden: z.number().int('请输入整数').optional(),
  isCache: z.number().int('请输入整数').optional(),
  permissionCode: z.string().max(100, '长度不能超过100个字符').optional(),
  sortOrder: z.number().int('请输入整数').optional(),
})

type SysMenuFormData = z.infer<typeof sysMenuSchema>

interface SysMenuFormProps {
  initialData?: SysMenu
  parentId?: string // 预设的父节点ID，用于添加子项时自动带入上级菜单
  /** 当前选中的应用ID（创建时必填；编辑时不可跨应用迁移） */
  appId?: string
  /** 当前选中的应用名称（展示用） */
  appName?: string
  treeData?: SysMenuTreeVO[] // 新增：从父组件传递树形数据，避免重复请求
  onSubmit: (data: SysMenuCreateDto | SysMenuUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysMenuForm({
  initialData,
  parentId,
  appId,
  appName,
  treeData,
  onSubmit,
  onCancel,
  loading,
}: SysMenuFormProps) {
  const formAppId = initialData?.appId ?? appId ?? ''
  // 如果没有传递 treeData，则从 hook 获取（向后兼容）
  const { data: hookTreeData = [], isLoading: treeLoading } = useSysMenuTree(formAppId || undefined)
  const finalTreeData = treeData || hookTreeData
  const isTreeLoading = treeData ? false : treeLoading
  const editingId = initialData?.id

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: '' }]
    const excludedIds = new Set<string>()
    if (editingId) {
      const collect = (nodes: SysMenuTreeVO[]) => {
        nodes.forEach((node) => {
          if (node.id === editingId) {
            const collectSubtree = (children?: SysMenuTreeVO[]) => {
              children?.forEach((child) => {
                excludedIds.add(child.id)
                collectSubtree(child.children)
              })
            }
            excludedIds.add(node.id)
            collectSubtree(node.children)
          } else if (node.children) {
            collect(node.children)
          }
        })
      }
      collect(finalTreeData)
    }
    
    const flattenTree = (nodes: SysMenuTreeVO[], level = 0): void => {
      nodes.forEach(node => {
        if (excludedIds.has(node.id)) return
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${node.menuName}`,
          value: node.id
        })
        
        if (node.children && node.children.length > 0) {
          flattenTree(node.children, level + 1)
        }
      })
    }
    
    flattenTree(finalTreeData)
    return options
  }, [finalTreeData, editingId])

  const appOptions = useMemo(() => {
    if (!formAppId) return []
    return [{ label: appName || formAppId, value: formAppId }]
  }, [appName, formAppId])

  const form = useForm<SysMenuFormData>({
    resolver: zodResolver(sysMenuSchema),
    defaultValues: {
      appId: formAppId,
      menuName: initialData?.menuName ?? '',
      menuCode: initialData?.menuCode ?? '',
      parentId: initialData?.parentId ?? parentId ?? null, // 优先使用传入的parentId
      menuType: initialData?.menuType ?? 2,
      path: initialData?.path ?? '',
      component: initialData?.component ?? '',
      redirect: initialData?.redirect ?? '',
      icon: initialData?.icon ?? '',
      isHidden: initialData?.isHidden ?? 0,
      isCache: initialData?.isCache ?? 0,
      permissionCode: initialData?.permissionCode ?? '',
      sortOrder: initialData?.sortOrder ?? 0,
    },
  })

  const handleSubmit = (data: SysMenuFormData) => {
    const parentId = (data.parentId === '' || data.parentId == null) ? null : data.parentId
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        parentId,
        id: initialData.id,
        version: initialData.version,
      } as SysMenuUpdateDto)
    } else {
      // 创建模式
      onSubmit({ ...data, parentId } as SysMenuCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <SelectClearField
              control={form.control}
              name="appId"
              label="所属应用"
              options={appOptions}
              placeholder="请选择所属应用"
              disabled
            />
            <TextField
              control={form.control}
              name="menuName"
              label="菜单名称"
              required
              placeholder="请输入菜单名称"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="menuCode"
              label="菜单编码"
              placeholder="请输入菜单编码"
              disabled={loading}
            />
            <SelectClearField
              control={form.control}
              name="parentId"
              label="上级菜单"
              options={parentOptions}
              placeholder="请选择上级菜单"
              disabled={loading || isTreeLoading}
            />
            <DictClearField
              control={form.control}
              name="menuType"
              label="菜单类型"
              dictCode={DICT.MENU_TYPE}
              required
              placeholder="请选择菜单类型"
              disabled={loading}
              valueType="number"
            />
            <TextField
              control={form.control}
              name="path"
              label="路由路径"
              placeholder="请输入路由路径"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="component"
              label="组件路径"
              placeholder="请输入组件路径"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="redirect"
              label="重定向路径"
              placeholder="请输入重定向路径"
              disabled={loading}
            />
            <IconField
              control={form.control}
              name="icon"
              label="图标"
              required
              placeholder="请选择图标"
              disabled={loading}
            />
            <DictClearField
              control={form.control}
              name="isHidden"
              label="是否隐藏"
              dictCode="YES_NO"
              placeholder="请选择是否隐藏"
              disabled={loading}
              valueType="number"
            />
            <DictClearField
              control={form.control}
              name="isCache"
              label="是否缓存"
              dictCode="YES_NO"
              placeholder="请选择是否缓存"
              disabled={loading}
              valueType="number"
            />
            <TextField
              control={form.control}
              name="permissionCode"
              label="权限标识"
              placeholder="请输入权限标识"
              disabled={loading}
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
