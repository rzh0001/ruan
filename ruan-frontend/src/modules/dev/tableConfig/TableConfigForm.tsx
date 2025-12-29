'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, TextareaField, DictSelectField } from '@/modules/commons/components/FormField'
import { COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
import type { DevTableConfig, TableConfigCreateDto, TableConfigUpdateDto } from './tableConfig.types'

// 表单验证Schema
const tableConfigSchema = z.object({
  tableName: z.string().max(100, '表名长度不能超过100个字符').min(1, '表名不能为空'),
  tableComment: z.string().max(500, '表注释长度不能超过500个字符').optional(),
  moduleName: z.string().max(50, '模块名称长度不能超过50个字符').min(1, '模块名称不能为空'),
  packageName: z.string().max(200, '包名长度不能超过200个字符').min(1, '包名不能为空'),
  className: z.string().max(100, '类名长度不能超过100个字符').min(1, '类名不能为空'),
  functionName: z.string().max(100, '功能名称长度不能超过100个字符').min(1, '功能名称不能为空'),
  author: z.string().max(50, '作者长度不能超过50个字符').optional(),
  genEntity: z.number().optional(),
  genController: z.number().optional(),
  genService: z.number().optional(),
  genMapper: z.number().optional(),
  genDto: z.number().optional(),
  genVo: z.number().optional(),
  genFrontend: z.number().optional(),
  backendPath: z.string().max(500, '后端代码路径长度不能超过500个字符').optional(),
  frontendPath: z.string().max(500, '前端代码路径长度不能超过500个字符').optional(),
  isTreeStructure: z.number().optional(),
  parentIdField: z.string().max(100, '父ID字段名长度不能超过100个字符').optional(),
  treeNameField: z.string().max(100, '树节点名称字段长度不能超过100个字符').optional(),
  treeCodeField: z.string().max(100, '树节点编码字段长度不能超过100个字符').optional(),
  treeSortField: z.string().max(100, '树节点排序字段长度不能超过100个字符').optional(),
  treeLevelField: z.string().max(100, '树层级字段长度不能超过100个字符').optional(),
  treePathField: z.string().max(100, '树路径字段长度不能超过100个字符').optional(),
  configStatus: z.number().optional(),
})

type TableConfigFormData = z.infer<typeof tableConfigSchema>

interface TableConfigFormProps {
  initialData?: DevTableConfig
  defaultParentId?: number
  onSubmit: (data: TableConfigCreateDto | TableConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function TableConfigForm({ 
  initialData, 
  defaultParentId,
  onSubmit, 
  onCancel, 
  loading = false 
}: TableConfigFormProps) {
  const form = useForm<TableConfigFormData>({
    resolver: zodResolver(tableConfigSchema),
    defaultValues: {
      tableName: initialData?.tableName || '',
      tableComment: initialData?.tableComment || '',
      moduleName: initialData?.moduleName || '',
      packageName: initialData?.packageName || '',
      className: initialData?.className || '',
      functionName: initialData?.functionName || '',
      author: initialData?.author || '',
      genEntity: initialData?.genEntity || 0,
      genController: initialData?.genController || 0,
      genService: initialData?.genService || 0,
      genMapper: initialData?.genMapper || 0,
      genDto: initialData?.genDto || 0,
      genVo: initialData?.genVo || 0,
      genFrontend: initialData?.genFrontend || 0,
      backendPath: initialData?.backendPath || '',
      frontendPath: initialData?.frontendPath || '',
      isTreeStructure: initialData?.isTreeStructure || 0,
      parentIdField: initialData?.parentIdField || '',
      treeNameField: initialData?.treeNameField || '',
      treeCodeField: initialData?.treeCodeField || '',
      treeSortField: initialData?.treeSortField || '',
      treeLevelField: initialData?.treeLevelField || '',
      treePathField: initialData?.treePathField || '',
      configStatus: initialData?.configStatus || 0,
    },
  })

  const handleSubmit = (data: TableConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as TableConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as TableConfigCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        <TextField
          control={form.control}
          name="tableName"
          label="表名"
          required
          placeholder="请输入表名"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="tableComment"
          label="表注释"
          placeholder="请输入表注释"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="moduleName"
          label="模块名称"
          required
          placeholder="请输入模块名称"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="packageName"
          label="包名"
          required
          placeholder="请输入包名"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="className"
          label="类名"
          required
          placeholder="请输入类名"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="functionName"
          label="功能名称"
          required
          placeholder="请输入功能名称"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="author"
          label="作者"
          placeholder="请输入作者"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genEntity"
          label="是否生成实体类"
          placeholder="请输入是否生成实体类"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genController"
          label="是否生成控制器"
          placeholder="请输入是否生成控制器"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genService"
          label="是否生成服务层"
          placeholder="请输入是否生成服务层"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genMapper"
          label="是否生成Mapper"
          placeholder="请输入是否生成Mapper"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genDto"
          label="是否生成DTO"
          placeholder="请输入是否生成DTO"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genVo"
          label="是否生成VO"
          placeholder="请输入是否生成VO"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="genFrontend"
          label="是否生成前端代码"
          placeholder="请输入是否生成前端代码"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="backendPath"
          label="后端代码路径"
          placeholder="请输入后端代码路径"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="frontendPath"
          label="前端代码路径"
          placeholder="请输入前端代码路径"
          disabled={loading}
        />
        <NumberField
          control={form.control}
          name="isTreeStructure"
          label="是否树形结构"
          placeholder="请输入是否树形结构"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="parentIdField"
          label="父ID字段名"
          placeholder="请输入父ID字段名"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="treeNameField"
          label="树节点名称字段"
          placeholder="请输入树节点名称字段"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="treeCodeField"
          label="树节点编码字段"
          placeholder="请输入树节点编码字段"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="treeSortField"
          label="树节点排序字段"
          placeholder="请输入树节点排序字段"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="treeLevelField"
          label="树层级字段"
          placeholder="请输入树层级字段"
          disabled={loading}
        />
        <TextField
          control={form.control}
          name="treePathField"
          label="树路径字段"
          placeholder="请输入树路径字段"
          disabled={loading}
        />
        <DictSelectField
          control={form.control}
          name="configStatus"
          label="配置状态"
          dictCode="TODO_DICT_CODE" // TODO: 请根据实际业务设置正确的字典编码
          valueType="number"
          placeholder="请选择配置状态"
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