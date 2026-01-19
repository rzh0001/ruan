'use client'

import { useForm } from 'react-hook-form'
import { Form } from '@/components/ui/form'
import { SelectField } from '@/components/form'
import { FORM_TYPE_OPTIONS } from '@/modules/dev/tableConfig/tableConfig.constants'
import { Button } from '@/components/ui/button'

export default function TestFormTypesPage() {
  const form = useForm({
    defaultValues: {
      testFormType: ''
    }
  })

  const handleSubmit = (data: any) => {
    console.log('选中的表单类型:', data.testFormType)
    alert(`选中的表单类型: ${data.testFormType}`)
  }

  return (
    <div className="p-6">
      <h1 className="text-2xl font-bold mb-6 text-center">表单类型选项验证页面</h1>
      
      <div className="max-w-2xl mx-auto p-6 bg-white border rounded-lg shadow-sm">
        <h2 className="text-xl font-bold mb-6 text-center">表单类型选项测试</h2>
        
        {/* 基本信息 */}
        <div className="mb-6 p-4 bg-blue-50 rounded-lg">
          <h3 className="font-semibold text-blue-800 mb-2">测试信息</h3>
          <p className="text-sm text-blue-700">
            当前常量中包含 <strong>{FORM_TYPE_OPTIONS.length}</strong> 个表单类型选项
          </p>
          <p className="text-sm text-blue-700">
            包括新增的"图标选择器"和"图片上传"选项
          </p>
        </div>

        {/* 实际表单测试 */}
        <Form {...form}>
          <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
            <SelectField
              control={form.control}
              name="testFormType"
              label="表单类型"
              options={FORM_TYPE_OPTIONS}
              placeholder="请选择表单类型"
              required
            />
            
            <div className="flex justify-center">
              <Button type="submit">
                测试选择
              </Button>
            </div>
          </form>
        </Form>

        {/* 当前选中值显示 */}
        <div className="mt-6 p-4 bg-gray-50 rounded-lg">
          <h3 className="font-semibold mb-2">当前选中值</h3>
          <p className="text-sm">
            {form.watch('testFormType') || '未选择任何选项'}
          </p>
        </div>

        {/* 所有选项列表 */}
        <div className="mt-6">
          <h3 className="font-semibold mb-3">所有可用选项</h3>
          <div className="grid grid-cols-1 gap-2">
            {FORM_TYPE_OPTIONS.map((option, index) => (
              <div 
                key={index} 
                className={`flex justify-between items-center p-3 rounded border ${
                  form.watch('testFormType') === option.value 
                    ? 'bg-blue-100 border-blue-300' 
                    : 'bg-gray-50 border-gray-200'
                }`}
              >
                <span className="font-medium">{option.label}</span>
                <code className="text-sm bg-white px-2 py-1 rounded border">
                  {option.value}
                </code>
              </div>
            ))}
          </div>
        </div>

        {/* 调试信息 */}
        <details className="mt-6">
          <summary className="cursor-pointer font-semibold">查看原始数据 (调试用)</summary>
          <pre className="mt-2 p-3 bg-gray-100 rounded text-xs overflow-auto">
            {JSON.stringify(FORM_TYPE_OPTIONS, null, 2)}
          </pre>
        </details>
      </div>
    </div>
  )
}