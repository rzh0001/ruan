'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { DictSelectField } from '@/components/form/DictSelectField'

// 表单验证模式
const testFormSchema = z.object({
  stringDict: z.string().optional(),
  numberDict: z.number().optional(),
  requiredDict: z.string().min(1, '此字段为必填'),
  statusDict: z.number().optional(),
})

type TestFormData = z.infer<typeof testFormSchema>

export default function TestDictSelectPage() {
  const [loading, setLoading] = useState(false)
  
  const form = useForm<TestFormData>({
    resolver: zodResolver(testFormSchema),
    defaultValues: {
      stringDict: '',
      numberDict: undefined,
      requiredDict: '',
      statusDict: undefined,
    },
  })

  const handleSubmit = (data: TestFormData) => {
    console.log('表单数据:', data)
    alert(`表单提交成功！\n${JSON.stringify(data, null, 2)}`)
  }

  const handleReset = () => {
    form.reset()
  }

  const handleSetTestData = () => {
    form.setValue('stringDict', 'ENABLED')
    form.setValue('numberDict', 1)
    form.setValue('requiredDict', 'YES')
    form.setValue('statusDict', 1)
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <h1 className="text-3xl font-bold">字典选择字段测试页面</h1>
      
      <Card>
        <CardHeader>
          <CardTitle>DictSelectField 清空功能测试</CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
              
              {/* 字符串类型字典 - 可清空 */}
              <DictSelectField
                control={form.control}
                name="stringDict"
                label="状态选择"
                dictCode="ENABLE_STATUS"
                valueType="string"
                placeholder="请选择状态"
                allowClear={true}
                description="字符串类型，可清空"
              />

              {/* 数字类型字典 - 可清空 */}
              <DictSelectField
                control={form.control}
                name="numberDict"
                label="是否选择"
                dictCode="YES_NO"
                valueType="number"
                placeholder="请选择是否"
                allowClear={true}
                description="数字类型，可清空"
              />

              {/* 必填字段 - 不可清空 */}
              <DictSelectField
                control={form.control}
                name="requiredDict"
                label="必填选择"
                dictCode="YES_NO"
                valueType="string"
                required={true}
                placeholder="请选择（必填）"
                allowClear={false}
                description="必填字段，不显示清空按钮"
              />

              {/* 状态字典 - 数字类型 */}
              <DictSelectField
                control={form.control}
                name="statusDict"
                label="启用状态"
                dictCode="ENABLE_STATUS"
                valueType="number"
                placeholder="请选择启用状态"
                allowClear={true}
                description="数字类型状态字典"
              />

              <div className="flex justify-end space-x-2 pt-4">
                <Button type="button" variant="outline" onClick={handleReset} disabled={loading}>
                  重置表单
                </Button>
                <Button type="button" variant="outline" onClick={handleSetTestData} disabled={loading}>
                  设置测试数据
                </Button>
                <Button type="submit" disabled={loading}>
                  {loading ? '提交中...' : '提交表单'}
                </Button>
              </div>
            </form>
          </Form>
        </CardContent>
      </Card>

      {/* 实时表单数据显示 */}
      <Card>
        <CardHeader>
          <CardTitle>实时表单数据</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-2 text-sm font-mono bg-gray-50 p-4 rounded">
            <p><strong>字符串字典:</strong> "{form.watch('stringDict') || ''}" (类型: {typeof form.watch('stringDict')})</p>
            <p><strong>数字字典:</strong> {form.watch('numberDict') ?? 'undefined'} (类型: {typeof form.watch('numberDict')})</p>
            <p><strong>必填字典:</strong> "{form.watch('requiredDict') || ''}" (类型: {typeof form.watch('requiredDict')})</p>
            <p><strong>状态字典:</strong> {form.watch('statusDict') ?? 'undefined'} (类型: {typeof form.watch('statusDict')})</p>
            <p><strong>表单错误:</strong> {JSON.stringify(form.formState.errors, null, 2)}</p>
            <p><strong>表单是否脏数据:</strong> {form.formState.isDirty ? 'Yes' : 'No'}</p>
          </div>
        </CardContent>
      </Card>

      {/* 测试说明 */}
      <Card>
        <CardHeader>
          <CardTitle>测试说明</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-2 text-sm">
            <h4 className="font-medium text-green-600">DictSelectField 特性：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>自动加载指定字典代码的数据</li>
              <li>支持字符串和数字类型值</li>
              <li>可配置是否允许清空</li>
              <li>必填字段不显示清空按钮</li>
              <li>清空功能应该正确重置字段值</li>
            </ul>
            
            <h4 className="font-medium text-blue-600 mt-4">测试步骤：</h4>
            <ol className="list-decimal list-inside space-y-1">
              <li>点击"设置测试数据"按钮给所有字段设置值</li>
              <li>观察哪些字段显示清空按钮（X图标）</li>
              <li>点击清空按钮测试清空功能</li>
              <li>检查实时数据中的值和类型是否正确</li>
              <li>确认必填字段不显示清空按钮</li>
              <li>测试表单验证是否正常工作</li>
            </ol>
            
            <h4 className="font-medium text-red-600 mt-4">预期行为：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>字符串类型清空后应该变为空字符串 ""</li>
              <li>数字类型清空后应该变为 undefined</li>
              <li>必填字段不应该显示清空按钮</li>
              <li>清空按钮点击后不应该打开下拉列表</li>
              <li>清空后图标应该从 X 变为下拉箭头</li>
            </ul>
            
            <h4 className="font-medium text-purple-600 mt-4">字典代码说明：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li><code>ENABLE_STATUS</code>: 启用状态字典（启用/禁用）</li>
              <li><code>YES_NO</code>: 是否字典（是/否）</li>
            </ul>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}