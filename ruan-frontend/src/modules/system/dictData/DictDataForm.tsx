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
import type { SysDictData, DictDataCreateDto, DictDataUpdateDto } from './dictData.types'

// 表单验证Schema
const dictDataSchema = z.object({
  dictCode: z.string().max(100, '字典标识长度不能超过100个字符').min(1, '字典标识不能为空'),
  dictLabel: z.string().max(100, '字典标签长度不能超过100个字符').min(1, '字典标签不能为空'),
  dictValue: z.string().max(100, '字典键值长度不能超过100个字符').min(1, '字典键值不能为空'),
  parentId: z.number().optional(),
  sortOrder: z.number().min(1, '显示顺序不能为空'),
  tagColor: z.string().max(100, '标签颜色长度不能超过100个字符').optional(),
  remark: z.string().max(500, '备注长度不能超过500个字符').optional(),
})

type DictDataFormData = z.infer<typeof dictDataSchema>

interface DictDataFormProps {
  initialData?: SysDictData
  defaultParentId?: number
  defaultDictCode?: string | null // 添加默认字典标识参数
  onSubmit: (data: DictDataCreateDto | DictDataUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function DictDataForm({ 
  initialData, 
  defaultParentId,
  defaultDictCode, // 接收默认字典标识参数
  onSubmit, 
  onCancel, 
  loading = false 
}: DictDataFormProps) {
  const form = useForm<DictDataFormData>({
    resolver: zodResolver(dictDataSchema),
    defaultValues: {
      dictCode: initialData?.dictCode || defaultDictCode || '',
      dictLabel: initialData?.dictLabel || '',
      dictValue: initialData?.dictValue || '',
      parentId: initialData?.parentId || defaultParentId || 0,
      sortOrder: initialData?.sortOrder || 0,
      tagColor: initialData?.tagColor || '',
      remark: initialData?.remark || '',
    },
  })

  const handleSubmit = (data: DictDataFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as DictDataUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as DictDataCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <FormField
          control={form.control}
          name="dictCode"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                字典标识                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典标识"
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
          name="dictLabel"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                字典标签                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典标签"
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
          name="dictValue"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                字典键值                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典键值"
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
                父级字典ID
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    type="number"
                    placeholder="请输入父级字典ID"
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
          name="sortOrder"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                显示顺序                <span className="text-red-500 text-xs">●</span>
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
          name="tagColor"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                标签颜色
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入标签颜色"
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
          name="remark"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-start gap-4">
              <FormLabel className="flex items-center justify-center text-sm font-medium pt-2">
                备注
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Textarea 
                    placeholder="请输入备注"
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