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
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <FormField
          control={form.control}
          name="deptName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                部门名称
                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入部门名称"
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
          name="deptCode"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                部门编码
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入部门编码"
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
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                上级部门
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <TreeSelect
                    data={treeSelectData}
                    value={field.value ?? undefined} // 确保null转换为undefined
                    onValueChange={(value) => {
                      console.log('🔄 TreeSelect onChange:', value)
                      field.onChange(value)
                    }}
                    placeholder="请选择上级部门"
                    disabled={treeLoading || loading}
                    allowClear={true} // 允许清空选择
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
                <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 1)}>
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
          name="phone"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                联系电话
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入联系电话"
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
          name="email"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                邮箱
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="email"
                    placeholder="请输入邮箱"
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
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                显示顺序
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入显示顺序"
                    {...field}
                    onChange={(e) => field.onChange(Number(e.target.value) || 0)}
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
          name="leaderAccountId"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium">
                部门主管
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入部门主管账户ID"
                    value={field.value || ''}
                    onChange={(e) => field.onChange(Number(e.target.value) || undefined)}
                    onBlur={field.onBlur}
                    name={field.name}
                    ref={field.ref}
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