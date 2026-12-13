'use client'

import React, { useEffect, useMemo, useRef, useState } from 'react'
import {ChevronDown, ChevronRight, Plus} from 'lucide-react'
import {Button} from '@/components/ui/button'
import {ActionMenu} from '@/components/ActionMenu'
import {Can} from '@/components/Can'
import {DictLabel} from '@/components/DictLabel'
import {TableDataState} from '@/components/DataState'
import {Icon} from '@/components/ui/Icon'
import {useSysMenuTree} from './sysMenu.data'
import type {SysMenu, SysMenuTreeVO, SysMenuCreateDto, SysMenuUpdateDto} from './sysMenu.data'
import {useForm} from 'react-hook-form'
import {zodResolver} from '@hookform/resolvers/zod'
import {z} from 'zod'
import {Form} from '@/components/ui/form'
import {TextField, NumberField, SelectClearField, DictClearField, IconField} from '@/components/form'
import {Table, TableBody, TableCell, TableHead, TableHeader, TableRow} from '@/components/ui/table'
/**
 * 展开/折叠控制信号（由父组件触发）
 */
export interface ExpandSignal {
  action: 'expand-all' | 'collapse-all'
  seq: number
}

interface SysMenuTreeTableProps {
  /** 搜索关键词（客户端过滤，匹配菜单名称/编码） */
  keyword?: string
  /** 展开/折叠控制信号 */
  expandSignal?: ExpandSignal
  onEdit?: (item: SysMenu) => void
  onDelete?: (item: SysMenu) => void
  onAddChild?: (parent: SysMenu) => void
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

/**
 * 菜单树形表格
 * 以表格形式展示菜单层级结构，支持缩进、展开/折叠、搜索过滤
 */
export function SysMenuTreeTable({
  keyword,
  expandSignal,
  onEdit,
  onDelete,
  onAddChild,
}: SysMenuTreeTableProps) {
  const { data: treeData = [], isLoading } = useSysMenuTree()

  // 展开状态（默认全部展开）
  const [expandedKeys, setExpandedKeys] = useState<Set<string>>(() => new Set())
  const initializedRef = useRef(false)
  // 用 ref 记录已处理的信号单调序号，避免同一信号因树数据变化被重复处理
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
      setExpandedKeys(new Set(allParentIds))
      initializedRef.current = true
    }
  }, [treeData, allParentIds])

  // 监听父组件的展开/折叠信号（仅处理新信号，与上方初始化 effect 同样用 ref 守卫）
  useEffect(() => {
    if (expandSignal && lastExpandSignalSeqRef.current !== expandSignal.seq) {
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
    walk(filteredTree, 0)
    return result
  }, [filteredTree, expandedKeys, searching, searchExpandedIds])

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

  const renderActions = (row: TreeRow) => (
    <div className="flex items-center justify-center gap-1">
      <Can code="system:menu:create">
        {row.item.menuType !== 3 && (
          <Button
            variant="ghost"
            size="sm"
            className="h-7 px-2 text-muted-foreground hover:text-foreground"
            onClick={() => onAddChild?.(row.item)}
          >
            <Plus className="h-3.5 w-3.5 mr-0.5" />
            添加下级
          </Button>
        )}
      </Can>
      <ActionMenu
        record={row.item}
        showView={false}
        onEdit={(item) => onEdit?.(item)}
        onDelete={(item) => onDelete?.(item)}
        editPermission="system:menu:update"
        deletePermission="system:menu:delete"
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
              <TableHead className="py-2 px-3 whitespace-nowrap min-w-[240px]">菜单名称</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">菜单编码</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">菜单类型</TableHead>
              <TableHead className="py-2 px-3 whitespace-nowrap">显示顺序</TableHead>
              <TableHead className="py-2 px-3 text-center whitespace-nowrap w-40">操作</TableHead>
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
                <TableRow key={row.item.id} className="h-9 hover:bg-muted/50">
                  {/* 菜单名称：缩进 + 展开箭头 + 类型图标 */}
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
                      {/* 菜单配置的图标 */}
                      <Icon name={row.item.icon} size={16} className="shrink-0 text-muted-foreground" />
                      <span className="font-medium">{row.item.menuName || '-'}</span>
                    </div>
                  </TableCell>
                  {/* 菜单编码 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap text-muted-foreground">
                    {row.item.menuCode || '-'}
                  </TableCell>
                  {/* 菜单类型 */}
                  <TableCell className="py-1.5 px-3 whitespace-nowrap">
                    <DictLabel
                      dictCode="sys_menu_menu_type"
                      value={row.item.menuType}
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

// 表单验证模式
const sysMenuSchema = z.object({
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
  treeData?: SysMenuTreeVO[] // 新增：从父组件传递树形数据，避免重复请求
  onSubmit: (data: SysMenuCreateDto | SysMenuUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysMenuForm({ initialData, parentId, treeData, onSubmit, onCancel, loading }: SysMenuFormProps) {
  // 如果没有传递 treeData，则从 hook 获取（向后兼容）
  const { data: hookTreeData = [], isLoading: treeLoading } = useSysMenuTree()
  const finalTreeData = treeData || hookTreeData
  const isTreeLoading = treeData ? false : treeLoading

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: '' }]
    
    const flattenTree = (nodes: SysMenuTreeVO[], level = 0): void => {
      nodes.forEach(node => {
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
  }, [finalTreeData])

  const form = useForm<SysMenuFormData>({
    resolver: zodResolver(sysMenuSchema),
    defaultValues: {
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
              dictCode="sys_menu_menu_type"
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
