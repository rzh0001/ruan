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
  dictType: z.string().max(100, '字典类型标识长度不能超过100个字符').min(1, '字典类型标识不能为空'),
  dictLabel: z.string().max(100, '字典标签（显示值）长度不能超过100个字符').min(1, '字典标签（显示值）不能为空'),
  dictValue: z.string().max(100, '字典键值（实际值）长度不能超过100个字符').min(1, '字典键值（实际值）不能为空'),
  parentId: z.number().optional(),
  levelPath: z.string().max(500, '层级路径长度不能超过500个字符').optional(),
  sortOrder: z.number().min(1, '显示顺序不能为空'),
  cssClass: z.string().max(100, 'CSS类名长度不能超过100个字符').optional(),
  listClass: z.string().max(100, '列表样式类名长度不能超过100个字符').optional(),
  isDefault: z.number().min(1, '是否默认不能为空'),
  status: z.number().min(1, '状态不能为空'),
  remark: z.string().max(500, '备注长度不能超过500个字符').optional(),
})

type DictDataFormData = z.infer<typeof dictDataSchema>

interface DictDataFormProps {
  initialData?: SysDictData
  defaultParentId?: number
  defaultDictType?: string | null // 添加默认字典类型参数
  onSubmit: (data: DictDataCreateDto | DictDataUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function DictDataForm({ 
  initialData, 
  defaultParentId,
  defaultDictType, // 接收默认字典类型参数
  onSubmit, 
  onCancel, 
  loading = false 
}: DictDataFormProps) {
  const form = useForm<DictDataFormData>({
    resolver: zodResolver(dictDataSchema),
    defaultValues: {
      dictType: initialData?.dictType || defaultDictType || '',
      dictLabel: initialData?.dictLabel || '',
      dictValue: initialData?.dictValue || '',
      parentId: initialData?.parentId || defaultParentId || 0,
      levelPath: initialData?.levelPath || '',
      sortOrder: initialData?.sortOrder || 1,
      cssClass: initialData?.cssClass || '',
      listClass: initialData?.listClass || '',
      isDefault: initialData?.isDefault || 0,
      status: initialData?.status || 1,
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
          name="dictType"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                字典类型标识                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典类型标识"
                    {...field}
                    disabled={loading || !!defaultDictType} // 如果有默认字典类型，则禁用编辑
                  />
                </FormControl>
                <FormMessage />
                {defaultDictType && (
                  <p className="text-xs text-gray-500 mt-1">
                    当前管理的字典类型：{defaultDictType}
                  </p>
                )}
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
                字典标签（显示值）                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典标签（显示值）"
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
                字典键值（实际值）                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入字典键值（实际值）"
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
          name="levelPath"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                层级路径
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入层级路径"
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
          name="cssClass"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                CSS类名
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入CSS类名"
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
          name="listClass"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                列表样式类名
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Input 
                    placeholder="请输入列表样式类名"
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
          name="isDefault"
          render={({ field }) => (
            <FormItem className="grid grid-cols-4 items-center gap-4">
              <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                是否默认                <span className="text-red-500 text-xs">●</span>
              </FormLabel>
              <div className="col-span-3">
                <FormControl>
                  <Select onValueChange={(value) => field.onChange(Number(value))} value={String(field.value || 0)}>
                    <SelectTrigger>
                      <SelectValue placeholder="请选择是否默认" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="0">否</SelectItem>
                      <SelectItem value="1">是</SelectItem>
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