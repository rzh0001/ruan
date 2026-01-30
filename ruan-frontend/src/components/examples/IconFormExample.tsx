import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { IconInput, Icon } from '@/components/ui'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

// 表单验证 schema
const formSchema = z.object({
  name: z.string().min(1, '名称不能为空'),
  icon: z.string().min(1, '请选择图标'),
  description: z.string().optional(),
})

type FormData = z.infer<typeof formSchema>

export const IconFormExample = () => {
  const [previewIcon, setPreviewIcon] = useState<string>('')

  const form = useForm<FormData>({
    resolver: zodResolver(formSchema),
    defaultValues: {
      name: '',
      icon: '',
      description: '',
    },
  })

  const onSubmit = (data: FormData) => {
    console.log('表单数据:', data)
    alert(`提交成功！\n名称: ${data.name}\n图标: ${data.icon}\n描述: ${data.description || '无'}`)
  }

  const watchedIcon = form.watch('icon')

  return (
    <div className="max-w-2xl mx-auto p-6 space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>图标选择器使用示例</CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
              {/* 名称字段 */}
              <FormField
                control={form.control}
                name="name"
                render={({ field }) => (
                  <FormItem>
                    <FormLabel>名称</FormLabel>
                    <FormControl>
                      <Input placeholder="请输入名称" {...field} />
                    </FormControl>
                    <FormMessage />
                  </FormItem>
                )}
              />

              {/* 图标选择字段 */}
              <FormField
                control={form.control}
                name="icon"
                render={({ field }) => (
                  <FormItem>
                    <FormLabel>图标</FormLabel>
                    <FormControl>
                      <IconInput
                        value={field.value}
                        onChange={field.onChange}
                        placeholder="请选择图标"
                      />
                    </FormControl>
                    <FormMessage />
                  </FormItem>
                )}
              />

              {/* 描述字段 */}
              <FormField
                control={form.control}
                name="description"
                render={({ field }) => (
                  <FormItem>
                    <FormLabel>描述（可选）</FormLabel>
                    <FormControl>
                      <Input placeholder="请输入描述" {...field} />
                    </FormControl>
                    <FormMessage />
                  </FormItem>
                )}
              />

              {/* 图标预览 */}
              {watchedIcon && (
                <div className="p-4 border rounded-lg bg-muted/50">
                  <h4 className="text-sm font-medium mb-2">图标预览</h4>
                  <div className="flex items-center gap-4">
                    <div className="flex items-center gap-2">
                      <Icon name={watchedIcon} size={16} />
                      <span className="text-sm">小尺寸 (16px)</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <Icon name={watchedIcon} size={24} />
                      <span className="text-sm">中等尺寸 (24px)</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <Icon name={watchedIcon} size={32} />
                      <span className="text-sm">大尺寸 (32px)</span>
                    </div>
                  </div>
                  <div className="mt-2 text-xs text-muted-foreground">
                    图标名称: {watchedIcon}
                  </div>
                </div>
              )}

              {/* 提交按钮 */}
              <div className="flex gap-2">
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

      {/* 使用说明 */}
      <Card>
        <CardHeader>
          <CardTitle>使用说明</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div>
            <h4 className="font-medium mb-2">功能特点：</h4>
            <ul className="list-disc list-inside space-y-1 text-sm text-muted-foreground">
              <li>支持搜索图标名称</li>
              <li>按分类浏览图标</li>
              <li>实时预览选中的图标</li>
              <li>支持手动输入图标名称</li>
              <li>集成表单验证</li>
              <li>响应式设计</li>
            </ul>
          </div>
          
          <div>
            <h4 className="font-medium mb-2">扩展建议：</h4>
            <ul className="list-disc list-inside space-y-1 text-sm text-muted-foreground">
              <li>添加 Heroicons 支持更多图标</li>
              <li>添加 React Icons 获得最全面的图标库</li>
              <li>实现图标收藏功能</li>
              <li>支持自定义 SVG 图标上传</li>
              <li>添加图标使用统计</li>
            </ul>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}