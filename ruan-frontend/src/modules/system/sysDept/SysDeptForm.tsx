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
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { TreeSelect, type TreeSelectItem } from '@/components/ui/tree-select'
import { useDeptTree } from './sysDept.hooks'
import type { SysDept, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'
import type { SysDeptTreeVO } from './sysDept.api'

// 表单验证Schema
const sysDeptSchema = z.object({
  deptName: z.string().max(50, '部门名称长度不能超过50个字符').min(1, '部门名称不能为空'),
  parentId: z.number().nullable().optional(), // 允许null和undefined
  deptCode: z.string().max(50, '部门编码长度不能超过50个字符').optional(),
  leaderAccountId: z.number().nullable().optional(), // 允许null和undefined
  phone: z.string().max(20, '联系电话长度不能超过20个字符').optional(),
  email: z.string().max(50, '邮箱长度不能超过50个字符').optional(),
  status: z.number().optional(),
  sortOrder: z.number().optional(),
})

type SysDeptFormData = z.infer<typeof sysDeptSchema>

interface SysDeptFormProps {
  initialData?: SysDept
  parentId?: number // 添加预设的父部门ID
  onSubmit: (data: SysDeptCreateDto | SysDeptUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function SysDeptForm({ 
  initialData, 
  parentId, // 接收预设的父部门ID
  onSubmit, 
  onCancel, 
  loading = false 
}: SysDeptFormProps) {
  const { data: deptTree, isLoading: treeLoading } = useDeptTree()

  const form = useForm<SysDeptFormData>({
    resolver: zodResolver(sysDeptSchema),
    defaultValues: {
      deptName: initialData?.deptName || '',
      parentId: (() => {
        // 处理parentId的优先级：initialData > parentId prop > undefined
        if (initialData?.parentId && initialData.parentId !== 0) {
          return initialData.parentId
        }
        if (parentId && parentId !== 0) {
          return parentId
        }
        return undefined // 默认为undefined，表示顶级部门
      })(),
      deptCode: initialData?.deptCode || '',
      leaderAccountId: initialData?.leaderAccountId || undefined,
      phone: initialData?.phone || '',
      email: initialData?.email || '',
      status: initialData?.status ?? 1, // 默认启用
      sortOrder: initialData?.sortOrder || 0,
    },
  })

  const handleSubmit = (data: SysDeptFormData) => {
    console.log('📝 Form submit data:', data)
    
    // 处理parentId：undefined或null转换为0（表示顶级部门）
    const processedData = {
      ...data,
      parentId: data.parentId || 0,
      // 确保空字符串字段转换为undefined
      deptCode: data.deptCode?.trim() || undefined,
      phone: data.phone?.trim() || undefined,
      email: data.email?.trim() || undefined,
    }
    
    if (initialData) {
      // 更新模式
      onSubmit({
        ...processedData,
        id: initialData.id,
        version: initialData.version,
      } as SysDeptUpdateDto)
    } else {
      // 创建模式
      onSubmit(processedData as SysDeptCreateDto)
    }
  }

  // 转换部门树数据为TreeSelect格式
  const convertToTreeSelectData = (depts: SysDeptTreeVO[]): TreeSelectItem[] => {
    return depts.map(dept => ({
      value: dept.id,
      label: dept.deptName,
      children: dept.children && dept.children.length > 0 ? convertToTreeSelectData(dept.children) : undefined,
      disabled: dept.id === initialData?.id, // 禁止选择自己作为父部门
    }))
  }

  // 部门树数据
  const treeSelectData = deptTree ? convertToTreeSelectData(deptTree) : []

  // 调试信息
  console.log('🌳 TreeSelect data:', treeSelectData)
  console.log('📋 Form parentId prop:', parentId)
  console.log('📝 Form current parentId value:', form.watch('parentId'))

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <FormField
            control={form.control}
            name="deptName"
            render={({ field }) => (
              <FormItem>
                <FormLabel>部门名称 <span className="text-red-500">*</span></FormLabel>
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
            name="parentId"
            render={({ field }) => (
              <FormItem>
                <FormLabel>上级部门</FormLabel>
                <FormControl>
                  <TreeSelect
                    data={treeSelectData}
                    value={field.value ?? undefined} // 确保null转换为undefined
                    onValueChange={(value) => {
                      console.log('🔄 TreeSelect onChange:', value)
                      field.onChange(value)
                    }}
                    placeholder=""
                    disabled={treeLoading}
                    allowClear={true} // 允许清空选择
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
                  <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 1)}>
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
                    type="email"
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
            name="sortOrder"
            render={({ field }) => (
              <FormItem>
                <FormLabel>显示顺序</FormLabel>
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入显示顺序"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value) || 0)}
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
                <FormLabel>部门主管</FormLabel>
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入部门主管账户ID"
                    value={field.value || ''}
                    onChange={(e) => field.onChange(Number(e.target.value) || undefined)}
                    onBlur={field.onBlur}
                    name={field.name}
                    ref={field.ref}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        <div className="flex justify-end space-x-2 pt-4">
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