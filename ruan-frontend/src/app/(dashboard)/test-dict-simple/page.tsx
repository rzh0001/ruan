'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { DictClearField } from '@/components/form/DictClearField'

interface TestForm {
  status: string
  yesNo: number
  required: string
}

export default function TestDictSimplePage() {
  const form = useForm<TestForm>({
    defaultValues: {
      status: '',
      yesNo: undefined,
      required: '',
    },
  })

  const handleSubmit = (data: TestForm) => {
    console.log('表单数据:', data)
    alert(`提交成功！\n状态: ${data.status}\n是否: ${data.yesNo}\n必填: ${data.required}`)
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <h1 className="text-2xl font-bold">简单字典测试</h1>
      
      <Card>
        <CardHeader>
          <CardTitle>DictClearField 简单测试</CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
              
              <DictClearField
                control={form.control}
                name="status"
                label="状态"
                dictCode="ENABLE_STATUS"
                valueType="string"
                placeholder="请选择状态"
              />

              <DictClearField
                control={form.control}
                name="yesNo"
                label="是否"
                dictCode="YES_NO"
                valueType="number"
                placeholder="请选择是否"
              />

              <DictClearField
                control={form.control}
                name="required"
                label="必填字段"
                dictCode="ENABLE_STATUS"
                valueType="string"
                placeholder="请选择（必填）"
                required={true}
              />

              <div className="flex gap-2">
                <Button type="submit">提交</Button>
                <Button type="button" variant="outline" onClick={() => form.reset()}>
                  重置
                </Button>
                <Button type="button" variant="outline" onClick={() => {
                  form.setValue('status', 'ENABLED')
                  form.setValue('yesNo', 1)
                  form.setValue('required', 'DISABLED')
                }}>
                  设置值
                </Button>
              </div>
            </form>
          </Form>
          
          <div className="mt-4 p-4 bg-gray-50 rounded">
            <p><strong>状态值:</strong> "{form.watch('status')}" ({typeof form.watch('status')})</p>
            <p><strong>是否值:</strong> {form.watch('yesNo') ?? 'undefined'} ({typeof form.watch('yesNo')})</p>
            <p><strong>必填值:</strong> "{form.watch('required')}" ({typeof form.watch('required')})</p>
            <p className="text-sm text-blue-600 mt-2">
              💡 注意：必填字段也可以清空，便于用户重新选择
            </p>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}