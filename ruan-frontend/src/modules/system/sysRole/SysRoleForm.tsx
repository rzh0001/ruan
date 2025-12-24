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
import type { SysRole, SysRoleCreateDto, SysRoleUpdateDto } from './sysRole.types'

// 表单验证Schema
const sysRoleSchema = z.object({
  roleName: z.string().max(50, '角色名称长度不能超过50个字符').min(1, '角色名称不能为空'),
  roleCode: z.string().max(50, '角色编码长度不能超过50个字符').optional(),
  description: z.string().max(200, '角色描述长度不能超过200个字符').optional(),
  dataScope: z.number().optional(),
  status: z.number().optional(),
  sortOrder: z.number().optional(),
})

type SysRoleFormData = z.infer<typeof sysRoleSchema>

interface SysRoleFormProps {
  initialData?: SysRole
  onSubmit: (data: SysRoleCreateDto | SysRoleUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function SysRoleForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false 
}: SysRoleFormProps) {
  const form = useForm<SysRoleFormData>({
    resolver: zodResolver(sysRoleSchema),
    defaultValues: {
      roleName: initialData?.roleName || '',
      roleCode: initialData?.roleCode || '',
      description: initialData?.description || '',
      dataScope: initialData?.dataScope || 0,
      status: initialData?.status || 0,
      sortOrder: initialData?.sortOrder || 0,
    },
  })

  const handleSubmit = (data: SysRoleFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysRoleUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysRoleCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <FormField
          control={form.control}
          name="roleName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                角色名称
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入角色名称"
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
          name="roleCode"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                角色编码
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入角色编码"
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
          name="description"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-start gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium pt-2">
                角色描述
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Textarea 
                    placeholder="请输入角色描述"
                    {...field}
                    disabled={loading}
                    rows={3}
                  />
                </FormControl>
                <FormMessage />
              </div>
            </FormItem>
          )}
        />

        <FormField
          control={form.control}
          name="dataScope"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                数据权限范围
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入数据权限范围"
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
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择状态" />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem value="1">启用</SelectItem>
                    <SelectItem value="0">禁用</SelectItem>
                  </SelectContent>
                </Select>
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
              <FormLabel className="flex items-center justify-center text-sm font-medium">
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