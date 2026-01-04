'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, TextareaField, DictSelectField } from '@/modules/commons/components/FormField'
import { COMMON_DICT_CODES } from '@/modules/commons/constants/dictCodes'
import type { DevColumnConfig, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './columnConfig.types'

// 表单验证Schema
const columnConfigSchema = z.object({
  configId: z.number().min(1, '配置ID不能为空'),
  columnName: z.string().max(100, '数据库字段名长度不能超过100个字符').min(1, '数据库字段名不能为空'),
  columnType: z.string().max(100, '数据库字段类型长度不能超过100个字符').min(1, '数据库字段类型不能为空'),
  columnLength: z.number().optional(),
  isNullable: z.number().min(1, '是否可为空不能为空'),
  columnDefault: z.string().max(500, '默认值长度不能超过500个字符').optional(),
  columnComment: z.string().max(500, '字段注释长度不能超过500个字符').optional(),
  isPrimaryKey: z.number().optional(),
  javaFieldName: z.string().max(100, 'Java字段名长度不能超过100个字符').min(1, 'Java字段名不能为空'),
  javaType: z.string().max(100, 'Java类型长度不能超过100个字符').min(1, 'Java类型不能为空'),
  fieldLabel: z.string().max(100, '字段显示名称长度不能超过100个字符').min(1, '字段显示名称不能为空'),
  fieldDescription: z.string().max(500, '字段描述长度不能超过500个字符').optional(),
  sortOrder: z.number().optional(),
  formType: z.string().max(50, '表单类型长度不能超过50个字符').optional(),
  isRequired: z.number().optional(),
  isReadonly: z.number().optional(),
  placeholder: z.string().max(200, '占位符长度不能超过200个字符').optional(),
  minLength: z.number().optional(),
  maxLength: z.number().optional(),
  minValue: z.number().optional(),
  maxValue: z.number().optional(),
  regexPattern: z.string().max(500, '正则表达式长度不能超过500个字符').optional(),
  validationMessage: z.string().max(200, '验证失败消息长度不能超过200个字符').optional(),
  isQueryField: z.number().optional(),
  queryType: z.string().max(50, '查询类型长度不能超过50个字符').optional(),
  isListShow: z.number().optional(),
  listWidth: z.number().optional(),
  isSortable: z.number().optional(),
  dictCode: z.string().max(100, '数据字典编码长度不能超过100个字符').optional(),
  customOptions: z.string().max(16383, '自定义选项JSON长度不能超过16383个字符').optional(),
  optionsApiUrl: z.string().max(500, '选项数据API地址长度不能超过500个字符').optional(),
  optionLabelField: z.string().max(100, '选项标签字段长度不能超过100个字符').optional(),
  optionValueField: z.string().max(100, '选项值字段长度不能超过100个字符').optional(),
  isIgnored: z.number().optional(),
})

type ColumnConfigFormData = z.infer<typeof columnConfigSchema>

interface ColumnConfigFormProps {
  initialData?: DevColumnConfig
  defaultParentId?: number
  defaultConfigId?: number
  onSubmit: (data: ColumnConfigCreateDto | ColumnConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function ColumnConfigForm({ 
  initialData, 
  defaultParentId,
  defaultConfigId,
  onSubmit, 
  onCancel, 
  loading = false 
}: ColumnConfigFormProps) {
  const form = useForm<ColumnConfigFormData>({
    resolver: zodResolver(columnConfigSchema),
    defaultValues: {
      configId: initialData?.configId || defaultConfigId,
      columnName: initialData?.columnName || '',
      columnType: initialData?.columnType || '',
      columnLength: initialData?.columnLength,
      isNullable: initialData?.isNullable,
      columnDefault: initialData?.columnDefault || '',
      columnComment: initialData?.columnComment || '',
      isPrimaryKey: initialData?.isPrimaryKey,
      javaFieldName: initialData?.javaFieldName || '',
      javaType: initialData?.javaType || '',
      fieldLabel: initialData?.fieldLabel || '',
      fieldDescription: initialData?.fieldDescription || '',
      sortOrder: initialData?.sortOrder,
      formType: initialData?.formType || '',
      isRequired: initialData?.isRequired,
      isReadonly: initialData?.isReadonly,
      placeholder: initialData?.placeholder || '',
      minLength: initialData?.minLength,
      maxLength: initialData?.maxLength,
      minValue: initialData?.minValue || undefined,
      maxValue: initialData?.maxValue || undefined,
      regexPattern: initialData?.regexPattern || '',
      validationMessage: initialData?.validationMessage || '',
      isQueryField: initialData?.isQueryField,
      queryType: initialData?.queryType || '',
      isListShow: initialData?.isListShow,
      listWidth: initialData?.listWidth,
      isSortable: initialData?.isSortable,
      dictCode: initialData?.dictCode || '',
      customOptions: initialData?.customOptions || '',
      optionsApiUrl: initialData?.optionsApiUrl || '',
      optionLabelField: initialData?.optionLabelField || '',
      optionValueField: initialData?.optionValueField || '',
      isIgnored: initialData?.isIgnored || 0,
    },
  })

  const handleSubmit = (data: ColumnConfigFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as ColumnConfigUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as ColumnConfigCreateDto)
    }
  }

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-8">
        {/* 基础字段信息 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-blue-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">基础字段信息</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <NumberField
              control={form.control}
              name="configId"
              label="配置ID"
              required
              placeholder="请输入配置ID"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="columnName"
              label="数据库字段名"
              required
              placeholder="请输入数据库字段名"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="columnType"
              label="数据库字段类型"
              required
              dictCode="TODO_DICT_CODE" // TODO: 请根据实际业务设置正确的字典编码
              valueType="number"
              placeholder="请选择数据库字段类型"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="columnLength"
              label="字段长度"
              placeholder="请输入字段长度"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="isNullable"
              label="是否可为空"
              required
              placeholder="0或1"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="columnDefault"
              label="默认值"
              placeholder="请输入默认值"
              disabled={loading}
            />
            <div className="md:col-span-3">
              <TextField
                control={form.control}
                name="columnComment"
                label="字段注释"
                placeholder="请输入字段注释"
                disabled={loading}
              />
            </div>
            <NumberField
              control={form.control}
              name="isPrimaryKey"
              label="是否主键"
              placeholder="0或1"
              disabled={loading}
            />
          </div>
        </div>

        {/* Java字段配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-green-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">Java字段配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <TextField
              control={form.control}
              name="javaFieldName"
              label="Java字段名"
              required
              placeholder="请输入Java字段名"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="javaType"
              label="Java类型"
              required
              dictCode="TODO_DICT_CODE" // TODO: 请根据实际业务设置正确的字典编码
              valueType="number"
              placeholder="请选择Java类型"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="fieldLabel"
              label="字段显示名称"
              required
              placeholder="请输入字段显示名称"
              disabled={loading}
            />
            <div className="md:col-span-3">
              <TextField
                control={form.control}
                name="fieldDescription"
                label="字段描述"
                placeholder="请输入字段描述"
                disabled={loading}
              />
            </div>
            <NumberField
              control={form.control}
              name="sortOrder"
              label="排序"
              placeholder="请输入排序"
              disabled={loading}
            />
          </div>
        </div>

        {/* 表单配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-purple-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">表单配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <DictSelectField
              control={form.control}
              name="formType"
              label="表单类型"
              dictCode="TODO_DICT_CODE" // TODO: 请根据实际业务设置正确的字典编码
              valueType="number"
              placeholder="请选择表单类型"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="isRequired"
              label="是否必填"
              placeholder="0或1"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="isReadonly"
              label="是否只读"
              placeholder="0或1"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="placeholder"
              label="占位符"
              placeholder="请输入占位符"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="minLength"
              label="最小长度"
              placeholder="请输入最小长度"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="maxLength"
              label="最大长度"
              placeholder="请输入最大长度"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="minValue"
              label="最小值"
              placeholder="请输入最小值"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="maxValue"
              label="最大值"
              placeholder="请输入最大值"
              disabled={loading}
            />
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="regexPattern"
              label="正则表达式"
              placeholder="请输入正则表达式"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="validationMessage"
              label="验证失败消息"
              placeholder="请输入验证失败消息"
              disabled={loading}
            />
          </div>
        </div>

        {/* 查询配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-orange-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">查询配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <NumberField
              control={form.control}
              name="isQueryField"
              label="是否查询字段"
              placeholder="0或1"
              disabled={loading}
            />
            <DictSelectField
              control={form.control}
              name="queryType"
              label="查询类型"
              dictCode="TODO_DICT_CODE" // TODO: 请根据实际业务设置正确的字典编码
              valueType="number"
              placeholder="请选择查询类型"
              disabled={loading}
            />
          </div>
        </div>

        {/* 列表显示配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-red-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">列表显示配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <NumberField
              control={form.control}
              name="isListShow"
              label="是否在列表显示"
              placeholder="0或1"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="listWidth"
              label="列表列宽度"
              placeholder="请输入列表列宽度"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="isSortable"
              label="是否可排序"
              placeholder="0或1"
              disabled={loading}
            />
          </div>
        </div>

        {/* 选项数据配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-indigo-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">选项数据配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <TextField
              control={form.control}
              name="dictCode"
              label="数据字典编码"
              placeholder="请输入数据字典编码"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="optionsApiUrl"
              label="选项数据API地址"
              placeholder="请输入选项数据API地址"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="optionLabelField"
              label="选项标签字段"
              placeholder="请输入选项标签字段"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="optionValueField"
              label="选项值字段"
              placeholder="请输入选项值字段"
              disabled={loading}
            />
            <div className="md:col-span-2">
              <TextField
                control={form.control}
                name="customOptions"
                label="自定义选项JSON"
                placeholder="请输入自定义选项JSON"
                disabled={loading}
              />
            </div>
            <NumberField
              control={form.control}
              name="isIgnored"
              label="是否忽略"
              placeholder="0-否 1-是"
              disabled={loading}
            />
          </div>
        </div>

        <div className="flex justify-end gap-3 pt-6 border-t border-gray-200">
          <Button type="button" variant="outline" onClick={onCancel} size="lg">
            取消
          </Button>
          <Button type="submit" disabled={loading} size="lg">
            {loading ? '提交中...' : (initialData ? '更新' : '创建')}
          </Button>
        </div>
      </form>
    </Form>
  )
}