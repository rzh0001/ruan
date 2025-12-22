'use client'

import { ReactNode } from 'react'
import { useForm, FieldValues, Path } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Form, FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'

/**
 * 表单字段配置
 */
export interface FormFieldConfig {
  key: string
  label: string
  type: 'text' | 'password' | 'email' | 'number' | 'textarea' | 'select'
  required?: boolean
  placeholder?: string
  options?: { label: string; value: any }[]
  validation?: z.ZodType<any>
  disabled?: boolean
  description?: string
  gridCols?: number // 占用的网格列数，默认为3（label占1列，input占3列）
}

/**
 * 通用 CRUD 表单配置
 */
export interface CrudFormConfig<T, TCreate, TUpdate> {
  // 表单字段配置
  fields: FormFieldConfig[]
  
  // 验证 Schema
  createSchema: z.ZodType<TCreate>
  updateSchema: z.ZodType<TUpdate>
  
  // 数据转换函数
  transformToCreate?: (data: any) => TCreate
  transformToUpdate?: (data: any, initialData: T) => TUpdate
  
  // 自定义渲染
  renderCustomField?: (field: FormFieldConfig, form: any) => ReactNode
  renderDetailField?: (field: FormFieldConfig, value: any) => ReactNode
}

/**
 * 通用 CRUD 表单组件属性
 */
export interface CrudFormProps<T, TCreate, TUpdate> {
  config: CrudFormConfig<T, TCreate, TUpdate>
  mode: 'create' | 'edit' | 'detail'
  initialData?: T
  loading?: boolean
  onSubmit?: (data: TCreate | TUpdate) => void
  onCancel?: () => void
}

/**
 * 通用 CRUD 表单组件
 * 
 * 这个组件封装了常见的表单操作：
 * - 自动表单验证
 * - 多种字段类型支持
 * - 创建/编辑/详情三种模式
 * - 响应式布局
 * 
 * 使用方式：
 * ```tsx
 * <CrudForm config={accountFormConfig} mode="create" onSubmit={handleSubmit} />
 * ```
 */
export function CrudForm<T, TCreate, TUpdate>({
  config,
  mode,
  initialData,
  loading,
  onSubmit,
  onCancel
}: CrudFormProps<T, TCreate, TUpdate>) {
  const {
    fields,
    createSchema,
    updateSchema,
    transformToCreate,
    transformToUpdate,
    renderCustomField,
    renderDetailField
  } = config

  const isDetail = mode === 'detail'
  const isEdit = mode === 'edit'
  const isCreate = mode === 'create'

  // 选择合适的验证 Schema
  const schema = isCreate ? createSchema : updateSchema

  // 构建默认值
  const getDefaultValues = () => {
    const defaults: Record<string, any> = {}
    
    fields.forEach(field => {
      if (initialData && (initialData as any)[field.key] !== undefined) {
        defaults[field.key] = (initialData as any)[field.key]
      } else {
        // 根据字段类型设置默认值
        switch (field.type) {
          case 'number':
            defaults[field.key] = 0
            break
          case 'select':
            defaults[field.key] = field.options?.[0]?.value || ''
            break
          default:
            defaults[field.key] = ''
        }
      }
    })
    
    return defaults
  }

  const form = useForm<any>({
    resolver: zodResolver(schema as any),
    defaultValues: getDefaultValues(),
  })

  const handleSubmit = (data: any) => {
    if (!onSubmit) return

    let submitData: TCreate | TUpdate

    if (isCreate) {
      submitData = transformToCreate ? transformToCreate(data) : data
    } else if (isEdit && initialData) {
      submitData = transformToUpdate ? transformToUpdate(data, initialData) : data
    } else {
      return
    }

    onSubmit(submitData)
  }

  // 详情模式渲染
  if (isDetail && initialData) {
    return (
      <div className="grid gap-4 py-4">
        {fields.map((field) => {
          const value = (initialData as any)[field.key]
          
          return (
            <div key={field.key} className="grid grid-cols-4 items-center gap-4">
              <Label className="text-center font-medium">{field.label}</Label>
              <div className="col-span-3">
                {renderDetailField ? renderDetailField(field, value) : (
                  <span>{formatDetailValue(field, value)}</span>
                )}
              </div>
            </div>
          )
        })}
        
        <div className="flex justify-end gap-2 pt-4">
          <Button variant="outline" onClick={onCancel}>
            关闭
          </Button>
        </div>
      </div>
    )
  }

  // 表单模式渲染
  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4 py-2">
        {fields.map((field) => (
          <FormField
            key={field.key}
            control={form.control}
            name={field.key as Path<FieldValues>}
            render={({ field: formField }) => (
              <FormItem className="grid grid-cols-4 items-center gap-4">
                <FormLabel className="flex items-center justify-center gap-1 text-sm font-medium">
                  {field.label}
                  {field.required && <span className="text-red-500 text-xs">●</span>}
                </FormLabel>
                <div className={`col-span-${field.gridCols || 3}`}>
                  <FormControl>
                    {renderFormField(field, formField, loading)}
                  </FormControl>
                  <FormMessage />
                  {field.description && (
                    <p className="text-xs text-gray-500 mt-1">{field.description}</p>
                  )}
                </div>
              </FormItem>
            )}
          />
        ))}

        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="outline" onClick={onCancel}>
            取消
          </Button>
          <Button type="submit" disabled={loading}>
            {loading ? (isCreate ? '创建中...' : '保存中...') : (isCreate ? '创建' : '保存')}
          </Button>
        </div>
      </form>
    </Form>
  )
}

/**
 * 渲染表单字段
 */
function renderFormField(field: FormFieldConfig, formField: any, loading?: boolean) {
  const commonProps = {
    ...formField,
    disabled: loading || field.disabled,
    placeholder: field.placeholder
  }

  switch (field.type) {
    case 'password':
      return <Input type="password" {...commonProps} />
    
    case 'email':
      return <Input type="email" {...commonProps} />
    
    case 'number':
      return <Input type="number" {...commonProps} />
    
    case 'textarea':
      return <Textarea {...commonProps} />
    
    case 'select':
      return (
        <Select 
          onValueChange={formField.onChange} 
          value={formField.value?.toString() || ''}
          disabled={commonProps.disabled}
        >
          <SelectTrigger>
            <SelectValue placeholder={field.placeholder} />
          </SelectTrigger>
          <SelectContent>
            {field.options?.map(option => (
              <SelectItem key={option.value} value={option.value.toString()}>
                {option.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      )
    
    default:
      return <Input {...commonProps} />
  }
}

/**
 * 格式化详情显示值
 */
function formatDetailValue(field: FormFieldConfig, value: any): string {
  if (value === null || value === undefined || value === '') {
    return '-'
  }

  switch (field.type) {
    case 'select':
      const option = field.options?.find(opt => opt.value === value)
      return option ? option.label : String(value)
    
    case 'password':
      return '******'
    
    default:
      return String(value)
  }
}

/**
 * 创建表单字段配置的辅助函数
 */
export const createFormField = (config: FormFieldConfig): FormFieldConfig => config

/**
 * 创建选择字段的辅助函数
 */
export const createSelectField = (
  key: string,
  label: string,
  options: { label: string; value: any }[],
  config?: Partial<FormFieldConfig>
): FormFieldConfig => ({
  key,
  label,
  type: 'select',
  options,
  ...config
})

/**
 * 创建文本字段的辅助函数
 */
export const createTextField = (
  key: string,
  label: string,
  config?: Partial<FormFieldConfig>
): FormFieldConfig => ({
  key,
  label,
  type: 'text',
  ...config
})

/**
 * 创建数字字段的辅助函数
 */
export const createNumberField = (
  key: string,
  label: string,
  config?: Partial<FormFieldConfig>
): FormFieldConfig => ({
  key,
  label,
  type: 'number',
  ...config
})

/**
 * 创建密码字段的辅助函数
 */
export const createPasswordField = (
  key: string,
  label: string,
  config?: Partial<FormFieldConfig>
): FormFieldConfig => ({
  key,
  label,
  type: 'password',
  ...config
})

/**
 * 创建邮箱字段的辅助函数
 */
export const createEmailField = (
  key: string,
  label: string,
  config?: Partial<FormFieldConfig>
): FormFieldConfig => ({
  key,
  label,
  type: 'email',
  ...config
})