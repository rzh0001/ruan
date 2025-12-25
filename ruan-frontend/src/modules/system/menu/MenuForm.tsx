'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useState, useEffect } from 'react'
import { useMenuDetail } from './menu.hooks'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Switch } from '@/components/ui/switch'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { SysMenu, MenuCreateDto, MenuUpdateDto } from './menu.types'

// 菜单类型常量
const MENU_TYPES = {
  DIRECTORY: 1, // 目录
  MENU: 2,      // 菜单
  BUTTON: 3     // 按钮
} as const

// 表单验证Schema - 根据菜单类型动态验证
const createMenuSchema = (menuType: number) => {
  const baseSchema = {
    menuName: z.string().max(50, '菜单名称长度不能超过50个字符').min(1, '菜单名称不能为空'),
    menuCode: z.string().max(100, '菜单编码长度不能超过100个字符').min(1, '菜单编码不能为空'),
    parentId: z.number().optional(),
    menuType: z.number().min(1, '请选择菜单类型').max(3, '菜单类型无效'),
    sortOrder: z.number().optional(),
    status: z.number().optional(),
  }

  // 根据菜单类型添加特定字段验证
  if (menuType === MENU_TYPES.DIRECTORY) {
    // 目录类型：需要路由路径，可选重定向
    return z.object({
      ...baseSchema,
      path: z.string().min(1, '目录路由路径不能为空').max(200, '路由路径长度不能超过200个字符'),
      redirect: z.string().max(200, '重定向路径长度不能超过200个字符').optional(),
      icon: z.string().max(50, '图标长度不能超过50个字符').optional(),
      title: z.string().max(50, '菜单标题长度不能超过50个字符').optional(),
      isHidden: z.number().optional(),
    })
  } else if (menuType === MENU_TYPES.MENU) {
    // 菜单类型：需要路由路径、组件路径
    return z.object({
      ...baseSchema,
      path: z.string().min(1, '菜单路由路径不能为空').max(200, '路由路径长度不能超过200个字符'),
      component: z.string().min(1, '组件路径不能为空').max(200, '组件路径长度不能超过200个字符'),
      icon: z.string().max(50, '图标长度不能超过50个字符').optional(),
      title: z.string().max(50, '菜单标题长度不能超过50个字符').optional(),
      isHidden: z.number().optional(),
      isCache: z.number().optional(),
      isAffix: z.number().optional(),
      permissionCode: z.string().max(100, '权限标识长度不能超过100个字符').optional(),
    })
  } else if (menuType === MENU_TYPES.BUTTON) {
    // 按钮类型：需要权限标识
    return z.object({
      ...baseSchema,
      permissionCode: z.string().min(1, '按钮权限标识不能为空').max(100, '权限标识长度不能超过100个字符'),
    })
  }

  // 默认基础验证
  return z.object(baseSchema)
}

type MenuFormData = {
  menuName: string
  menuCode?: string
  parentId?: number
  menuType: number
  path?: string
  component?: string
  redirect?: string
  icon?: string
  title?: string
  isHidden?: number
  isCache?: number
  isAffix?: number
  permissionCode?: string
  sortOrder?: number
  status?: number
}

interface MenuFormProps {
  initialData?: SysMenu
  defaultParentId?: number
  onSubmit: (data: MenuCreateDto | MenuUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function MenuForm({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false 
}: MenuFormProps) {
  const [currentMenuType, setCurrentMenuType] = useState<number>(initialData?.menuType || MENU_TYPES.DIRECTORY)
  
  // 获取父菜单信息用于生成默认编码
  const { data: parentMenuResponse } = useMenuDetail(defaultParentId)
  const parentMenu = parentMenuResponse?.data
  
  const form = useForm<MenuFormData>({
    resolver: zodResolver(createMenuSchema(currentMenuType)),
    defaultValues: {
      menuName: initialData?.menuName || '',
      menuCode: initialData?.menuCode || '',
      parentId: initialData?.parentId || defaultParentId || 0,
      menuType: initialData?.menuType || MENU_TYPES.DIRECTORY,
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

  // 生成默认菜单编码
  const generateDefaultMenuCode = (parentMenuCode?: string, menuType?: number) => {
    if (!parentMenuCode) return ''
    
    // 根据菜单类型生成后缀
    const suffix = menuType === MENU_TYPES.BUTTON ? 'btn' : 'menu'
    return `${parentMenuCode}:${suffix}`
  }

  // 监听父菜单变化，自动生成默认编码
  useEffect(() => {
    if (!initialData && parentMenu?.menuCode && !form.getValues('menuCode')) {
      const defaultCode = generateDefaultMenuCode(parentMenu.menuCode, currentMenuType)
      form.setValue('menuCode', defaultCode)
    }
  }, [parentMenu, currentMenuType, form, initialData])

  // 监听菜单类型变化，重新设置验证规则和默认编码
  useEffect(() => {
    const subscription = form.watch((value, { name }) => {
      if (name === 'menuType' && value.menuType !== currentMenuType) {
        setCurrentMenuType(value.menuType || MENU_TYPES.DIRECTORY)
        
        // 如果是新建模式且有父菜单，重新生成默认编码
        if (!initialData && parentMenu?.menuCode) {
          const defaultCode = generateDefaultMenuCode(parentMenu.menuCode, value.menuType)
          form.setValue('menuCode', defaultCode)
        }
        
        // 清除不相关字段的值
        if (value.menuType === MENU_TYPES.BUTTON) {
          form.setValue('path', '')
          form.setValue('component', '')
          form.setValue('redirect', '')
          form.setValue('icon', '')
          form.setValue('title', '')
          form.setValue('isHidden', 0)
          form.setValue('isCache', 0)
          form.setValue('isAffix', 0)
        } else if (value.menuType === MENU_TYPES.DIRECTORY) {
          form.setValue('component', '')
          form.setValue('isCache', 0)
          form.setValue('isAffix', 0)
          form.setValue('permissionCode', '')
        } else if (value.menuType === MENU_TYPES.MENU) {
          form.setValue('redirect', '')
        }
      }
    })
    return () => subscription.unsubscribe()
  }, [form, currentMenuType, parentMenu, initialData, generateDefaultMenuCode])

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

  // 根据菜单类型判断字段是否显示
  const shouldShowField = (fieldName: string): boolean => {
    switch (fieldName) {
      case 'path':
        return currentMenuType === MENU_TYPES.DIRECTORY || currentMenuType === MENU_TYPES.MENU
      case 'component':
        return currentMenuType === MENU_TYPES.MENU
      case 'redirect':
        return currentMenuType === MENU_TYPES.DIRECTORY
      case 'icon':
      case 'title':
        return currentMenuType === MENU_TYPES.DIRECTORY || currentMenuType === MENU_TYPES.MENU
      case 'isHidden':
        return currentMenuType === MENU_TYPES.DIRECTORY || currentMenuType === MENU_TYPES.MENU
      case 'isCache':
      case 'isAffix':
        return currentMenuType === MENU_TYPES.MENU
      case 'permissionCode':
        return currentMenuType === MENU_TYPES.MENU || currentMenuType === MENU_TYPES.BUTTON
      default:
        return true
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        {/* 菜单名称 - 必填 */}
        <FormField
          control={form.control}
          name="menuName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单名称
                <span className="text-red-500 text-xs">●</span>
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

        {/* 菜单类型 - 必填 */}
        <FormField
          control={form.control}
          name="menuType"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单类型
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Select 
                    onValueChange={(value) => field.onChange(Number(value))} 
                    value={String(field.value || MENU_TYPES.DIRECTORY)}
                    disabled={loading}
                  >
                    <SelectTrigger>
                      <SelectValue placeholder="请选择菜单类型" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value={String(MENU_TYPES.DIRECTORY)}>目录</SelectItem>
                      <SelectItem value={String(MENU_TYPES.MENU)}>菜单</SelectItem>
                      <SelectItem value={String(MENU_TYPES.BUTTON)}>按钮</SelectItem>
                    </SelectContent>
                  </Select>
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        {/* 菜单编码 - 必填 */}
        <FormField
          control={form.control}
          name="menuCode"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                菜单编码
                <span className="text-red-500 text-xs">●</span>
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

        {/* 父菜单ID */}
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
                    placeholder="请输入父菜单ID，0表示顶级菜单"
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

        {/* 路由路径 - 目录和菜单需要 */}
        {shouldShowField('path') && (
          <FormField
            control={form.control}
            name="path"
            render={({ field }) => (
              <FormItem className="grid grid-cols-4 items-center gap-4">
                <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                  路由路径
                  {currentMenuType !== MENU_TYPES.BUTTON && <span className="text-red-500 text-xs">●</span>}
                </FormLabel>
                <div className="col-span-3">
                  <FormControl>
                    <Input 
                      placeholder={currentMenuType === MENU_TYPES.DIRECTORY ? "请输入目录路由路径" : "请输入菜单路由路径"}
                      {...field}
                      disabled={loading}
                    />
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 组件路径 - 仅菜单需要 */}
        {shouldShowField('component') && (
          <FormField
            control={form.control}
            name="component"
            render={({ field }) => (
              <FormItem className="grid grid-cols-4 items-center gap-4">
                <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                  组件路径
                  <span className="text-red-500 text-xs">●</span>
                </FormLabel>
                <div className="col-span-3">
                  <FormControl>
                    <Input 
                      placeholder="请输入组件路径，如：/modules/system/account/AccountListPage"
                      {...field}
                      disabled={loading}
                    />
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 重定向路径 - 仅目录需要 */}
        {shouldShowField('redirect') && (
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
        )}

        {/* 图标 - 目录和菜单需要 */}
        {shouldShowField('icon') && (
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
                      placeholder="请输入图标名称，如：Users、Settings"
                      {...field}
                      disabled={loading}
                    />
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 菜单标题 - 目录和菜单需要 */}
        {shouldShowField('title') && (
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
        )}

        {/* 权限标识 - 菜单和按钮需要 */}
        {shouldShowField('permissionCode') && (
          <FormField
            control={form.control}
            name="permissionCode"
            render={({ field }) => (
              <FormItem className="grid grid-cols-4 items-center gap-4">
                <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                  权限标识
                  {currentMenuType === MENU_TYPES.BUTTON && <span className="text-red-500 text-xs">●</span>}
                </FormLabel>
                <div className="col-span-3">
                  <FormControl>
                    <Input 
                      placeholder={currentMenuType === MENU_TYPES.BUTTON ? "请输入按钮权限标识，如：sys:account:add" : "请输入权限标识"}
                      {...field}
                      disabled={loading}
                    />
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 显示顺序 */}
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
                    placeholder="请输入显示顺序，数字越小越靠前"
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

        {/* 是否隐藏 - 目录和菜单需要 */}
        {shouldShowField('isHidden') && (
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
                    <div className="flex items-center space-x-2">
                      <Switch
                        checked={field.value === 1}
                        onCheckedChange={(checked: boolean) => field.onChange(checked ? 1 : 0)}
                        disabled={loading}
                      />
                      <span className="text-sm text-gray-600">
                        {field.value === 1 ? '隐藏' : '显示'}
                      </span>
                    </div>
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 是否缓存 - 仅菜单需要 */}
        {shouldShowField('isCache') && (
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
                    <div className="flex items-center space-x-2">
                      <Switch
                        checked={field.value === 1}
                        onCheckedChange={(checked: boolean) => field.onChange(checked ? 1 : 0)}
                        disabled={loading}
                      />
                      <span className="text-sm text-gray-600">
                        {field.value === 1 ? '缓存' : '不缓存'}
                      </span>
                    </div>
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 是否固定 - 仅菜单需要 */}
        {shouldShowField('isAffix') && (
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
                    <div className="flex items-center space-x-2">
                      <Switch
                        checked={field.value === 1}
                        onCheckedChange={(checked: boolean) => field.onChange(checked ? 1 : 0)}
                        disabled={loading}
                      />
                      <span className="text-sm text-gray-600">
                        {field.value === 1 ? '固定' : '不固定'}
                      </span>
                    </div>
                  </FormControl>
                  <FormMessage />
                </div>
              </FormItem>
            )}
          />
        )}

        {/* 状态 */}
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
                  <Select 
                    onValueChange={(value) => field.onChange(Number(value))} 
                    value={String(field.value || 1)}
                    disabled={loading}
                  >
                    <SelectTrigger>
                      <SelectValue placeholder="请选择状态" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="1">正常</SelectItem>
                      <SelectItem value="0">停用</SelectItem>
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