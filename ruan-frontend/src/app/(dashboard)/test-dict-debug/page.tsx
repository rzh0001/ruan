'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { DictClearField } from '@/components/form/DictClearField'

interface TestForm {
  required: string
  optional: string
}

export default function TestDictDebugPage() {
  const form = useForm<TestForm>({
    defaultValues: {
      required: '',
      optional: '',
    },
  })

  const handleSubmit = (data: TestForm) => {
    console.log('表单数据:', data)
    alert(`提交成功！\n必填: ${data.required}\n可选: ${data.optional}`)
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <h1 className="text-2xl font-bold">字典清空功能调试</h1>
      
      <Card>
        <CardHeader>
          <CardTitle>测试必填字段清空功能</CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
              
              <DictClearField
                control={form.control}
                name="required"
                label="必填字段"
                dictCode="YES_NO"
                valueType="string"
                placeholder="请选择（必填）"
                required={true}
                description="这是必填字段，应该可以清空"
              />

              <DictClearField
                control={form.control}
                name="optional"
                label="可选字段"
                dictCode="YES_NO"
                valueType="string"
                placeholder="请选择（可选）"
                required={false}
                description="这是可选字段，应该可以清空"
              />

              <div className="flex gap-2">
                <Button type="submit">提交</Button>
                <Button type="button" variant="outline" onClick={() => form.reset()}>
                  重置
                </Button>
                <Button type="button" variant="outline" onClick={() => {
                  form.setValue('required', 'YES')
                  form.setValue('optional', 'NO')
                }}>
                  设置值
                </Button>
                <Button type="button" variant="outline" onClick={() => {
                  console.log('当前表单值:', form.getValues())
                  console.log('必填字段值:', form.watch('required'))
                  console.log('可选字段值:', form.watch('optional'))
                }}>
                  打印值
                </Button>
              </div>
            </form>
          </Form>
          
          <div className="mt-4 p-4 bg-gray-50 rounded">
            <h4 className="font-medium mb-2">实时数据监控：</h4>
            <p><strong>必填字段值:</strong> "{form.watch('required')}" ({typeof form.watch('required')})</p>
            <p><strong>可选字段值:</strong> "{form.watch('optional')}" ({typeof form.watch('optional')})</p>
            <p><strong>必填字段是否有值:</strong> {form.watch('required') !== null && form.watch('required') !== undefined && form.watch('required') !== "" ? 'true' : 'false'}</p>
            <p><strong>可选字段是否有值:</strong> {form.watch('optional') !== null && form.watch('optional') !== undefined && form.watch('optional') !== "" ? 'true' : 'false'}</p>
          </div>

          <div className="mt-4 p-4 bg-blue-50 rounded">
            <h4 className="font-medium mb-2 text-blue-800">调试说明：</h4>
            <ol className="list-decimal list-inside space-y-1 text-sm text-blue-700">
              <li>点击"设置值"给两个字段设置值</li>
              <li>观察两个字段是否都显示清空按钮（X图标）</li>
              <li>分别点击两个字段的清空按钮</li>
              <li>观察实时数据监控中的值变化</li>
              <li>如果清空按钮不工作，检查浏览器控制台是否有错误</li>
            </ol>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}