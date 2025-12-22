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
  roleName: z.string().min(1, '角色名称不能为空').max(50, '角色名称长度不能超过50个字符'),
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
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4">
        <FormField
          control={form.control}
          name="roleName"
          render={({ field }) => (
            <FormItem>
              <FormLabel>角色名称</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入角色名称"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="roleCode"
          render={({ field }) => (
            <FormItem>
              <FormLabel>角色编码</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入角色编码"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="description"
          render={({ field }) => (
            <FormItem>
              <FormLabel>角色描述</FormLabel>
              <FormControl>
                <Textarea 
                  placeholder="请输入角色描述"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="dataScope"
          render={({ field }) => (
            <FormItem>
              <FormLabel>数据权限范围：1全部，2本部门及下级，3本部门，4仅本人</FormLabel>
              <FormControl>
                <Input 
                  type="number"
                  placeholder="请输入数据权限范围：1全部，2本部门及下级，3本部门，4仅本人"
                  {...field}
                  onChange={(e) => field.onChange(Number(e.target.value))}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="status"
          render={({ field }) => (
            <FormItem>
              <FormLabel>状态：1正常，0停用</FormLabel>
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
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="sortOrder"
          render={({ field }) => (
            <FormItem>
              <FormLabel>显示顺序</FormLabel>
              <FormControl>
                <Input 
                  type="number"
                  placeholder="请输入显示顺序"
                  {...field}
                  onChange={(e) => field.onChange(Number(e.target.value))}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />

        <div className="flex justify-end space-x-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {initialData ? '更新' : '创建'}
          </Button>
        </div>
      </form>
    </Form>
  )
}