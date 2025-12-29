'use client'

import React from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Card, CardContent } from '@/components/ui/card'
import { DictSelect } from '@/modules/commons/components/DictSelect'
import { TextField, TextareaField } from '@/modules/commons/components/FormField'
import type { CodeGenFieldConfig } from '../types'
import { FORM_CONTROL_OPTIONS, QUERY_TYPE_OPTIONS } from '../types'

// 表单验证Schema
const fieldConfigSchema = z.object({
  fieldLabel: z.string().min(1, '显示名称不能为空'),
  fieldDescription: z.string().optional(),
  sortOrder: z.number().min(0, '排序不能小于0').optional(),
  
  // 表单配置
  formType: z.string().min(1, '表单类型不能为空'),
  isRequired: z.boolean(),
  isReadonly: z.boolean(),
  placeholder: z.string().optional(),
  
  // 验证规则
  minLength: z.number().min(0).optional(),
  maxLength: z.number().min(0).optional(),
  minValue: z.number().optional(),
  maxValue: z.number().optional(),
  regexPattern: z.string().optional(),
  validationMessage: z.string().optional(),
  
  // 查询配置
  isQueryField: z.boolean(),
  queryType: z.string().optional(),
  
  // 列表显示配置
  isListShow: z.boolean(),
  listWidth: z.number().min(50).optional(),
  isSortable: z.boolean(),
  
  // 数据字典配置
  dictCode: z.string().optional(),
  
  // 自定义选项配置
  customOptions: z.string().optional(),
  optionsApiUrl: z.string().optional(),
  optionLabelField: z.string().optional(),
  optionValueField: z.string().optional(),
})

type FieldConfigFormData = z.infer<typeof fieldConfigSchema>

interface FieldConfigFormProps {
  /** 字段配置数据 */
  field: CodeGenFieldConfig
  /** 更新回调 */
  onUpdate: (updates: Partial<CodeGenFieldConfig>) => void
  /** 是否只读模式 */
  readonly?: boolean
}

/**
 * 字段配置表单组件
 * 提供显示配置、表单配置、查询配置、验证规则配置等标签页
 */
export function FieldConfigForm({
  field,
  onUpdate,
  readonly = false
}: FieldConfigFormProps) {
  const form = useForm<FieldConfigFormData>({
    resolver: zodResolver(fieldConfigSchema),
    defaultValues: {
      fieldLabel: field.fieldLabel || '',
      fieldDescription: field.fieldDescription || '',
      sortOrder: field.sortOrder || 0,
      
      // 表单配置
      formType: field.formType || 'input',
      isRequired: (field.isRequired || 0) === 1,
      isReadonly: (field.isReadonly || 0) === 1,
      placeholder: field.placeholder || '',
      
      // 验证规则
      minLength: field.minLength || undefined,
      maxLength: field.maxLength || undefined,
      minValue: field.minValue || undefined,
      maxValue: field.maxValue || undefined,
      regexPattern: field.regexPattern || '',
      validationMessage: field.validationMessage || '',
      
      // 查询配置
      isQueryField: (field.isQueryField || 0) === 1,
      queryType: field.queryType || 'eq',
      
      // 列表显示配置
      isListShow: (field.isListShow || 0) === 1,
      listWidth: field.listWidth || undefined,
      isSortable: (field.isSortable || 0) === 1,
      
      // 数据字典配置
      dictCode: field.dictCode || '',
      
      // 自定义选项配置
      customOptions: field.customOptions || '',
      optionsApiUrl: field.optionsApiUrl || '',
      optionLabelField: field.optionLabelField || '',
      optionValueField: field.optionValueField || '',
    },
  })

  // 监听表单变化并自动保存
  const watchedValues = form.watch()
  
  React.useEffect(() => {
    if (!readonly) {
      const updates: Partial<CodeGenFieldConfig> = {
        fieldLabel: watchedValues.fieldLabel,
        fieldDescription: watchedValues.fieldDescription,
        sortOrder: watchedValues.sortOrder,
        
        // 表单配置
        formType: watchedValues.formType,
        isRequired: watchedValues.isRequired ? 1 : 0,
        isReadonly: watchedValues.isReadonly ? 1 : 0,
        placeholder: watchedValues.placeholder,
        
        // 验证规则
        minLength: watchedValues.minLength,
        maxLength: watchedValues.maxLength,
        minValue: watchedValues.minValue,
        maxValue: watchedValues.maxValue,
        regexPattern: watchedValues.regexPattern,
        validationMessage: watchedValues.validationMessage,
        
        // 查询配置
        isQueryField: watchedValues.isQueryField ? 1 : 0,
        queryType: watchedValues.queryType,
        
        // 列表显示配置
        isListShow: watchedValues.isListShow ? 1 : 0,
        listWidth: watchedValues.listWidth,
        isSortable: watchedValues.isSortable ? 1 : 0,
        
        // 数据字典配置
        dictCode: watchedValues.dictCode,
        
        // 自定义选项配置
        customOptions: watchedValues.customOptions,
        optionsApiUrl: watchedValues.optionsApiUrl,
        optionLabelField: watchedValues.optionLabelField,
        optionValueField: watchedValues.optionValueField,
      }
      onUpdate(updates)
    }
  }, [watchedValues, onUpdate, readonly])

  const formType = form.watch('formType')
  const isQueryField = form.watch('isQueryField')

  return (
    <Form {...form}>
      <Tabs defaultValue="display" className="w-full">
        <TabsList className="grid w-full grid-cols-4">
          <TabsTrigger value="display">显示配置</TabsTrigger>
          <TabsTrigger value="form">表单配置</TabsTrigger>
          <TabsTrigger value="query">查询配置</TabsTrigger>
          <TabsTrigger value="validation">验证规则</TabsTrigger>
        </TabsList>
        
        {/* 显示配置标签页 */}
        <TabsContent value="display" className="space-y-4">
          <Card>
            <CardContent className="pt-6 space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <TextField
                  control={form.control}
                  name="fieldLabel"
                  label="显示名称"
                  required
                  placeholder="请输入字段显示名称"
                  disabled={readonly}
                  description="在表单和列表中显示的字段名称"
                />
                
                <div>
                  <Label htmlFor="sortOrder">排序</Label>
                  <Input
                    id="sortOrder"
                    type="number"
                    min="0"
                    value={form.watch('sortOrder') || 0}
                    onChange={(e) => form.setValue('sortOrder', parseInt(e.target.value) || 0)}
                    disabled={readonly}
                    placeholder="0"
                  />
                  <p className="text-xs text-gray-500 mt-1">数字越小排序越靠前</p>
                </div>
              </div>
              
              <TextareaField
                control={form.control}
                name="fieldDescription"
                label="字段描述"
                placeholder="请输入字段描述"
                disabled={readonly}
                description="字段的详细说明，用于生成注释和文档"
              />
              
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div className="flex items-center justify-between">
                  <div>
                    <Label htmlFor="isListShow">在列表中显示</Label>
                    <p className="text-xs text-gray-500">是否在数据列表中显示此字段</p>
                  </div>
                  <Switch
                    id="isListShow"
                    checked={form.watch('isListShow')}
                    onCheckedChange={(checked) => form.setValue('isListShow', checked)}
                    disabled={readonly}
                  />
                </div>
                
                <div className="flex items-center justify-between">
                  <div>
                    <Label htmlFor="isSortable">可排序</Label>
                    <p className="text-xs text-gray-500">列表中是否支持按此字段排序</p>
                  </div>
                  <Switch
                    id="isSortable"
                    checked={form.watch('isSortable')}
                    onCheckedChange={(checked) => form.setValue('isSortable', checked)}
                    disabled={readonly}
                  />
                </div>
                
                <div>
                  <Label htmlFor="listWidth">列宽度</Label>
                  <Input
                    id="listWidth"
                    type="number"
                    min="50"
                    value={form.watch('listWidth') || ''}
                    onChange={(e) => form.setValue('listWidth', parseInt(e.target.value) || undefined)}
                    disabled={readonly}
                    placeholder="自动"
                  />
                  <p className="text-xs text-gray-500 mt-1">列表中的列宽度（像素）</p>
                </div>
              </div>
            </CardContent>
          </Card>
        </TabsContent>
        
        {/* 表单配置标签页 */}
        <TabsContent value="form" className="space-y-4">
          <Card>
            <CardContent className="pt-6 space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <Label htmlFor="formType">表单类型</Label>
                  <Select
                    value={formType}
                    onValueChange={(value) => form.setValue('formType', value)}
                    disabled={readonly}
                  >
                    <SelectTrigger>
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {FORM_CONTROL_OPTIONS.map((option) => (
                        <SelectItem key={option.value} value={option.value}>
                          {option.label}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  <p className="text-xs text-gray-500 mt-1">表单中使用的控件类型</p>
                </div>
                
                <TextField
                  control={form.control}
                  name="placeholder"
                  label="占位符"
                  placeholder="请输入占位符文本"
                  disabled={readonly}
                  description="表单控件的占位符提示文本"
                />
              </div>
              
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="flex items-center justify-between">
                  <div>
                    <Label htmlFor="isRequired">必填</Label>
                    <p className="text-xs text-gray-500">是否为必填字段</p>
                  </div>
                  <Switch
                    id="isRequired"
                    checked={form.watch('isRequired')}
                    onCheckedChange={(checked) => form.setValue('isRequired', checked)}
                    disabled={readonly}
                  />
                </div>
                
                <div className="flex items-center justify-between">
                  <div>
                    <Label htmlFor="isReadonly">只读</Label>
                    <p className="text-xs text-gray-500">是否为只读字段</p>
                  </div>
                  <Switch
                    id="isReadonly"
                    checked={form.watch('isReadonly')}
                    onCheckedChange={(checked) => form.setValue('isReadonly', checked)}
                    disabled={readonly}
                  />
                </div>
              </div>
              
              {/* 数据字典配置 */}
              {formType === 'select' && (
                <div className="space-y-4 p-4 bg-blue-50 rounded-lg">
                  <h4 className="font-medium text-blue-900">数据字典配置</h4>
                  
                  <div>
                    <Label htmlFor="dictCode">字典编码</Label>
                    <DictSelect
                      dictCode="sys_dict_type"
                      value={form.watch('dictCode')}
                      onValueChange={(value) => form.setValue('dictCode', value)}
                      placeholder="选择字典编码"
                      disabled={readonly}
                      allowClear
                    />
                    <p className="text-xs text-gray-500 mt-1">选择数据字典类型</p>
                  </div>
                </div>
              )}
              
              {/* 自定义选项配置 */}
              {formType === 'select' && !form.watch('dictCode') && (
                <div className="space-y-4 p-4 bg-gray-50 rounded-lg">
                  <h4 className="font-medium text-gray-900">自定义选项配置</h4>
                  
                  <TextareaField
                    control={form.control}
                    name="customOptions"
                    label="自定义选项JSON"
                    placeholder='[{"label":"选项1","value":"1"},{"label":"选项2","value":"2"}]'
                    disabled={readonly}
                    description="JSON格式的选项数据"
                  />
                  
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                    <TextField
                      control={form.control}
                      name="optionsApiUrl"
                      label="选项API地址"
                      placeholder="/api/options"
                      disabled={readonly}
                      description="动态获取选项的API地址"
                    />
                    
                    <TextField
                      control={form.control}
                      name="optionLabelField"
                      label="标签字段"
                      placeholder="label"
                      disabled={readonly}
                      description="选项显示文本的字段名"
                    />
                    
                    <TextField
                      control={form.control}
                      name="optionValueField"
                      label="值字段"
                      placeholder="value"
                      disabled={readonly}
                      description="选项值的字段名"
                    />
                  </div>
                </div>
              )}
            </CardContent>
          </Card>
        </TabsContent>
        
        {/* 查询配置标签页 */}
        <TabsContent value="query" className="space-y-4">
          <Card>
            <CardContent className="pt-6 space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <Label htmlFor="isQueryField">作为查询字段</Label>
                  <p className="text-xs text-gray-500">是否在查询表单中显示此字段</p>
                </div>
                <Switch
                  id="isQueryField"
                  checked={isQueryField}
                  onCheckedChange={(checked) => form.setValue('isQueryField', checked)}
                  disabled={readonly}
                />
              </div>
              
              {isQueryField && (
                <div>
                  <Label htmlFor="queryType">查询类型</Label>
                  <Select
                    value={form.watch('queryType')}
                    onValueChange={(value) => form.setValue('queryType', value)}
                    disabled={readonly}
                  >
                    <SelectTrigger>
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {QUERY_TYPE_OPTIONS.map((option) => (
                        <SelectItem key={option.value} value={option.value}>
                          {option.label}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  <p className="text-xs text-gray-500 mt-1">查询时使用的比较方式</p>
                </div>
              )}
            </CardContent>
          </Card>
        </TabsContent>
        
        {/* 验证规则标签页 */}
        <TabsContent value="validation" className="space-y-4">
          <Card>
            <CardContent className="pt-6 space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <Label htmlFor="minLength">最小长度</Label>
                  <Input
                    id="minLength"
                    type="number"
                    min="0"
                    value={form.watch('minLength') || ''}
                    onChange={(e) => form.setValue('minLength', parseInt(e.target.value) || undefined)}
                    disabled={readonly}
                    placeholder="不限制"
                  />
                  <p className="text-xs text-gray-500 mt-1">字符串最小长度限制</p>
                </div>
                
                <div>
                  <Label htmlFor="maxLength">最大长度</Label>
                  <Input
                    id="maxLength"
                    type="number"
                    min="0"
                    value={form.watch('maxLength') || ''}
                    onChange={(e) => form.setValue('maxLength', parseInt(e.target.value) || undefined)}
                    disabled={readonly}
                    placeholder="不限制"
                  />
                  <p className="text-xs text-gray-500 mt-1">字符串最大长度限制</p>
                </div>
              </div>
              
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <Label htmlFor="minValue">最小值</Label>
                  <Input
                    id="minValue"
                    type="number"
                    step="0.01"
                    value={form.watch('minValue') || ''}
                    onChange={(e) => form.setValue('minValue', parseFloat(e.target.value) || undefined)}
                    disabled={readonly}
                    placeholder="不限制"
                  />
                  <p className="text-xs text-gray-500 mt-1">数值最小值限制</p>
                </div>
                
                <div>
                  <Label htmlFor="maxValue">最大值</Label>
                  <Input
                    id="maxValue"
                    type="number"
                    step="0.01"
                    value={form.watch('maxValue') || ''}
                    onChange={(e) => form.setValue('maxValue', parseFloat(e.target.value) || undefined)}
                    disabled={readonly}
                    placeholder="不限制"
                  />
                  <p className="text-xs text-gray-500 mt-1">数值最大值限制</p>
                </div>
              </div>
              
              <TextField
                control={form.control}
                name="regexPattern"
                label="正则表达式"
                placeholder="^[a-zA-Z0-9_]+$"
                disabled={readonly}
                description="用于验证字段格式的正则表达式"
              />
              
              <TextField
                control={form.control}
                name="validationMessage"
                label="验证失败消息"
                placeholder="请输入有效的值"
                disabled={readonly}
                description="验证失败时显示的错误消息"
              />
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>
    </Form>
  )
}