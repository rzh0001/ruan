'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, TextareaField, DictSelectField } from '@/modules/commons/components/FormField'
import { COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
import type { SysRole, RoleCreateDto, RoleUpdateDto } from './role.types'

// 表单验证Schema
const roleSchema = z.object({
  roleName: z.string().max(50, '角色名称长度不能超过50个字符').min(1, '角色名称不能为空'),
  roleCode: z.string().max(50, '角色编码长度不能超过50个字符').optional(),
  description: z.string().max(200, '角色描述长度不能超过200个字符').optional(),
  dataScope: z.number().optional(),
  status: z.number().optional(),
  sortOrder: z.number().optional(),
})

type RoleFormData = z.infer<typeof roleSchema>

interface RoleFormProps {
  initialData?: SysRole
  defaultParentId?: number
  onSubmit: (data: RoleCreateDto | RoleUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function RoleForm({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false 
}: RoleFormProps) {
  const form = useForm<RoleFormData>({
    resolver: zodResolver(roleSchema),
    defaultValues: {
      roleName: initialData?.roleName || '',
      roleCode: initialData?.roleCode || '',
      description: initialData?.description || '',
      dataScope: initialData?.dataScope || 0,
      status: initialData?.status || 0,
      sortOrder: initialData?.sortOrder || 0,
    },
  })

  const handleSubmit = (data: RoleFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as RoleUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as RoleCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <TextField
          control={form.control}
          name="roleName"
          label="角色名称"
          required
          placeholder="请输入角色名称"
          disabled={loading}
        />
        
        <TextField
          control={form.control}
          name="roleCode"
          label="角色编码"
          placeholder="请输入角色编码"
          disabled={loading}
        />
        
        <TextareaField
          control={form.control}
          name="description"
          label="角色描述"
          placeholder="请输入角色描述"
          rows={3}
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="dataScope"
          label="数据权限范围"
          placeholder="请输入数据权限范围"
          disabled={loading}
        />
        
        <DictSelectField
          control={form.control}
          name="status"
          label="状态"
          dictCode={COMMON_DICT_CODES.ENABLE_DISABLE}
          valueType="number"
          placeholder="请选择状态"
          disabled={loading}
        />
        
        <NumberField
          control={form.control}
          name="sortOrder"
          label="显示顺序"
          placeholder="请输入显示顺序"
          disabled={loading}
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