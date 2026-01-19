'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { TextField, NumberField, SelectField, type SelectOption } from '@/components/form/fields'
import { IconField } from '@/components/form/widgets'
import type { SysMenu, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'

// 表单验证模式
const sysMenuSchema = z.object({
  menuName: z.string().min(1, '菜单名称不能为空').max(50, '菜单名称长度不能超过50个字符'),
  menuCode: z.string().optional(),
  parentId: z.number().optional(),
  menuType: z.number().optional(),
  path: z.string().optional(),
  component: z.string().optional(),
  redirect: z.string().optional(),
  icon: z.string().optional(),
  title: z.string().optional(),
  isHidden: z.number().optional(),
  isCache: z.number().optional(),
  isAffix: z.number().optional(),
  permissionCode: z.string().optional(),
  sortOrder: z.number().optional(),
  status: z.number().optional(),
})

type SysMenuFormData = z.infer<typeof sysMenuSchema>

interface SysMenuFormProps {
  initialData?: SysMenu
  parentId?: number
  onSubmit: (data: SysMenuCreateDto | SysMenuUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysMenuForm({ initialData, parentId, onSubmit, onCancel, loading }: SysMenuFormProps) {
  const form = useForm<SysMenuFormData>({
    resolver: zodResolver(sysMenuSchema),
    defaultValues: {
      menuName: initialData?.menuName || '',
      menuCode: initialData?.menuCode || '',
      parentId: initialData?.parentId || parentId || 0,
      menuType: initialData?.menuType || 2,
      path: initialData?.path || '',
      component: initialData?.component || '',
      redirect: initialData?.redirect || '',
      icon: initialData?.icon || '',
      title: initialData?.title || '',
      isHidden: initialData?.isHidden || 0,
      isCache: initialData?.isCache || 0,
      isAffix: initialData?.isAffix || 0,
      permissionCode: initialData?.permissionCode || '',
      sortOrder: initialData?.sortOrder || 0,
      status: initialData?.status || 1,
    },
  })

  // 菜单类型选项
  const menuTypeOptions: SelectOption[] = [
    { label: '目录', value: 1 },
    { label: '菜单', value: 2 },
    { label: '按钮', value: 3 },
  ]

  // 状态选项
  const statusOptions: SelectOption[] = [
    { label: '正常', value: 1 },
    { label: '停用', value: 0 },
  ]

  // 是否隐藏选项
  const hiddenOptions: SelectOption[] = [
    { label: '显示', value: 0 },
    { label: '隐藏', value: 1 },
  ]

  const handleSubmit = (data: SysMenuFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysMenuUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysMenuCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
        <div className="grid grid-cols-2 gap-4">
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

          <NumberField
            control={form.control}
            name="parentId"
            label="上级菜单"
            placeholder="请输入上级菜单ID"
            disabled={loading}
          />

          <SelectField
            control={form.control}
            name="menuType"
            label="菜单类型"
            options={menuTypeOptions}
            placeholder="请选择菜单类型"
            disabled={loading}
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

          <IconField
            control={form.control}
            name="icon"
            label="图标"
            placeholder="请选择图标"
            disabled={loading}
          />

          <TextField
            control={form.control}
            name="title"
            label="菜单标题"
            placeholder="请输入菜单标题"
            disabled={loading}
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

          <SelectField
            control={form.control}
            name="status"
            label="状态"
            options={statusOptions}
            placeholder="请选择状态"
            disabled={loading}
          />

          <SelectField
            control={form.control}
            name="isHidden"
            label="是否隐藏"
            options={hiddenOptions}
            placeholder="请选择是否隐藏"
            disabled={loading}
          />
        </div>

        <div className="flex justify-end space-x-2 pt-4">
          {onCancel && (
            <Button type="button" variant="outline" onClick={onCancel} disabled={loading}>
              取消
            </Button>
          )}
          <Button type="submit" disabled={loading}>
            {loading ? '保存中...' : '保存'}
          </Button>
        </div>
      </form>
    </Form>
  )
}