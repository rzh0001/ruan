'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { 
  TextField, 
  NumberField, 
  TextareaField, 
  SelectField, 
  IconField, 
  ImageUploadField 
} from '@/components/form'
import { FORM_TYPE_OPTIONS } from '../tableConfig/tableConfig.constants'

interface FieldPreviewProps {
  formType: string
  fieldLabel: string
  placeholder?: string
  isRequired?: boolean
  isReadonly?: boolean
  customOptions?: string
}

export function FieldPreview({
  formType,
  fieldLabel,
  placeholder,
  isRequired = false,
  isReadonly = false,
  customOptions
}: FieldPreviewProps) {
  const form = useForm({
    defaultValues: {
      previewField: ''
    }
  })

  // 解析自定义选项
  const parseOptions = (optionsJson?: string) => {
    if (!optionsJson) return []
    try {
      return JSON.parse(optionsJson)
    } catch {
      return []
    }
  }

  const renderField = () => {
    const commonProps = {
      control: form.control,
      name: 'previewField' as const,
      label: fieldLabel || '预览字段',
      required: isRequired,
      disabled: isReadonly,
      placeholder: placeholder || `请输入${fieldLabel || '内容'}`
    }

    switch (formType) {
      case 'input':
        return <TextField {...commonProps} />
      
      case 'number':
        return <NumberField {...commonProps} />
      
      case 'textarea':
        return <TextareaField {...commonProps} />
      
      case 'select':
        const options = parseOptions(customOptions)
        return (
          <SelectField 
            {...commonProps}
            options={options.length > 0 ? options : [
              { label: '选项1', value: 'option1' },
              { label: '选项2', value: 'option2' },
              { label: '选项3', value: 'option3' }
            ]}
          />
        )
      
      case 'icon':
        return <IconField {...commonProps} />
      
      case 'image':
        return <ImageUploadField {...commonProps} />
      
      case 'date':
        return <TextField {...commonProps} type="date" />
      
      case 'datetime':
        return <TextField {...commonProps} type="datetime-local" />
      
      case 'switch':
        return (
          <div className="flex items-center space-x-2">
            <label className="text-sm font-medium">{fieldLabel || '开关'}</label>
            <input 
              type="checkbox" 
              className="toggle" 
              disabled={isReadonly}
            />
          </div>
        )
      
      case 'radio':
        const radioOptions = parseOptions(customOptions)
        return (
          <div className="space-y-2">
            <label className="text-sm font-medium">{fieldLabel || '单选'}</label>
            {(radioOptions.length > 0 ? radioOptions : [
              { label: '选项1', value: 'option1' },
              { label: '选项2', value: 'option2' }
            ]).map((option: any, index: number) => (
              <div key={index} className="flex items-center space-x-2">
                <input 
                  type="radio" 
                  name="preview-radio" 
                  value={option.value}
                  disabled={isReadonly}
                />
                <label className="text-sm">{option.label}</label>
              </div>
            ))}
          </div>
        )
      
      case 'checkbox':
        const checkboxOptions = parseOptions(customOptions)
        return (
          <div className="space-y-2">
            <label className="text-sm font-medium">{fieldLabel || '复选框'}</label>
            {(checkboxOptions.length > 0 ? checkboxOptions : [
              { label: '选项1', value: 'option1' },
              { label: '选项2', value: 'option2' }
            ]).map((option: any, index: number) => (
              <div key={index} className="flex items-center space-x-2">
                <input 
                  type="checkbox" 
                  value={option.value}
                  disabled={isReadonly}
                />
                <label className="text-sm">{option.label}</label>
              </div>
            ))}
          </div>
        )
      
      default:
        return (
          <div className="text-center text-gray-500 py-4">
            <p>请选择表单类型</p>
          </div>
        )
    }
  }

  const getFormTypeName = () => {
    const option = FORM_TYPE_OPTIONS.find(opt => opt.value === formType)
    return option?.label || '未知类型'
  }

  return (
    <Card className="w-full">
      <CardHeader>
        <CardTitle className="text-lg">
          字段预览 - {getFormTypeName()}
        </CardTitle>
      </CardHeader>
      <CardContent>
        <Form {...form}>
          <div className="space-y-4">
            {renderField()}
            
            {/* 显示字段属性 */}
            <div className="mt-6 p-4 bg-gray-50 rounded-lg">
              <h4 className="text-sm font-medium text-gray-700 mb-2">字段属性</h4>
              <div className="grid grid-cols-2 gap-2 text-xs text-gray-600">
                <div>类型: {getFormTypeName()}</div>
                <div>必填: {isRequired ? '是' : '否'}</div>
                <div>只读: {isReadonly ? '是' : '否'}</div>
                <div>占位符: {placeholder || '无'}</div>
              </div>
              {customOptions && (
                <div className="mt-2">
                  <div className="text-xs text-gray-600">自定义选项:</div>
                  <pre className="text-xs bg-white p-2 rounded border mt-1 overflow-auto">
                    {customOptions}
                  </pre>
                </div>
              )}
            </div>
          </div>
        </Form>
      </CardContent>
    </Card>
  )
}