'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, TextareaField, DictSelectField } from '@/modules/commons/components/FormField'
import { COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
import type { DevGlobalConfig, GlobalConfigCreateDto, GlobalConfigUpdateDto } from './globalConfig.types'

// 表单验证Schema
const globalConfigSchema = z.object({
  defaultAuthor: z.string().max(50, '默认作者长度不能超过50个字符').min(1, '默认作者不能为空'),
  defaultVersion: z.string().max(20, '默认版本长度不能超过20个字符').min(1, '默认版本不能为空'),
  backendBasePackage: z.string().max(200, '后端基础包名长度不能超过200个字符').min(1, '后端基础包名不能为空'),
  backendBaseEntity: z.string().max(200, '后端基础实体类长度不能超过200个字符').optional(),
  backendBaseController: z.string().max(200, '后端基础控制器类长度不能超过200个字符').optional(),
  backendBaseService: z.string().max(200, '后端基础服务类长度不能超过200个字符').optional(),
  backendEnable: z.number().min(1, '启用后端代码生成不能为空'),
  backendUseLombok: z.number().min(1, '后端使用Lombok不能为空'),
  backendUseSwagger: z.number().min(1, '后端使用Swagger注解不能为空'),
  backendUseValidation: z.number().min(1, '后端使用验证注解不能为空'),
  backendUseRecordDto: z.number().min(1, '后端使用Record作为DTO（而非传统Class）不能为空'),
  backendModulesPath: z.string().max(500, '后端模块输出路径长度不能超过500个字符').optional(),
  frontendEnable: z.number().min(1, '启用前端代码生成不能为空'),
  frontendModulesPath: z.string().max(500, '前端模块输出路径长度不能超过500个字符').optional(),
  frontendExcludeColumns: z.string().max(500, '前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）长度不能超过500个字符').optional(),
})

type GlobalConfigFormData = z.infer<typeof globalConfigSchema>

interface GlobalConfigFormProps {
  initialData?: DevGlobalConfig
  defaultParentId?: number
  onSubmit: (data: GlobalConfigCreateDto | GlobalConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function GlobalConfigForm({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false 
}: GlobalConfigFormProps) {
  const form = useForm<GlobalConfigFormData>({
    resolver: zodResolver(globalConfigSchema),
    defaultValues: {
      defaultAuthor: initialData?.defaultAuthor || '',
      defaultVersion: initialData?.defaultVersion || '',
      backendBasePackage: initialData?.backendBasePackage || '',
      backendBaseEntity: initialData?.backendBaseEntity || '',
      backendBaseController: initialData?.backendBaseController || '',
      backendBaseService: initialData?.backendBaseService || '',
      backendEnable: initialData?.backendEnable || 0,
      backendUseLombok: initialData?.backendUseLombok || 0,
      backendUseSwagger: initialData?.backendUseSwagger || 0,
      backendUseValidation: initialData?.backendUseValidation || 0,
      backendUseRecordDto: initialData?.backendUseRecordDto || 0,
      backendModulesPath: initialData?.backendModulesPath || '',
      frontendEnable: initialData?.frontendEnable || 0,
      frontendModulesPath: initialData?.frontendModulesPath || '',
      frontendExcludeColumns: initialData?.frontendExcludeColumns || '',
    },
  })

  const handleSubmit = (data: GlobalConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as GlobalConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as GlobalConfigCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <TextField
          control={form.control}
          name="defaultAuthor"
          label="默认作者"
          required
          placeholder="请输入默认作者"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="defaultVersion"
          label="默认版本"
          required
          placeholder="请输入默认版本"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="backendBasePackage"
          label="后端基础包名"
          required
          placeholder="请输入后端基础包名"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="backendBaseEntity"
          label="后端基础实体类"
          placeholder="请输入后端基础实体类"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="backendBaseController"
          label="后端基础控制器类"
          placeholder="请输入后端基础控制器类"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="backendBaseService"
          label="后端基础服务类"
          placeholder="请输入后端基础服务类"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="backendEnable"
          label="启用后端代码生成"
          required
          placeholder="请输入启用后端代码生成"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="backendUseLombok"
          label="后端使用Lombok"
          required
          placeholder="请输入后端使用Lombok"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="backendUseSwagger"
          label="后端使用Swagger注解"
          required
          placeholder="请输入后端使用Swagger注解"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="backendUseValidation"
          label="后端使用验证注解"
          required
          placeholder="请输入后端使用验证注解"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="backendUseRecordDto"
          label="后端使用Record作为DTO（而非传统Class）"
          required
          placeholder="请输入后端使用Record作为DTO（而非传统Class）"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="backendModulesPath"
          label="后端模块输出路径"
          placeholder="请输入后端模块输出路径"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="frontendEnable"
          label="启用前端代码生成"
          required
          placeholder="请输入启用前端代码生成"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="frontendModulesPath"
          label="前端模块输出路径"
          placeholder="请输入前端模块输出路径"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="frontendExcludeColumns"
          label="前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）"
          placeholder="请输入前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）"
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