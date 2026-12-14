'use client'

import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { ColorField } from '@/components/form'
import { useState } from 'react'

// 表单验证模式
const colorTestSchema = z.object({
  primaryColor: z.string().regex(/^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$/, '请输入有效的颜色值（如：#FF0000）'),
  secondaryColor: z.string().regex(/^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$/, '请输入有效的颜色值（如：#FF0000）').optional().or(z.literal('')),
  backgroundColor: z.string().regex(/^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$/, '请输入有效的颜色值（如：#FF0000）'),
  textColor: z.string().regex(/^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$/, '请输入有效的颜色值（如：#FF0000）'),
})

type ColorTestFormData = z.infer<typeof colorTestSchema>

export default function ColorPickerTestPage() {
  const [submittedData, setSubmittedData] = useState<ColorTestFormData | null>(null)

  const form = useForm<ColorTestFormData>({
    resolver: zodResolver(colorTestSchema),
    defaultValues: {
      primaryColor: '#3B82F6',
      secondaryColor: '',
      backgroundColor: '#FFFFFF',
      textColor: '#000000',
    },
  })

  const handleSubmit = (data: ColorTestFormData) => {
    console.log('表单数据:', data)
    setSubmittedData(data)
  }

  const watchedValues = useWatch({ control: form.control })

  return (
    <div className="container mx-auto py-8 space-y-8">
      <div className="text-center">
        <h1 className="text-3xl font-bold">颜色选择器测试</h1>
        <p className="text-muted-foreground mt-2">测试颜色选择器组件的功能</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        {/* 表单区域 */}
        <Card>
          <CardHeader>
            <CardTitle>颜色配置表单</CardTitle>
            <CardDescription>使用颜色选择器配置主题颜色</CardDescription>
          </CardHeader>
          <CardContent>
            <Form {...form}>
              <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
                <ColorField
                  control={form.control}
                  name="primaryColor"
                  label="主色调"
                  required
                  placeholder="请选择主色调"
                />

                <ColorField
                  control={form.control}
                  name="secondaryColor"
                  label="辅助色"
                  placeholder="请选择辅助色（可选）"
                />

                <ColorField
                  control={form.control}
                  name="backgroundColor"
                  label="背景色"
                  required
                  placeholder="请选择背景色"
                />

                <ColorField
                  control={form.control}
                  name="textColor"
                  label="文字色"
                  required
                  placeholder="请选择文字色"
                />

                <div className="flex gap-4">
                  <Button type="submit">提交</Button>
                  <Button 
                    type="button" 
                    variant="outline" 
                    onClick={() => form.reset()}
                  >
                    重置
                  </Button>
                </div>
              </form>
            </Form>
          </CardContent>
        </Card>

        {/* 预览区域 */}
        <Card>
          <CardHeader>
            <CardTitle>实时预览</CardTitle>
            <CardDescription>查看颜色选择的实时效果</CardDescription>
          </CardHeader>
          <CardContent className="space-y-6">
            {/* 颜色预览卡片 */}
            <div 
              className="p-6 border-2 transition-all duration-300"
              style={{ 
                backgroundColor: watchedValues.backgroundColor || '#FFFFFF',
                color: watchedValues.textColor || '#000000',
                borderColor: watchedValues.primaryColor || '#3B82F6'
              }}
            >
              <h3 className="text-lg font-semibold mb-2">预览卡片</h3>
              <p className="mb-4">这是一个使用所选颜色的预览卡片。</p>
              <div className="flex gap-2">
                <div 
                  className="px-4 py-2 rounded-(--radius-ui-sm) text-white font-medium"
                  style={{ backgroundColor: watchedValues.primaryColor || '#3B82F6' }}
                >
                  主按钮
                </div>
                {watchedValues.secondaryColor && (
                  <div 
                    className="px-4 py-2 rounded-(--radius-ui-sm) text-white font-medium"
                    style={{ backgroundColor: watchedValues.secondaryColor }}
                  >
                    辅助按钮
                  </div>
                )}
              </div>
            </div>

            {/* 颜色值显示 */}
            <div className="space-y-3">
              <h4 className="font-medium">当前颜色值：</h4>
              <div className="grid grid-cols-2 gap-3 text-sm">
                <div className="flex items-center gap-2">
                  <div 
                    className="w-4 h-4 rounded-(--radius-ui-sm) border"
                    style={{ backgroundColor: watchedValues.primaryColor || '#3B82F6' }}
                  />
                  <span>主色调: {watchedValues.primaryColor || '#3B82F6'}</span>
                </div>
                <div className="flex items-center gap-2">
                  <div 
                    className="w-4 h-4 rounded-(--radius-ui-sm) border"
                    style={{ backgroundColor: watchedValues.secondaryColor || '#transparent' }}
                  />
                  <span>辅助色: {watchedValues.secondaryColor || '未设置'}</span>
                </div>
                <div className="flex items-center gap-2">
                  <div 
                    className="w-4 h-4 rounded-(--radius-ui-sm) border"
                    style={{ backgroundColor: watchedValues.backgroundColor || '#FFFFFF' }}
                  />
                  <span>背景色: {watchedValues.backgroundColor || '#FFFFFF'}</span>
                </div>
                <div className="flex items-center gap-2">
                  <div 
                    className="w-4 h-4 rounded-(--radius-ui-sm) border"
                    style={{ backgroundColor: watchedValues.textColor || '#000000' }}
                  />
                  <span>文字色: {watchedValues.textColor || '#000000'}</span>
                </div>
              </div>
            </div>

            {/* 提交结果显示 */}
            {submittedData && (
              <div className="mt-6 p-4 bg-chart-3/10 border border-chart-3/30">
                <h4 className="font-medium text-green-600 mb-2">提交成功！</h4>
                <pre className="text-sm text-green-600/80 overflow-auto">
                  {JSON.stringify(submittedData, null, 2)}
                </pre>
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}