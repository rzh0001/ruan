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
import type { SysDict, DictCreateDto, DictUpdateDto } from './dict.types'

// 表单验证Schema
const dictSchema = z.object({
  dictName: z.string().max(100, '字典名称长度不能超过100个字符').min(1, '字典名称不能为空'),
  dictType: z.string().max(100, '字典类型标识长度不能超过100个字符').min(1, '字典类型标识不能为空'),
  description: z.string().max(500, '字典描述长度不能超过500个字符').optional(),
  status: z.number().min(1, '状态不能为空'),
})

type DictFormData = z.infer<typeof dictSchema>

interface DictFormProps {
  initialData?: SysDict
  onSubmit: (data: DictCreateDto | DictUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function DictForm({ 
  initialData, 
  onSubmit, 
  onCancel, 
  loading = false 
}: DictFormProps) {
  const form = useForm<DictFormData>({
    resolver: zodResolver(dictSchema),
    defaultValues: {
      dictName: initialData?.dictName || '',
      dictType: initialData?.dictType || '',
      description: initialData?.description || '',
      status: initialData?.status || 0,
    },
  })

  const handleSubmit = (data: DictFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as DictUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as DictCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <FormField
          control={form.control}
          name="dictName"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                字典名称                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典名称"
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
          name="dictType"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                字典类型标识                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择字典类型标识" />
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
          name="description"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-start gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium pt-2">
                字典描述
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Textarea 
                    placeholder="请输入字典描述"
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
          name="status"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                状态                <span className="text-red-500 text-xs">●</span>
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