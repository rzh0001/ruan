'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { TextField, NumberField, SelectClearField, IconField, type SelectClearOption } from '@/components/form'

// 表单验证模式
const menuFormSchema = z.object({
  menuName: z.string().min(1, '菜单名称不能为空').max(50, '菜单名称长度不能超过50个字符'),
  menuCode: z.string().optional(),
  parentId: z.number().optional(),
  menuType: z.number().optional(),
  path: z.string().optional(),
  component: z.string().optional(),
  icon: z.string().optional(),
  permissionCode: z.string().optional(),
  sortOrder: z.number().optional(),
  status: z.number().optional(),
  isHidden: z.number().optional(),
})

type MenuFormData = z.infer<typeof menuFormSchema>

export default function TestMenuFormPage() {
  const [loading, setLoading] = useState(false)
  
  const form = useForm<MenuFormData>({
    resolver: zodResolver(menuFormSchema),
    defaultValues: {
      menuName: '',
      menuCode: '',
      parentId: 0,
      menuType: 2,
      path: '',
      component: '',
      icon: '',
      permissionCode: '',
      sortOrder: 0,
      status: 1,
      isHidden: 0,
    },
  })

  // 菜单类型选项
  const menuTypeOptions: SelectClearOption[] = [
    { label: '目录', value: 1 },
    { label: '菜单', value: 2 },
    { label: '按钮', value: 3 },
  ]

  // 上级菜单选项
  const parentMenuOptions: SelectClearOption[] = [
    { label: '顶级菜单', value: 0 },
    { label: '系统管理', value: 1 },
    { label: '开发工具', value: 2 },
    { label: '用户管理', value: 3 },
  ]

  // 状态选项
  const statusOptions: SelectClearOption[] = [
    { label: '正常', value: 1 },
    { label: '停用', value: 0 },
  ]

  // 是否隐藏选项
  const hiddenOptions: SelectClearOption[] = [
    { label: '显示', value: 0 },
    { label: '隐藏', value: 1 },
  ]

  const handleSubmit = (data: MenuFormData) => {
    console.log('表单数据:', data)
    alert(`表单提交成功！\n${JSON.stringify(data, null, 2)}`)
  }

  const handleReset = () => {
    form.reset()
  }

  const handleSetTestData = () => {
    form.setValue('menuName', '测试菜单')
    form.setValue('menuCode', 'test:menu')
    form.setValue('parentId', 1)
    form.setValue('menuType', 2)
    form.setValue('path', '/test/menu')
    form.setValue('component', '/test/menu/page')
    form.setValue('icon', 'Menu')
    form.setValue('permissionCode', 'test:menu:view')
    form.setValue('sortOrder', 100)
    form.setValue('status', 1)
    form.setValue('isHidden', 0)
  }

  return (
    <div className="container mx-auto p-6 space-y-8">
      <h1 className="text-3xl font-bold">菜单表单测试页面</h1>
      
      <Card>
        <CardHeader>
          <CardTitle>新版本菜单表单 (使用 SelectClearField)</CardTitle>
        </CardHeader>
        <CardContent>
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-6">
              <div className="grid grid-cols-2 gap-4">
                <TextField
                  control={form.control}
                  name="menuName"
                  label="菜单名称"
                  required
                  placeholder="请输入菜单名称"
                  disabled={loading}
                />

                <TextField
                  control={form.control}
                  name="menuCode"
                  label="菜单编码"
                  placeholder="请输入菜单编码"
                  disabled={loading}
                />

                <SelectClearField
                  control={form.control}
                  name="parentId"
                  label="上级菜单"
                  options={parentMenuOptions}
                  placeholder="请选择上级菜单"
                  disabled={loading}
                />

                <SelectClearField
                  control={form.control}
                  name="menuType"
                  label="菜单类型"
                  options={menuTypeOptions}
                  placeholder="请选择菜单类型"
                  disabled={loading}
                />

                <TextField
                  control={form.control}
                  name="path"
                  label="路由路径"
                  placeholder="请输入路由路径"
                  disabled={loading}
                />

                <TextField
                  control={form.control}
                  name="component"
                  label="组件路径"
                  placeholder="请输入组件路径"
                  disabled={loading}
                />

                <IconField
                  control={form.control}
                  name="icon"
                  label="图标"
                  placeholder="请选择图标"
                  disabled={loading}
                />

                <TextField
                  control={form.control}
                  name="permissionCode"
                  label="权限标识"
                  placeholder="请输入权限标识"
                  disabled={loading}
                />

                <NumberField
                  control={form.control}
                  name="sortOrder"
                  label="显示顺序"
                  placeholder="请输入显示顺序"
                  disabled={loading}
                />

                <SelectClearField
                  control={form.control}
                  name="status"
                  label="状态"
                  options={statusOptions}
                  placeholder="请选择状态"
                  disabled={loading}
                />

                <SelectClearField
                  control={form.control}
                  name="isHidden"
                  label="是否隐藏"
                  options={hiddenOptions}
                  placeholder="请选择是否隐藏"
                  disabled={loading}
                />
              </div>

              <div className="flex justify-end space-x-2 pt-4">
                <Button type="button" variant="outline" onClick={handleReset} disabled={loading}>
                  重置表单
                </Button>
                <Button type="button" variant="outline" onClick={handleSetTestData} disabled={loading}>
                  设置测试数据
                </Button>
                <Button type="submit" disabled={loading}>
                  {loading ? '保存中...' : '保存'}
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
            <p><strong>菜单名称:</strong> "{form.watch('menuName') || ''}"</p>
            <p><strong>菜单编码:</strong> "{form.watch('menuCode') || ''}"</p>
            <p><strong>上级菜单:</strong> {form.watch('parentId') ?? 'undefined'} (类型: {typeof form.watch('parentId')})</p>
            <p><strong>菜单类型:</strong> {form.watch('menuType') ?? 'undefined'} (类型: {typeof form.watch('menuType')})</p>
            <p><strong>路由路径:</strong> "{form.watch('path') || ''}"</p>
            <p><strong>组件路径:</strong> "{form.watch('component') || ''}"</p>
            <p><strong>图标:</strong> "{form.watch('icon') || ''}"</p>
            <p><strong>权限标识:</strong> "{form.watch('permissionCode') || ''}"</p>
            <p><strong>显示顺序:</strong> {form.watch('sortOrder') ?? 'undefined'}</p>
            <p><strong>状态:</strong> {form.watch('status') ?? 'undefined'} (类型: {typeof form.watch('status')})</p>
            <p><strong>是否隐藏:</strong> {form.watch('isHidden') ?? 'undefined'} (类型: {typeof form.watch('isHidden')})</p>
            <p><strong>表单是否有错误:</strong> {Object.keys(form.formState.errors).length > 0 ? 'Yes' : 'No'}</p>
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
            <h4 className="font-medium text-green-600">新版本 SelectClearField 特性：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>未选择时：显示下拉箭头 (ChevronDown)</li>
              <li>已选择时：显示清空按钮 (X)</li>
              <li>点击清空按钮：清空选择，恢复下拉箭头</li>
              <li>清空按钮不会触发下拉列表打开</li>
              <li>支持数字和字符串类型的正确处理</li>
            </ul>
            
            <h4 className="font-medium text-blue-600 mt-4">测试步骤：</h4>
            <ol className="list-decimal list-inside space-y-1">
              <li>点击"设置测试数据"按钮给所有字段设置值</li>
              <li>观察选择字段是否显示 X 图标</li>
              <li>点击 X 图标测试清空功能</li>
              <li>确认清空后显示下拉箭头</li>
              <li>查看实时表单数据的类型是否正确</li>
            </ol>
            
            <h4 className="font-medium text-red-600 mt-4">与旧版本的区别：</h4>
            <ul className="list-disc list-inside space-y-1">
              <li>旧版本：清空按钮在悬停时显示，可能不够明显</li>
              <li>新版本：图标状态明确切换，交互更清晰</li>
              <li>旧版本：清空功能可能存在问题</li>
              <li>新版本：清空功能经过优化，更可靠</li>
            </ul>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}