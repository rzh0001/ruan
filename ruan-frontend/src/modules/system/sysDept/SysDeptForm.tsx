'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useMemo } from 'react'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, PhoneField, DictClearField } from '@/components/form'
import { useSysDeptTree } from './sysDept.hooks'
import type { SysDeptTreeVO } from './sysDept.types'
import type { SysDept, SysDeptCreateDto, SysDeptUpdateDto } from './sysDept.types'

// 表单验证模式
const sysDeptSchema = z.object({
  deptName: z.string().max(50, '长度不能超过50个字符').min(1, '部门名称不能为空'),
  parentId: z.string().nullable().optional(),
  deptCode: z.string().optional(), // 添加deptCode字段
  deptLevel: z.number().optional(), // 添加deptLevel字段
  deptPath: z.string().optional(), // 添加deptPath字段
  leaderAccountId: z.string().nullable().optional(),
  phone: z.string().max(20, '长度不能超过20个字符').optional(),
  email: z.union([z.string().email('请输入有效的邮箱地址').max(50, '长度不能超过50个字符'), z.literal('')]).optional(),
  status: z.number().int('请输入整数').optional(),
  sortOrder: z.number().int('请输入整数').optional(),
})

type SysDeptFormData = z.infer<typeof sysDeptSchema>

interface SysDeptFormProps {
  initialData?: SysDept
  parentId?: string // 预设的父节点ID，用于添加子项时自动带入上级节点
  onSubmit: (data: SysDeptCreateDto | SysDeptUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysDeptForm({ initialData, parentId, onSubmit, onCancel, loading }: SysDeptFormProps) {
  // 获取树形数据
  const { data: treeData = [], isLoading: treeLoading } = useSysDeptTree()

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: '' }]
    
    const flattenTree = (nodes: SysDeptTreeVO[], level = 0): void => {
      nodes.forEach(node => {
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${node.deptName}`,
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

  const form = useForm<SysDeptFormData>({
    resolver: zodResolver(sysDeptSchema),
    defaultValues: {
      deptName: initialData?.deptName ?? '',
      parentId: initialData?.parentId ?? parentId ?? null,
      deptCode: initialData?.deptCode ?? '',
      deptLevel: initialData?.deptLevel ?? 0,
      deptPath: initialData?.deptPath ?? '',
      leaderAccountId: initialData?.leaderAccountId ?? null,
      phone: initialData?.phone ?? '',
      email: initialData?.email ?? '',
      status: initialData?.status ?? 1,
      sortOrder: initialData?.sortOrder ?? 0,
    },
  })

  const handleSubmit = (data: SysDeptFormData) => {
    const parentId = (data.parentId === '' || data.parentId == null) ? null : data.parentId
    const leaderAccountId = (data.leaderAccountId === '' || data.leaderAccountId == null) ? null : data.leaderAccountId
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        parentId,
        leaderAccountId,
        id: initialData.id,
        version: initialData.version,
      } as SysDeptUpdateDto)
    } else {
      // 创建模式
      onSubmit({ ...data, parentId, leaderAccountId } as SysDeptCreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="deptName"
              label="部门名称"
              required
              placeholder="请输入部门名称"
              disabled={loading}
            />
            <SelectClearField
              control={form.control}
              name="parentId"
              label="上级部门"
              options={parentOptions}
              placeholder="请选择上级部门"
              disabled={loading || treeLoading}
            />
            
            {/* 显示自动生成的字段（只读） */}
            {initialData && (
              <>
                <TextField
                  control={form.control}
                  name="deptCode"
                  label="部门编码"
                  placeholder="系统自动生成"
                  disabled={true}
                />
                <NumberField
                  control={form.control}
                  name="deptLevel"
                  label="部门层级"
                  placeholder="系统自动生成"
                  disabled={true}
                />
                <TextField
                  control={form.control}
                  name="deptPath"
                  label="部门路径"
                  placeholder="系统自动生成"
                  disabled={true}
                />
              </>
            )}
            
            <TextField
              control={form.control}
              name="leaderAccountId"
              label="部门主管"
              placeholder="请输入部门主管账户UUID"
              disabled={loading}
            />
            <PhoneField
              control={form.control}
              name="phone"
              label="联系电话"
              placeholder="请输入联系电话"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="email"
              label="邮箱"
              type="text"
              placeholder="请输入邮箱"
              disabled={loading}
            />
            <DictClearField
              control={form.control}
              name="status"
              label="状态"
              dictCode="YES_NO"
              placeholder="请选择状态"
              disabled={loading}
              valueType="number"
            />
            <NumberField
              control={form.control}
              name="sortOrder"
              label="显示顺序"
              placeholder="请输入显示顺序"
              disabled={loading}
            />
          </div>

          <div className="flex justify-end space-x-3 pt-6 border-t border-border">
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