'use client'

import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form, FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { SelectClear, SelectClearContent, SelectClearItem, SelectClearTrigger, SelectClearValue } from '@/components/ui/select-clear'
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog'
import { DictSelect } from '@/components/DictSelect'
import { DictSelectField } from '@/components/form/DictSelectField'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'

const FormSchema = z.object({
  basicSelect: z.string().optional(),
  clearableSelect: z.string().optional(),
  dictSelect1: z.number().optional(),
  dictSelect2: z.string().optional(),
  requiredDict: z.number().min(1, '请选择选项'),
})

type FormData = z.infer<typeof FormSchema>

export default function ComponentsShowcasePage() {
  // 基础状态
  const [basicValue, setBasicValue] = useState<string>("")
  const [clearableValue, setClearableValue] = useState<string>("")
  
  // 表单
  const form = useForm<FormData>({
    resolver: zodResolver(FormSchema),
    defaultValues: {
      basicSelect: "",
      clearableSelect: "",
      dictSelect1: undefined,
      dictSelect2: "",
      requiredDict: undefined,
    }
  })

  const dictSelect1Value = useWatch({ control: form.control, name: 'dictSelect1' })
  const dictSelect2Value = useWatch({ control: form.control, name: 'dictSelect2' })

  function onSubmit(data: FormData) {
    alert(`表单数据:\n${JSON.stringify(data, null, 2)}`)
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold">组件展示</h1>
          <p className="text-muted-foreground mt-2">展示项目中的各种UI组件和使用示例</p>
        </div>
        <Badge variant="outline" className="text-sm">
          开发工具
        </Badge>
      </div>

      <Separator />

      {/* Select 组件对比 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            Select 组件对比
            <Badge variant="secondary">基础组件</Badge>
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {/* 原始 Select */}
            <div className="space-y-3">
              <div className="flex items-center gap-2">
                <h3 className="font-medium">原始 Select</h3>
                <Badge variant="outline">无清空功能</Badge>
              </div>
              <Select value={basicValue} onValueChange={setBasicValue}>
                <SelectTrigger className="w-full">
                  <SelectValue placeholder="请选择选项" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="option1">选项1</SelectItem>
                  <SelectItem value="option2">选项2</SelectItem>
                  <SelectItem value="option3">选项3</SelectItem>
                </SelectContent>
              </Select>
              <p className="text-sm text-muted-foreground">
                当前值: &quot;{basicValue}&quot; | 始终显示下拉箭头
              </p>
            </div>

            {/* 带清空功能的 Select */}
            <div className="space-y-3">
              <div className="flex items-center gap-2">
                <h3 className="font-medium">SelectClear</h3>
                <Badge variant="default">带清空功能</Badge>
              </div>
              <SelectClear value={clearableValue} onValueChange={setClearableValue}>
                <SelectClearTrigger 
                  className="w-full"
                  hasValue={Boolean(clearableValue)}
                  onClear={() => setClearableValue("")}
                >
                  <SelectClearValue placeholder="请选择选项" />
                </SelectClearTrigger>
                <SelectClearContent>
                  <SelectClearItem value="option1">选项1</SelectClearItem>
                  <SelectClearItem value="option2">选项2</SelectClearItem>
                  <SelectClearItem value="option3">选项3</SelectClearItem>
                </SelectClearContent>
              </SelectClear>
              <p className="text-sm text-muted-foreground">
                当前值: &quot;{clearableValue}&quot; | 
                {clearableValue ? ' 显示清空按钮 (CircleX)' : ' 显示下拉箭头'}
              </p>
            </div>
          </div>

          <div className="flex gap-2 flex-wrap">
            <Button onClick={() => setBasicValue("option2")} variant="outline" size="sm">
              设置原始Select值
            </Button>
            <Button onClick={() => setClearableValue("option2")} variant="outline" size="sm">
              设置清空Select值
            </Button>
            <Button onClick={() => { setBasicValue(""); setClearableValue("") }} variant="outline" size="sm">
              清空所有
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* 字典选择组件 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            字典选择组件
            <Badge variant="secondary">业务组件</Badge>
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {/* 基础字典选择 */}
            <div className="space-y-3">
              <div className="flex items-center gap-2">
                <h3 className="font-medium">DictSelect - 数字类型</h3>
                <Badge variant="outline">YES_NO</Badge>
              </div>
              <DictSelect
                dictCode="YES_NO"
                value={dictSelect1Value}
                onValueChange={(value) => form.setValue('dictSelect1', Number(value))}
                onReset={() => form.setValue('dictSelect1', undefined)}
                placeholder="请选择是否"
                valueType="number"
                allowClear={true}
              />
              <p className="text-sm text-muted-foreground">
                当前值: {dictSelect1Value ?? 'undefined'} (类型: {typeof dictSelect1Value})
              </p>
            </div>

            {/* 字符串类型字典选择 */}
            <div className="space-y-3">
              <div className="flex items-center gap-2">
                <h3 className="font-medium">DictSelect - 字符串类型</h3>
                <Badge variant="outline">ENABLE_STATUS</Badge>
              </div>
              <DictSelect
                dictCode="ENABLE_STATUS"
                value={dictSelect2Value}
                onValueChange={(value) => form.setValue('dictSelect2', value)}
                onReset={() => form.setValue('dictSelect2', '')}
                placeholder="请选择状态"
                valueType="string"
                allowClear={true}
              />
              <p className="text-sm text-muted-foreground">
                当前值: &quot;{dictSelect2Value || ''}&quot; (类型: {typeof dictSelect2Value})
              </p>
            </div>
          </div>

          <div className="flex gap-2">
            <Button onClick={() => form.setValue('dictSelect1', 1)} variant="outline" size="sm">
              设置数字字典值
            </Button>
            <Button onClick={() => form.setValue('dictSelect2', 'ENABLED')} variant="outline" size="sm">
              设置字符串字典值
            </Button>
            <Button onClick={() => { form.setValue('dictSelect1', undefined); form.setValue('dictSelect2', '') }} variant="outline" size="sm">
              清空字典值
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* 表单集成示例 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            表单集成示例
            <Badge variant="secondary">React Hook Form</Badge>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                {/* 基础表单Select */}
                <FormField
                  control={form.control}
                  name="basicSelect"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>基础表单Select</FormLabel>
                      <Select onValueChange={field.onChange} value={field.value || ''}>
                        <FormControl>
                          <SelectTrigger>
                            <SelectValue placeholder="请选择基础选项" />
                          </SelectTrigger>
                        </FormControl>
                        <SelectContent>
                          <SelectItem value="basic1">基础选项1</SelectItem>
                          <SelectItem value="basic2">基础选项2</SelectItem>
                          <SelectItem value="basic3">基础选项3</SelectItem>
                        </SelectContent>
                      </Select>
                      <FormMessage />
                    </FormItem>
                  )}
                />

                {/* 带清空功能的表单Select */}
                <FormField
                  control={form.control}
                  name="clearableSelect"
                  render={({ field }) => (
                    <FormItem>
                      <FormLabel>带清空功能的表单Select</FormLabel>
                      <SelectClear onValueChange={field.onChange} value={field.value || ''}>
                        <FormControl>
                          <SelectClearTrigger
                            hasValue={Boolean(field.value)}
                            onClear={() => field.onChange('')}
                          >
                            <SelectClearValue placeholder="请选择清空选项" />
                          </SelectClearTrigger>
                        </FormControl>
                        <SelectClearContent>
                          <SelectClearItem value="clear1">清空选项1</SelectClearItem>
                          <SelectClearItem value="clear2">清空选项2</SelectClearItem>
                          <SelectClearItem value="clear3">清空选项3</SelectClearItem>
                        </SelectClearContent>
                      </SelectClear>
                      <FormMessage />
                    </FormItem>
                  )}
                />

                {/* 字典选择字段 - 可选 */}
                <DictSelectField
                  control={form.control}
                  name="dictSelect1"
                  label="可选字典字段"
                  dictCode="YES_NO"
                  valueType="number"
                  placeholder="请选择是否"
                  allowClear={true}
                  required={false}
                />

                {/* 字典选择字段 - 必填 */}
                <DictSelectField
                  control={form.control}
                  name="requiredDict"
                  label="必填字典字段"
                  dictCode="YES_NO"
                  valueType="number"
                  placeholder="请选择是否"
                  allowClear={false}
                  required={true}
                />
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
                    alert(`当前表单值:\n${JSON.stringify(values, null, 2)}`)
                  }}
                >
                  查看当前值
                </Button>
              </div>
            </form>
          </Form>
        </CardContent>
      </Card>

      {/* Dialog 环境测试 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            Dialog 环境测试
            <Badge variant="secondary">弹窗环境</Badge>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <Dialog>
            <DialogTrigger asChild>
              <Button variant="outline">打开 Dialog 测试</Button>
            </DialogTrigger>
            <DialogContent width="80%">
              <DialogHeader>
                <DialogTitle>Dialog 中的组件测试</DialogTitle>
              </DialogHeader>
              
              <div className="space-y-4">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-sm font-medium mb-2">Dialog 中的基础 Select</label>
                    <Select value={basicValue} onValueChange={setBasicValue}>
                      <SelectTrigger>
                        <SelectValue placeholder="请选择选项" />
                      </SelectTrigger>
                      <SelectContent>
                        <SelectItem value="dialog1">Dialog选项1</SelectItem>
                        <SelectItem value="dialog2">Dialog选项2</SelectItem>
                        <SelectItem value="dialog3">Dialog选项3</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>

                  <div>
                    <label className="block text-sm font-medium mb-2">Dialog 中的清空 Select</label>
                    <SelectClear value={clearableValue} onValueChange={setClearableValue}>
                      <SelectClearTrigger
                        hasValue={Boolean(clearableValue)}
                        onClear={() => setClearableValue("")}
                      >
                        <SelectClearValue placeholder="请选择选项" />
                      </SelectClearTrigger>
                      <SelectClearContent>
                        <SelectClearItem value="dialog1">Dialog选项1</SelectClearItem>
                        <SelectClearItem value="dialog2">Dialog选项2</SelectClearItem>
                        <SelectClearItem value="dialog3">Dialog选项3</SelectClearItem>
                      </SelectClearContent>
                    </SelectClear>
                  </div>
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
                </div>

                <div className="flex gap-2">
                  <Button onClick={() => setBasicValue("dialog2")} variant="outline" size="sm">
                    设置基础值
                  </Button>
                  <Button onClick={() => setClearableValue("dialog2")} variant="outline" size="sm">
                    设置清空值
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

      {/* 使用说明 */}
      <Card>
        <CardHeader>
          <CardTitle>使用说明</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="space-y-4">
            <div>
              <h4 className="font-medium text-green-500 mb-2">组件特性对比：</h4>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="p-4 border">
                  <h5 className="font-medium mb-2">原始 Select</h5>
                  <ul className="text-sm space-y-1 text-muted-foreground">
                    <li>• 标准的下拉选择功能</li>
                    <li>• 始终显示下拉箭头</li>
                    <li>• 无清空功能</li>
                    <li>• 适用于不需要清空的场景</li>
                  </ul>
                </div>
                <div className="p-4 border bg-primary/5">
                  <h5 className="font-medium mb-2">SelectClear</h5>
                  <ul className="text-sm space-y-1 text-muted-foreground">
                    <li>• 智能图标切换</li>
                    <li>• 无值时显示下拉箭头</li>
                    <li>• 有值时显示清空按钮</li>
                    <li>• 支持 allowClear 配置</li>
                  </ul>
                </div>
              </div>
            </div>

            <div>
              <h4 className="font-medium text-primary mb-2">测试步骤：</h4>
              <ol className="list-decimal list-inside space-y-1 text-sm">
                <li>使用&quot;设置值&quot;按钮给组件设置值</li>
                <li>观察图标变化（下拉箭头 ↔ 清空按钮）</li>
                <li>点击清空按钮测试清空功能</li>
                <li>在 Dialog 中测试组件行为</li>
                <li>测试表单集成和验证</li>
              </ol>
            </div>

            <div>
              <h4 className="font-medium text-purple-500 mb-2">开发建议：</h4>
              <ul className="list-disc list-inside space-y-1 text-sm">
                <li>需要清空功能时使用 SelectClear</li>
                <li>必填字段设置 allowClear={false}</li>
                <li>字典选择推荐使用 DictSelectField</li>
                <li>注意数字和字符串类型的正确处理</li>
              </ul>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}