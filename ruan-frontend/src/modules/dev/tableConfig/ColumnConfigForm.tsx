'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectField } from '@/components/form'
import { 
  FORM_TYPE_OPTIONS, 
  QUERY_TYPE_OPTIONS, 
  JAVA_TYPE_OPTIONS, 
  COLUMN_TYPE_OPTIONS, 
  YES_NO_OPTIONS 
} from './tableConfig.constants'
import type { DevColumnConfig, ColumnConfigCreateDto, ColumnConfigUpdateDto } from './tableConfig.types'

// 表单验证Schema
const columnConfigSchema = z.object({
  configId: z.number().min(1, '配置ID不能为空'),
  columnName: z.string().max(100, '数据库字段名长度不能超过100个字符').min(1, '数据库字段名不能为空'),
  columnType: z.string().max(100, '数据库字段类型长度不能超过100个字符').min(1, '数据库字段类型不能为空'),
  columnLength: z.number().optional(),
  isNullable: z.number().min(0, '是否可为空不能为空'),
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
  isQueryField: z.number().optional(),
  queryType: z.string().max(50, '查询类型长度不能超过50个字符').optional(),
  isListShow: z.number().optional(),
  listWidth: z.number().optional(),
  isSortable: z.number().optional(),
  dictCode: z.string().max(100, '数据字典编码长度不能超过100个字符').optional(),
  isIgnored: z.number().optional(),
})

type ColumnConfigFormData = z.infer<typeof columnConfigSchema>

interface ColumnConfigFormProps {
  initialData?: DevColumnConfig
  defaultConfigId?: number
  onSubmit: (data: ColumnConfigCreateDto | ColumnConfigUpdateDto) => void
  onCancel: () => void
  loading?: boolean
}

export function ColumnConfigForm({ 
  initialData, 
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
      isNullable: initialData?.isNullable || 0,
      columnDefault: initialData?.columnDefault || '',
      columnComment: initialData?.columnComment || '',
      isPrimaryKey: initialData?.isPrimaryKey || 0,
      javaFieldName: initialData?.javaFieldName || '',
      javaType: initialData?.javaType || '',
      fieldLabel: initialData?.fieldLabel || '',
      fieldDescription: initialData?.fieldDescription || '',
      sortOrder: initialData?.sortOrder,
      formType: initialData?.formType || '',
      isRequired: initialData?.isRequired || 0,
      isReadonly: initialData?.isReadonly || 0,
      isQueryField: initialData?.isQueryField || 0,
      queryType: initialData?.queryType || '',
      isListShow: initialData?.isListShow || 1,
      listWidth: initialData?.listWidth,
      isSortable: initialData?.isSortable || 0,
      dictCode: initialData?.dictCode || '',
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
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
        {/* 基础字段信息 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-blue-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">基础字段信息</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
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
            <SelectField
              control={form.control}
              name="columnType"
              label="数据库字段类型"
              required
              options={COLUMN_TYPE_OPTIONS}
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
            <SelectField
              control={form.control}
              name="isNullable"
              label="是否可为空"
              required
              options={YES_NO_OPTIONS}
              placeholder="请选择是否可为空"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="columnDefault"
              label="默认值"
              placeholder="请输入默认值"
              disabled={loading}
            />
            <div className="md:col-span-2">
              <TextField
                control={form.control}
                name="columnComment"
                label="字段注释"
                placeholder="请输入字段注释"
                disabled={loading}
              />
            </div>
            <SelectField
              control={form.control}
              name="isPrimaryKey"
              label="是否主键"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否主键"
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
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <TextField
              control={form.control}
              name="javaFieldName"
              label="Java字段名"
              required
              placeholder="请输入Java字段名"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="javaType"
              label="Java类型"
              required
              options={JAVA_TYPE_OPTIONS}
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
            <NumberField
              control={form.control}
              name="sortOrder"
              label="排序"
              placeholder="请输入排序"
              disabled={loading}
            />
            <div className="md:col-span-2">
              <TextField
                control={form.control}
                name="fieldDescription"
                label="字段描述"
                placeholder="请输入字段描述"
                disabled={loading}
              />
            </div>
          </div>
        </div>

        {/* 表单配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-purple-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">表单配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <SelectField
              control={form.control}
              name="formType"
              label="表单类型"
              options={FORM_TYPE_OPTIONS}
              placeholder="请选择表单类型"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="isRequired"
              label="是否必填"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否必填"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="isReadonly"
              label="是否只读"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否只读"
              disabled={loading}
            />
            <TextField
              control={form.control}
              name="dictCode"
              label="数据字典编码"
              placeholder="请输入数据字典编码"
              disabled={loading}
            />
          </div>
          
          {/* 表单类型选项调试信息 */}
          <div className="p-4 bg-blue-50 border border-blue-200 rounded-lg">
            <h4 className="font-medium text-blue-800 mb-2">表单类型选项 (共 {FORM_TYPE_OPTIONS.length} 个)</h4>
            <div className="grid grid-cols-2 md:grid-cols-3 gap-2 text-sm">
              {FORM_TYPE_OPTIONS.map((option, index) => (
                <div key={index} className="flex justify-between bg-white p-2 rounded border">
                  <span className="font-medium">{option.label}</span>
                  <code className="text-blue-600">{option.value}</code>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* 查询配置 */}
        <div className="space-y-4">
          <div className="flex items-center gap-3 pb-2 border-b border-gray-200">
            <div className="w-1 h-6 bg-orange-500 rounded-full"></div>
            <h3 className="text-lg font-semibold text-gray-900">查询配置</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <SelectField
              control={form.control}
              name="isQueryField"
              label="是否查询字段"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否查询字段"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="queryType"
              label="查询类型"
              options={QUERY_TYPE_OPTIONS}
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
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <SelectField
              control={form.control}
              name="isListShow"
              label="是否在列表显示"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否在列表显示"
              disabled={loading}
            />
            <NumberField
              control={form.control}
              name="listWidth"
              label="列表列宽度"
              placeholder="请输入列表列宽度"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="isSortable"
              label="是否可排序"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否可排序"
              disabled={loading}
            />
            <SelectField
              control={form.control}
              name="isIgnored"
              label="是否忽略"
              options={YES_NO_OPTIONS}
              placeholder="请选择是否忽略"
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