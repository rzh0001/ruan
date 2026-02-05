'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, TextareaField, PhoneField, DictClearField, IconField, ImageUploadField, CheckboxField } from '@/components/form'
import { useSysDictDataTree } from './sysDictData.hooks'
import type { SysDictDataTreeVO } from './sysDictData.types'
import type { SysDictData, SysDictDataCreateDto, SysDictDataUpdateDto } from './sysDictData.types'

// 表单验证模式
const sysDictDataSchema = z.object({
  dictCode: z.string().max(100, '长度不能超过100个字符').min(1, '字典标识不能为空'),
  dictLabel: z.string().max(100, '长度不能超过100个字符').min(1, '数据标签不能为空'),
  dictValue: z.string().max(100, '长度不能超过100个字符').min(1, '数据键值不能为空'),
  parentId: z.number().int('请输入整数').optional(),
  sortOrder: z.number().int('请输入整数'),
  tagColor: z.string().max(100, '长度不能超过100个字符').optional(),
  remark: z.string().max(500, '长度不能超过500个字符').optional(),
})

type SysDictDataFormData = z.infer<typeof sysDictDataSchema>

interface SysDictDataFormProps {
  initialData?: SysDictData
  parentId?: number // 预设的父节点ID，用于添加子项时自动带入上级节点
  onSubmit: (data: SysDictDataCreateDto | SysDictDataUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysDictDataForm({ initialData, parentId, onSubmit, onCancel, loading }: SysDictDataFormProps) {
  // 获取树形数据
  const { data: treeData = [], isLoading: treeLoading } = useSysDictDataTree()

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: 0 }]
    
    const flattenTree = (nodes: SysDictDataTreeVO[], level = 0): void => {
      nodes.forEach(node => {
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${node.dictLabel}`,
          value: node.id
        })
        
        if (node.children && node.children.length > 0) {
          flattenTree(node.children, level + 1)
        }
      })
    }
    
    flattenTree(treeData)
    return options
  }, [treeData])

  const form = useForm<SysDictDataFormData>({
    resolver: zodResolver(sysDictDataSchema),
    defaultValues: {
      dictCode: initialData?.dictCode ?? '',
      dictLabel: initialData?.dictLabel ?? '',
      dictValue: initialData?.dictValue ?? '',
      parentId: initialData?.parentId ?? parentId ?? 0,
      sortOrder: initialData?.sortOrder ?? 0,
      tagColor: initialData?.tagColor ?? '',
      remark: initialData?.remark ?? '',
    },
  })

  const handleSubmit = (data: SysDictDataFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysDictDataUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysDictDataCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="dictCode"
              label="字典标识"
              required
              placeholder="请输入字典标识"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictLabel"
              label="数据标签"
              required
              placeholder="请输入数据标签"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictValue"
              label="数据键值"
              required
              placeholder="请输入数据键值"
              disabled={loading}
            />
            <SelectClearField
              control={form.control}
              name="parentId"
              label="上级节点"
              options={parentOptions}
              placeholder="请选择上级节点"
              disabled={loading || treeLoading}
            />
            <NumberField
              control={form.control}
              name="sortOrder"
              label="显示顺序"
              required
              placeholder="请输入显示顺序"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="tagColor"
              label="标签颜色"
              placeholder="请输入标签颜色"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="remark"
              label="备注"
              placeholder="请输入备注"
              disabled={loading}
            />
          </div>

          <div className="flex justify-end space-x-3 pt-6 border-t border-gray-200">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading} size="lg">
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading} size="lg" className="min-w-[100px]">
              {loading ? '保存中...' : (initialData ? '更新' : '创建')}
            </Button>
          </div>
        </form>
      </Form>
    </div>
  )
}