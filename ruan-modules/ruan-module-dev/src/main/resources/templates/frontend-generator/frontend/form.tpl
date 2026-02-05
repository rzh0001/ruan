'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
#if(isTreeStructure)
import { useMemo } from 'react'
#end
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { TextField, NumberField, SelectClearField, TextareaField, PhoneField, DictClearField, IconField, ImageUploadField, CheckboxField, ColorField } from '@/components/form'
#if(isTreeStructure)
import { use#(className)Tree } from './#(entityName).hooks'
import type { #(className)TreeVO } from './#(entityName).types'
#end
import type { #(className), #(className)CreateDto, #(className)UpdateDto } from './#(entityName).types'

// 表单验证模式
const #(entityName)Schema = z.object({
#for(field : formFields)
  #(field.javaFieldName): #(generateZodValidation(field)),
#end
})

type #(className)FormData = z.infer<typeof #(entityName)Schema>

interface #(className)FormProps {
  initialData?: #(className)
#if(isTreeStructure)
  #(parentIdField)?: number // 预设的父节点ID，用于添加子项时自动带入上级节点
#end
  onSubmit: (data: #(className)CreateDto | #(className)UpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function #(className)Form({ initialData#if(isTreeStructure), #(parentIdField)#end, onSubmit, onCancel, loading }: #(className)FormProps) {
#if(isTreeStructure)
  // 获取树形数据
  const { data: treeData = [], isLoading: treeLoading } = use#(className)Tree()

  // 转换树形数据为选择选项
  const parentOptions = useMemo(() => {
    const options = [{ label: '顶级节点', value: 0 }]
    
    const flattenTree = (nodes: #(className)TreeVO[], level = 0): void => {
      nodes.forEach(node => {
        const prefix = '　'.repeat(level) // 使用全角空格缩进
        options.push({
          label: `${prefix}${node.#(treeNameField)}`,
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

#end
  const form = useForm<#(className)FormData>({
    resolver: zodResolver(#(entityName)Schema),
    defaultValues: {
#for(field : formFields)
#if(field.javaFieldName == parentIdField && isTreeStructure)
      #(field.javaFieldName): initialData?.#(field.javaFieldName) ?? #(parentIdField) ?? #(getDefaultValue(field)),
#else
      #(field.javaFieldName): initialData?.#(field.javaFieldName) ?? #(getDefaultValue(field)),
#end
#end
    },
  })

  const handleSubmit = (data: #(className)FormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as #(className)UpdateDto)
    } else {
      // 创建模式
      onSubmit(data as #(className)CreateDto)
    }
  }

  return (
    <div className="space-y-6">
      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
#for(field : formFields)
#if(field.isEditable == 0)
            {/* 不可编辑字段：创建时不显示，编辑时显示但只读 */}
            {initialData && (
#if(field.formType == "textarea")
              <div className="lg:col-span-2">
                <TextareaField
                  control={form.control}
                  name="#(field.javaFieldName)"
                  label="#(field.fieldLabel)"
#if(field.isRequired == 1)
                  required
#end
                  placeholder="请输入#(field.fieldLabel)"
                  disabled={true}
                />
              </div>
#elseif(field.formType == "number" || field.javaType == "Integer" || field.javaType == "Long" || field.javaType == "Double" || field.javaType == "Float" || field.javaType == "BigDecimal")
              <NumberField
                control={form.control}
                name="#(field.javaFieldName)"
                label="#(field.fieldLabel)"
#if(field.isRequired == 1)
                required
#end
                placeholder="请输入#(field.fieldLabel)"
                disabled={true}
              />
#else
              <TextField
                control={form.control}
                name="#(field.javaFieldName)"
                label="#(field.fieldLabel)"
#if(field.isRequired == 1)
                required
#end
                placeholder="请输入#(field.fieldLabel)"
                disabled={true}
              />
#end
            )}
#elseif(field.javaFieldName == parentIdField && isTreeStructure)
            <SelectClearField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              options={parentOptions}
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading || treeLoading}
            />
#elseif(field.formType == "tree-select" && isTreeStructure)
            <SelectClearField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              options={parentOptions}
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading || treeLoading}
            />
#elseif(field.formType == "textarea")
            <div className="lg:col-span-2">
              <TextareaField
                control={form.control}
                name="#(field.javaFieldName)"
                label="#(field.fieldLabel)"
#if(field.isRequired == 1)
                required
#end
                placeholder="请输入#(field.fieldLabel)"
                disabled={loading}
              />
            </div>
#elseif(field.dictCode)
            <DictClearField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              dictCode="#(field.dictCode)"
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
              valueType="#if(field.javaType == "Integer" || field.javaType == "Long")number#else string#end"
            />
#elseif(field.formType == "number" || field.javaType == "Integer" || field.javaType == "Long" || field.javaType == "Double" || field.javaType == "Float" || field.javaType == "BigDecimal")
            <NumberField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
#if(field.isRequired == 1)
              required
#end
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "phone")
            <PhoneField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
#if(field.isRequired == 1)
              required
#end
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "password")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="password"
#if(field.isRequired == 1)
              required
#end
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "email")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="text"
#if(field.isRequired == 1)
              required
#end
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "date" || field.javaType == "LocalDate")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="date"
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "datetime" || field.javaType == "LocalDateTime")
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
              type="datetime-local"
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "icon")
            <IconField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "color")
            <ColorField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
#if(field.isRequired == 1)
              required
#end
              placeholder="请选择#(field.fieldLabel)"
              disabled={loading}
            />
#elseif(field.formType == "image")
            <div className="lg:col-span-2">
              <ImageUploadField
                control={form.control}
                name="#(field.javaFieldName)"
                label="#(field.fieldLabel)"
#if(field.isRequired == 1)
                required
#end
                disabled={loading}
              />
            </div>
#elseif(field.formType == "checkbox" || field.formType == "switch")
            <CheckboxField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
#if(field.isRequired == 1)
              required
#end
              disabled={loading}
            />
#else
            <TextField
              control={form.control}
              name="#(field.javaFieldName)"
              label="#(field.fieldLabel)"
#if(field.isRequired == 1)
              required
#end
              placeholder="请输入#(field.fieldLabel)"
              disabled={loading}
            />
#end
#end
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