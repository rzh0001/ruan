'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form, FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'
import { SelectWithClear, SelectWithClearContent, SelectWithClearItem, SelectWithClearTrigger, SelectWithClearValue } from '@/components/ui/select-with-clear'
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { DictSelectField } from '@/components/form/DictSelectField'

const FormSchema = z.object({
  basicSelect: z.string().optional(),
  dictSelect1: z.number().optional(),
  dictSelect2: z.string().optional(),
})

type FormData = z.infer<typeof FormSchema>

export default function TestSelectPage() {
  // 基础Select测试
  const [basicValue, setBasicValue] = useState<string>("")
  
  // 表单测试
  const form = useForm<FormData>({
    resolver: zodResolver(FormSchema),
    defaultValues: {
      basicSelect: "",
      dictSelect1: undefined,
      dictSelect2: "",
    }
  })

  function onSubmit(data: FormData) {
    console.log("Form Data:", data)
    alert(`表单数据: ${JSON.stringify(data, null, 2)}`)
  }

  const handleReset = () => {
    setBasicValue("")
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <h1 className="text-3xl font-bold">Select组件清空按钮测试页面</h1>
      
      {/* 基础Select测试 */}
      <Card>
        <CardHeader>
          <CardTitle>基础Select测试</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div>
            <label className="block text-sm font-medium mb-2">基础Select (带清空功能)</label>
            <SelectWithClear value={basicValue} onValueChange={(value) => {
              setBasicValue(value)
            }}>
              <SelectWithClearTrigger 
                className="w-[300px]" 
                value={basicValue}
                onReset={handleReset}
                allowClear={true}
              >
                <SelectWithClearValue placeholder="请选择选项" />
              </SelectWithClearTrigger>
              <SelectWithClearContent>
                <SelectWithClearItem value="option1">选项1</SelectWithClearItem>
                <SelectWithClearItem value="option2">选项2</SelectWithClearItem>
                <SelectWithClearItem value="option3">选项3</SelectWithClearItem>
              </SelectWithClearContent>
            </SelectWithClear>
            <p className="text-sm text-gray-500 mt-2">当前值: "{basicValue}" (长度: {basicValue.length})</p>
            <p className="text-sm text-blue-500">
              {basicValue ? '应该显示 CircleX 图标，点击可清空' : '应该显示下拉箭头'}
            </p>
          </div>
          
          <div className="flex gap-2">
            <Button onClick={() => setBasicValue("option2")} variant="outline" size="sm">
              设置为选项2
            </Button>
            <Button onClick={() => setBasicValue("")} variant="outline" size="sm">
              手动清空
            </Button>
            <Button onClick={() => console.log('Current basic value:', basicValue)} variant="outline" size="sm">
              打印当前值
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* 表单Select测试 */}
      <Card>
        <CardHeader>
          <CardTitle>表单Select测试</CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
              {/* 基础表单Select */}
              <FormField
                control={form.control}
                name="basicSelect"
                render={({ field }) => (
                  <FormItem>
                    <FormLabel>基础表单Select</FormLabel>
                    <SelectWithClear onValueChange={(value) => {
                      field.onChange(value)
                    }} value={field.value || ''} open={undefined}>
                      <FormControl>
                        <SelectWithClearTrigger 
                          value={field.value || ''} 
                          onReset={() => {
                            field.onChange('')
                          }}
                          allowClear={true}
                        >
                          <SelectWithClearValue placeholder="请选择基础选项" />
                        </SelectWithClearTrigger>
                      </FormControl>
                      <SelectWithClearContent>
                        <SelectWithClearItem value="basic1">基础选项1</SelectWithClearItem>
                        <SelectWithClearItem value="basic2">基础选项2</SelectWithClearItem>
                        <SelectWithClearItem value="basic3">基础选项3</SelectWithClearItem>
                      </SelectWithClearContent>
                    </SelectWithClear>
                    <p className="text-xs text-gray-500">
                      当前值: "{field.value || ''}" 
                      {field.value ? ' (应显示 CircleX)' : ' (应显示下拉箭头)'}
                    </p>
                    <FormMessage />
                  </FormItem>
                )}
              />

              {/* 字典Select测试 - 数字类型 */}
              <div>
                <DictSelectField
                  control={form.control}
                  name="dictSelect1"
                  label="字典选择1"
                  dictCode="YES_NO"
                  valueType="number"
                  placeholder="请选择是否"
                  allowClear={true}
                />
                <p className="text-xs text-gray-500 mt-1">
                  当前值: {form.watch('dictSelect1') ?? 'undefined'} (类型: {typeof form.watch('dictSelect1')})
                  {form.watch('dictSelect1') !== undefined ? ' (应显示 CircleX)' : ' (应显示下拉箭头)'}
                </p>
              </div>

              {/* 字典Select测试 - 字符串类型 */}
              <div>
                <DictSelectField
                  control={form.control}
                  name="dictSelect2"
                  label="字典选择2"
                  dictCode="ENABLE_STATUS"
                  valueType="string"
                  placeholder="请选择状态"
                  allowClear={true}
                />
                <p className="text-xs text-gray-500 mt-1">
                  当前值: "{form.watch('dictSelect2') || ''}" (类型: {typeof form.watch('dictSelect2')})
                  {form.watch('dictSelect2') ? ' (应显示 CircleX)' : ' (应显示下拉箭头)'}
                </p>
              </div>

              {/* 必填字段测试 - 不应该有清空按钮 */}
              <div>
                <DictSelectField
                  control={form.control}
                  name="dictSelect1"
                  label="必填字段"
                  dictCode="YES_NO"
                  valueType="number"
                  required={true}
                  allowClear={false}
                />
                <p className="text-xs text-blue-500 mt-1">
                  必填字段，不应该显示清空按钮，始终显示下拉箭头
                </p>
              </div>

              <div className="flex space-x-4">
                <Button type="submit">提交表单</Button>
                <Button type="button" variant="outline" onClick={() => form.reset()}>
                  重置表单
                </Button>
                <Button 
                  type="button" 
                  variant="outline" 
                  onClick={() => {
                    const values = form.getValues()
                    console.log('Current form values:', values)
                    alert(`当前表单值:\n${JSON.stringify(values, null, 2)}`)
                  }}
                >
                  查看当前值
                </Button>
                <Button 
                  type="button" 
                  variant="outline" 
                  onClick={() => {
                    form.setValue('dictSelect1', 1)
                    form.setValue('dictSelect2', 'ENABLED')
                    form.setValue('basicSelect', 'basic2')
                  }}
                >
                  设置测试值
                </Button>
              </div>
            </form>
          </Form>
        </CardContent>
      </Card>

      {/* 调试信息 */}
      <Card>
        <CardHeader>
          <CardTitle>实时调试信息</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-2 text-sm font-mono bg-gray-50 p-4 rounded">
            <p><strong>基础Select值:</strong> "{basicValue}" (长度: {basicValue.length})</p>
            <p><strong>表单basicSelect:</strong> "{form.watch('basicSelect') || ''}"</p>
            <p><strong>表单dictSelect1:</strong> {form.watch('dictSelect1') ?? 'undefined'} (类型: {typeof form.watch('dictSelect1')})</p>
            <p><strong>表单dictSelect2:</strong> "{form.watch('dictSelect2') || ''}" (类型: {typeof form.watch('dictSelect2')})</p>
            <p><strong>表单是否有错误:</strong> {Object.keys(form.formState.errors).length > 0 ? 'Yes' : 'No'}</p>
            <p><strong>表单是否脏数据:</strong> {form.formState.isDirty ? 'Yes' : 'No'}</p>
          </div>
        </CardContent>
      </Card>

      {/* Dialog 环境测试 */}
      <Card>
        <CardHeader>
          <CardTitle>Dialog 环境测试</CardTitle>
        </CardHeader>
        <CardContent>
          <Dialog>
            <DialogTrigger asChild>
              <Button variant="outline">打开 Dialog 测试</Button>
            </DialogTrigger>
            <DialogContent width="80%">
              <DialogHeader>
                <DialogTitle>Dialog 中的 Select 测试</DialogTitle>
              </DialogHeader>
              
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium mb-2">Dialog 中的基础 Select</label>
                  <SelectWithClear value={basicValue} onValueChange={(value) => {
                    setBasicValue(value)
                  }}>
                    <SelectWithClearTrigger 
                      className="w-[300px]" 
                      value={basicValue}
                      onReset={() => {
                        setBasicValue("")
                      }}
                      allowClear={true}
                    >
                      <SelectWithClearValue placeholder="请选择选项" />
                    </SelectWithClearTrigger>
                    <SelectWithClearContent>
                      <SelectWithClearItem value="dialog1">Dialog选项1</SelectWithClearItem>
                      <SelectWithClearItem value="dialog2">Dialog选项2</SelectWithClearItem>
                      <SelectWithClearItem value="dialog3">Dialog选项3</SelectWithClearItem>
                    </SelectWithClearContent>
                  </SelectWithClear>
                  <p className="text-sm text-gray-500 mt-2">
                    当前值: "{basicValue}" 
                    {basicValue ? ' (应显示 CircleX)' : ' (应显示下拉箭头)'}
                  </p>
                </div>

                <div>
                  <DictSelectField
                    control={form.control}
                    name="dictSelect1"
                    label="Dialog 中的字典选择"
                    dictCode="YES_NO"
                    valueType="number"
                    placeholder="请选择是否"
                    allowClear={true}
                  />
                  <p className="text-sm text-gray-500 mt-1">
                    当前值: {form.watch('dictSelect1') ?? 'undefined'}
                    {form.watch('dictSelect1') !== undefined ? ' (应显示 CircleX)' : ' (应显示下拉箭头)'}
                  </p>
                </div>

                <div className="flex gap-2">
                  <Button onClick={() => setBasicValue("dialog2")} variant="outline" size="sm">
                    设置基础值
                  </Button>
                  <Button onClick={() => form.setValue('dictSelect1', 1)} variant="outline" size="sm">
                    设置字典值
                  </Button>
                </div>
              </div>
            </DialogContent>
          </Dialog>
        </CardContent>
      </Card>
      <Card>
        <CardHeader>
          <CardTitle>测试说明</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-2 text-sm">
            <h4 className="font-medium text-green-600">预期行为：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>未选择时：显示下拉箭头 (ChevronDown)</li>
              <li>已选择时：显示清空按钮 (CircleX)</li>
              <li>点击清空按钮：清空选择，恢复下拉箭头</li>
              <li>必填字段：不显示清空按钮</li>
            </ul>
            
            <h4 className="font-medium text-blue-600 mt-4">测试步骤：</h4>
            <ol className="list-decimal list-inside space-y-1">
              <li>点击"设置测试值"按钮给所有字段设置值</li>
              <li>观察是否显示 CircleX 图标</li>
              <li>点击 CircleX 图标测试清空功能</li>
              <li>查看浏览器控制台的调试信息</li>
              <li>使用"查看当前值"检查表单状态</li>
            </ol>
            
            <h4 className="font-medium text-red-600 mt-4">如果清空按钮不工作：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>检查控制台是否有 "CircleX clicked" 日志</li>
              <li>检查是否有 JavaScript 错误</li>
              <li>确认图标是否正确显示</li>
              <li>尝试右键检查元素查看DOM结构</li>
            </ul>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}