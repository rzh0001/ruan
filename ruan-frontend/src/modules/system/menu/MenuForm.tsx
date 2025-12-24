'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { SysMenu, MenuCreateDto, MenuUpdateDto } from './menu.types'

// 表单验证Schema
const menuSchema = z.object({
  menuName: z.string().max(50, '菜单名称长度不能超过50个字符').min(1, '菜单名称不能为空'),
  menuCode: z.string().max(100, '菜单编码长度不能超过100个字符').optional(),
  parentId: z.number().optional(),
  menuType: z.number().optional(),
  path: z.string().max(200, '路由路径长度不能超过200个字符').optional(),
  component: z.string().max(200, '组件路径长度不能超过200个字符').optional(),
  redirect: z.string().max(200, '重定向路径长度不能超过200个字符').optional(),
  icon: z.string().max(50, '图标长度不能超过50个字符').optional(),
  title: z.string().max(50, '菜单标题长度不能超过50个字符').optional(),
  isHidden: z.number().optional(),
  isCache: z.number().optional(),
  isAffix: z.number().optional(),
  permissionCode: z.string().max(100, '权限标识长度不能超过100个字符').optional(),
  sortOrder: z.number().optional(),
  status: z.number().optional(),
})

type MenuFormData = z.infer<typeof menuSchema>

interface MenuFormProps {
  initialData?: SysMenu
  onSubmit: (data: MenuCreateDto | MenuUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function MenuForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false 
}: MenuFormProps) {
  const form = useForm<MenuFormData>({
    resolver: zodResolver(menuSchema),
    defaultValues: {
      menuName: initialData?.menuName || '',
      menuCode: initialData?.menuCode || '',
      parentId: initialData?.parentId || 0,
      menuType: initialData?.menuType || 0,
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
      status: initialData?.status || 0,
    },
  })

  const handleSubmit = (data: MenuFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as MenuUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as MenuCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <FormField
          control={form.control}
          name="menuName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单名称                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入菜单名称"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="menuCode"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单编码
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入菜单编码"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="parentId"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                父菜单ID
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入父菜单ID"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value))}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="menuType"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单类型
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择菜单类型" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="0">选项1</SelectItem>
                      <SelectItem value="1">选项2</SelectItem>
                    </SelectContent>
                  </Select>
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="path"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                路由路径
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入路由路径"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="component"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                组件路径
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入组件路径"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="redirect"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                重定向路径
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入重定向路径"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="icon"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                图标
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入图标"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="title"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单标题
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入菜单标题"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="isHidden"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                是否隐藏
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入是否隐藏"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value))}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="isCache"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                是否缓存
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入是否缓存"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value))}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="isAffix"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                是否固定
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入是否固定"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value))}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="permissionCode"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                权限标识
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入权限标识"
                    {...field}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="sortOrder"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                显示顺序
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入显示顺序"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value))}
                    disabled={loading}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="status"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                状态
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择状态" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="1">启用</SelectItem>
                      <SelectItem value="0">禁用</SelectItem>
                    </SelectContent>
                  </Select>
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}