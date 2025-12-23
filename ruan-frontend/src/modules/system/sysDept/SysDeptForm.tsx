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
import type { SysDept, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'

// 表单验证Schema
const sysDeptSchema = z.object({
  deptName: z.string().max(50, '部门名称长度不能超过50个字符').min(1, '部门名称不能为空'),
  parentId: z.number().optional(),
  deptCode: z.string().max(50, '部门编码长度不能超过50个字符').optional(),
  deptLevel: z.number().optional(),
  deptPath: z.string().max(500, '部门路径长度不能超过500个字符').optional(),
  leaderAccountId: z.number().optional(),
  phone: z.string().max(20, '联系电话长度不能超过20个字符').optional(),
  email: z.string().max(50, '邮箱长度不能超过50个字符').optional(),
  status: z.number().optional(),
  sortOrder: z.number().optional(),
})

type SysDeptFormData = z.infer<typeof sysDeptSchema>

interface SysDeptFormProps {
  initialData?: SysDept
  onSubmit: (data: SysDeptCreateDto | SysDeptUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function SysDeptForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false 
}: SysDeptFormProps) {
  const form = useForm<SysDeptFormData>({
    resolver: zodResolver(sysDeptSchema),
    defaultValues: {
      deptName: initialData?.deptName || '',
      parentId: initialData?.parentId || 0,
      deptCode: initialData?.deptCode || '',
      deptLevel: initialData?.deptLevel || 0,
      deptPath: initialData?.deptPath || '',
      leaderAccountId: initialData?.leaderAccountId || 0,
      phone: initialData?.phone || '',
      email: initialData?.email || '',
      status: initialData?.status || 0,
      sortOrder: initialData?.sortOrder || 0,
    },
  })

  const handleSubmit = (data: SysDeptFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysDeptUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysDeptCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4">
        <FormField
          control={form.control}
          name="deptName"
          render={({ field }) => (
            <FormItem>
              <FormLabel>部门名称</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入部门名称"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="parentId"
          render={({ field }) => (
            <FormItem>
              <FormLabel>父部门ID</FormLabel>
              <FormControl>
                <Input 
                  type="number"
                  placeholder="请输入父部门ID"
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
          name="deptCode"
          render={({ field }) => (
            <FormItem>
              <FormLabel>部门编码</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入部门编码"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="deptLevel"
          render={({ field }) => (
            <FormItem>
              <FormLabel>部门层级</FormLabel>
              <FormControl>
                <Input 
                  type="number"
                  placeholder="请输入部门层级"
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
          name="deptPath"
          render={({ field }) => (
            <FormItem>
              <FormLabel>部门路径</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入部门路径"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="leaderAccountId"
          render={({ field }) => (
            <FormItem>
              <FormLabel>部门主管账户ID</FormLabel>
              <FormControl>
                <Input 
                  type="number"
                  placeholder="请输入部门主管账户ID"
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
          name="phone"
          render={({ field }) => (
            <FormItem>
              <FormLabel>联系电话</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入联系电话"
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />
        <FormField
          control={form.control}
          name="email"
          render={({ field }) => (
            <FormItem>
              <FormLabel>邮箱</FormLabel>
              <FormControl>
                <Input 
                  placeholder="请输入邮箱"
                  {...field}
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
              <FormLabel>状态</FormLabel>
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