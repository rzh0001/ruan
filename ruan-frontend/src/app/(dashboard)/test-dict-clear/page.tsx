'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { DictClearField } from '@/components/form/DictClearField'

// 表单验证模式
const testFormSchema = z.object({
  stringDict: z.string().optional(),
  numberDict: z.number().optional(),
  requiredDict: z.string().min(1, '此字段为必填'),
  statusDict: z.number().optional(),
  enableDict: z.string().optional(),
})

type TestFormData = z.infer<typeof testFormSchema>

export default function TestDictClearPage() {
  const [loading, setLoading] = useState(false)
  
  const form = useForm<TestFormData>({
    resolver: zodResolver(testFormSchema),
    defaultValues: {
      stringDict: '',
      numberDict: undefined,
      requiredDict: '',
      statusDict: undefined,
      enableDict: '',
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
    form.setValue('enableDict', 'ENABLED')
  }

  const handleClearAll = () => {
    form.setValue('stringDict', '')
    form.setValue('numberDict', undefined)
    form.setValue('requiredDict', '')
    form.setValue('statusDict', undefined)
    form.setValue('enableDict', '')
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <h1 className="text-3xl font-bold">新版字典选择字段测试页面</h1>
      
      <Card>
        <CardHeader>
          <CardTitle>DictClearField 组件测试</CardTitle>
          <p className="text-sm text-gray-600">基于新的 SelectClear 组件重新设计的字典选择字段</p>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
              
              {/* 字符串类型字典 */}
              <DictClearField
                control={form.control}
                name="stringDict"
                label="状态选择"
                dictCode="ENABLE_STATUS"
                valueType="string"
                placeholder="请选择状态"
                description="字符串类型，支持清空"
              />

              {/* 数字类型字典 */}
              <DictClearField
                control={form.control}
                name="numberDict"
                label="是否选择"
                dictCode="YES_NO"
                valueType="number"
                placeholder="请选择是否"
                description="数字类型，支持清空"
              />

              {/* 必填字段 */}
              <DictClearField
                control={form.control}
                name="requiredDict"
                label="必填选择"
                dictCode="YES_NO"
                valueType="string"
                required={true}
                placeholder="请选择（必填）"
                description="必填字段，但允许清空重新选择"
              />

              {/* 状态字典 - 数字类型 */}
              <DictClearField
                control={form.control}
                name="statusDict"
                label="启用状态"
                dictCode="ENABLE_STATUS"
                valueType="number"
                placeholder="请选择启用状态"
                description="数字类型状态字典"
              />

              {/* 启用字典 - 字符串类型 */}
              <DictClearField
                control={form.control}
                name="enableDict"
                label="启用禁用"
                dictCode="ENABLE_STATUS"
                valueType="string"
                placeholder="请选择启用状态"
                description="字符串类型启用字典"
              />

              <div className="flex justify-end space-x-2 pt-4">
                <Button type="button" variant="outline" onClick={handleReset} disabled={loading}>
                  重置表单
                </Button>
                <Button type="button" variant="outline" onClick={handleClearAll} disabled={loading}>
                  清空所有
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
            <p><strong>启用字典:</strong> "{form.watch('enableDict') || ''}" (类型: {typeof form.watch('enableDict')})</p>
            <p><strong>表单错误:</strong> {JSON.stringify(form.formState.errors, null, 2)}</p>
            <p><strong>表单是否脏数据:</strong> {form.formState.isDirty ? 'Yes' : 'No'}</p>
          </div>
        </CardContent>
      </Card>

      {/* 对比说明 */}
      <Card>
        <CardHeader>
          <CardTitle>新版本 vs 旧版本对比</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div>
              <h4 className="font-medium text-green-600 mb-2">新版本 DictClearField 优势：</h4>
              <ul className="list-disc list-inside space-y-1 text-sm">
                <li>基于可靠的 SelectClear 组件</li>
                <li>清空功能完全正常工作</li>
                <li>图标状态切换明确（下拉箭头 ↔ X）</li>
                <li>类型转换逻辑清晰</li>
                <li>所有字段都支持清空，无需配置</li>
                <li>加载状态和错误状态处理</li>
                <li>更简洁的API，更好的用户体验</li>
              </ul>
            </div>
            <div>
              <h4 className="font-medium text-red-600 mb-2">旧版本 DictSelectField 问题：</h4>
              <ul className="list-disc list-inside space-y-1 text-sm">
                <li>清空功能不稳定</li>
                <li>需要配置 allowClear 属性</li>
                <li>类型转换可能出错</li>
                <li>视觉反馈不够明确</li>
                <li>依赖复杂的 DictSelect 组件</li>
                <li>事件处理逻辑复杂</li>
                <li>用户体验不一致</li>
              </ul>
            </div>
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
            <h4 className="font-medium text-blue-600">测试步骤：</h4>
            <ol className="list-decimal list-inside space-y-1">
              <li>点击"设置测试数据"按钮给所有字段设置值</li>
              <li>观察哪些字段显示清空按钮（X图标）</li>
              <li>点击清空按钮测试清空功能</li>
              <li>检查实时数据中的值和类型是否正确</li>
              <li>确认必填字段不显示清空按钮</li>
              <li>测试表单验证是否正常工作</li>
              <li>尝试"清空所有"按钮的效果</li>
            </ol>
            
            <h4 className="font-medium text-green-600 mt-4">预期行为：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>未选择时：显示下拉箭头</li>
              <li>已选择时：显示清空按钮（X）</li>
              <li>点击清空按钮：值正确重置，图标变为下拉箭头</li>
              <li>字符串类型清空后：值为空字符串 ""</li>
              <li>数字类型清空后：值为 undefined</li>
              <li>所有字段都支持清空，无需额外配置</li>
              <li>清空按钮点击不会打开下拉列表</li>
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