'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useState, useEffect, useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectField, IconField, type SelectOption } from '@/components/form'
import { toast } from 'sonner'
import { sysMenuApi } from '@/modules/system/sysMenu/sysMenu.api'
import type { SysMenuCreateDto, SysMenuTreeVO } from '@/modules/system/sysMenu/sysMenu.types'
import type { DevTableConfig } from './tableConfig.types'

// 菜单类型常量
const MENU_TYPES = {
  DIRECTORY: 1, // 目录
  MENU: 2,      // 菜单
  BUTTON: 3     // 按钮
} as const

// 表单验证Schema
const menuFormSchema = z.object({
  menuName: z.string().min(1, '菜单名称不能为空').max(50, '菜单名称长度不能超过50个字符'),
  menuCode: z.string().min(1, '菜单编码不能为空').max(100, '菜单编码长度不能超过100个字符'),
  parentId: z.number().optional(),
  menuType: z.number().min(1, '请选择菜单类型').max(3, '菜单类型无效'),
  path: z.string().optional(),
  component: z.string().optional(),
  icon: z.string().optional(),
  title: z.string().optional(),
  isHidden: z.number().optional(),
  permissionCode: z.string().optional(),
  sortOrder: z.number().optional(),
  status: z.number().optional(),
})

type MenuFormData = z.infer<typeof menuFormSchema>

interface MenuConfigFormProps {
  tableConfigId: number
  tableName?: string
  tableConfig?: DevTableConfig
  onSuccess?: () => void
  onCancel?: () => void
}

// 辅助函数：将下划线命名转换为驼峰命名
function toCamelCase(str: string): string {
  return str.replace(/_([a-z])/g, (_match, letter) => letter.toUpperCase())
}

export function MenuConfigForm({ 
  tableConfigId, 
  tableName, 
  tableConfig,
  onSuccess, 
  onCancel 
}: MenuConfigFormProps) {
  const [loading, setLoading] = useState(false)
  const [currentMenuType, setCurrentMenuType] = useState<number>(MENU_TYPES.MENU)
  const [menuTree, setMenuTree] = useState<SysMenuTreeVO[]>([])
  
  const form = useForm<MenuFormData>({
    resolver: zodResolver(menuFormSchema),
    defaultValues: {
      menuName: tableConfig?.functionName ? `${tableConfig.functionName}` : (tableName ? `${tableName}管理` : ''),
      menuCode: tableConfig ? `${tableConfig.moduleName.toLowerCase()}:${tableConfig.tableName}` : (tableName ? `system:${tableName}` : ''),
      parentId: tableConfig?.moduleName.toLowerCase() === 'dev' ? 3 : 2,
      menuType: MENU_TYPES.MENU,
      path: tableConfig ? `/${tableConfig.moduleName.toLowerCase()}/${toCamelCase(tableConfig.tableName)}` : (tableName ? `/system/${toCamelCase(tableName)}` : ''),
      component: tableConfig ? `/${tableConfig.moduleName.toLowerCase()}/${toCamelCase(tableConfig.tableName)}/page` : (tableName ? `/system/${toCamelCase(tableName)}/page` : ''),
      icon: 'Table',
      title: tableConfig?.functionName ? `${tableConfig.functionName}` : (tableName ? `${tableName}管理` : ''),
      isHidden: 0,
      permissionCode: tableConfig ? `${tableConfig.moduleName.toLowerCase()}:${tableConfig.tableName}:view` : (tableName ? `system:${tableName}:view` : ''),
      sortOrder: 100,
      status: 1,
    },
  })

  // 获取菜单树数据
  useEffect(() => {
    const fetchMenuTree = async () => {
      try {
        const response = await sysMenuApi.getTree()
        setMenuTree(response.data || [])
      } catch (error) {
        console.error('获取菜单树失败:', error)
      }
    }
    fetchMenuTree()
  }, [])

  // 转换菜单树为选择选项
  const menuOptions: SelectOption[] = useMemo(() => {
    const options: SelectOption[] = [{ label: '顶级菜单', value: 0 }]
    
    const flattenMenuTree = (menus: SysMenuTreeVO[], level = 0): void => {
      menus.forEach(menu => {
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${menu.menuName}`,
          value: menu.id
        })
        
        if (menu.children && menu.children.length > 0) {
          flattenMenuTree(menu.children, level + 1)
        }
      })
    }
    
    flattenMenuTree(menuTree)
    return options
  }, [menuTree])

  // 菜单类型选项
  const menuTypeOptions: SelectOption[] = [
    { label: '目录', value: MENU_TYPES.DIRECTORY },
    { label: '菜单', value: MENU_TYPES.MENU },
    { label: '按钮', value: MENU_TYPES.BUTTON },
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

  const onSubmit = async (data: MenuFormData) => {
    setLoading(true)
    try {
      const menuData: SysMenuCreateDto = {
        ...data,
      }
      
      await sysMenuApi.create(menuData)
      toast.success('菜单创建成功')
      onSuccess?.()
    } catch (error) {
      toast.error('菜单创建失败')
      console.error('创建菜单失败:', error)
    } finally {
      setLoading(false)
    }
  }

  // 监听菜单类型变化
  const menuTypeValue = form.watch('menuType')
  
  useEffect(() => {
    if (menuTypeValue) {
      setCurrentMenuType(Number(menuTypeValue))
    }
  }, [menuTypeValue])

  // 根据菜单类型判断字段是否显示
  const shouldShowField = (fieldName: string): boolean => {
    switch (fieldName) {
      case 'path':
        return currentMenuType === MENU_TYPES.DIRECTORY || currentMenuType === MENU_TYPES.MENU
      case 'component':
        return currentMenuType === MENU_TYPES.MENU
      case 'icon':
      case 'title':
        return currentMenuType === MENU_TYPES.DIRECTORY || currentMenuType === MENU_TYPES.MENU
      case 'permissionCode':
        return currentMenuType === MENU_TYPES.MENU || currentMenuType === MENU_TYPES.BUTTON
      default:
        return true
    }
  }

  return (
    <div className="space-y-6">
      <div className="bg-muted/50 p-4 rounded-lg">
        <h3 className="font-medium text-sm text-muted-foreground">关联表配置</h3>
        {tableConfig ? (
          <div className="space-y-1">
            <p className="text-lg font-medium">{tableConfig.functionName}管理</p>
            <div className="text-sm text-muted-foreground space-y-1">
              <p>表名: {tableConfig.tableName}</p>
              <p>模块: {tableConfig.moduleName}</p>
              <p>配置ID: {tableConfigId}</p>
            </div>
          </div>
        ) : (
          <div>
            <p className="text-lg font-medium">{tableName}</p>
            <p className="text-sm text-muted-foreground">
              配置ID: {tableConfigId}
            </p>
          </div>
        )}
      </div>

      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
          <TextField
            control={form.control}
            name="menuName"
            label="菜单名称"
            required
            placeholder="请输入菜单名称"
            disabled={loading}
          />

          <SelectField
            control={form.control}
            name="menuType"
            label="菜单类型"
            options={menuTypeOptions}
            required
            placeholder="请选择菜单类型"
            disabled={loading}
          />

          <SelectField
            control={form.control}
            name="parentId"
            label="上级菜单"
            options={menuOptions}
            placeholder="请选择上级菜单"
            disabled={loading}
          />

          <TextField
            control={form.control}
            name="menuCode"
            label="菜单编码"
            required
            placeholder="请输入菜单编码"
            disabled={loading}
          />

          {shouldShowField('path') && (
            <TextField
              control={form.control}
              name="path"
              label="路由路径"
              placeholder="请输入路由路径"
              disabled={loading}
            />
          )}

          {shouldShowField('component') && (
            <TextField
              control={form.control}
              name="component"
              label="组件路径"
              placeholder="请输入组件路径"
              disabled={loading}
            />
          )}

          {shouldShowField('icon') && (
            <IconField
              control={form.control}
              name="icon"
              label="图标"
              placeholder="请选择图标"
              disabled={loading}
            />
          )}

          {shouldShowField('title') && (
            <TextField
              control={form.control}
              name="title"
              label="菜单标题"
              placeholder="请输入菜单标题"
              disabled={loading}
            />
          )}

          {shouldShowField('permissionCode') && (
            <TextField
              control={form.control}
              name="permissionCode"
              label="权限标识"
              placeholder="请输入权限标识"
              disabled={loading}
            />
          )}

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

          <div className="flex justify-end gap-3 pt-6">
            <Button type="button" variant="outline" onClick={onCancel} disabled={loading}>
              取消
            </Button>
            <Button type="submit" disabled={loading}>
              {loading ? '创建中...' : '创建菜单'}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}