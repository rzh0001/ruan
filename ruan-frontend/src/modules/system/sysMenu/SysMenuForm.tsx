'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, DictClearField, IconField } from '@/components/form'
import { useSysMenuTree } from './sysMenu.hooks'
import type { SysMenuTreeVO } from './sysMenu.types'
import type { SysMenu, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'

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