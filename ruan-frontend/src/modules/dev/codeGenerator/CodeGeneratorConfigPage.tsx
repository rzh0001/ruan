'use client'

import { useState, useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { toast } from 'sonner'
import { codeGeneratorConfigApi } from './codeGeneratorConfig.api'

// 配置表单验证模式
const configSchema = z.object({
  // 基本信息配置
  author: z.string().min(1, '作者不能为空'),
  
  // 后端配置
  packageName: z.string().min(1, '包名不能为空').regex(/^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)*$/, '包名格式不正确'),
  entityBase: z.string().min(1, '实体基类不能为空'),
  backendRootDir: z.string().min(1, '后端根目录不能为空'),
  entityPath: z.string().min(1, '实体类路径不能为空'),
  mapperPath: z.string().min(1, 'Mapper路径不能为空'),
  servicePath: z.string().min(1, 'Service路径不能为空'),
  controllerPath: z.string().min(1, 'Controller路径不能为空'),
  
  // 前端配置
  frontendRootDir: z.string().min(1, '前端根目录不能为空'),
})

type ConfigFormData = z.infer<typeof configSchema>

export function CodeGeneratorConfigPage() {
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const form = useForm<ConfigFormData>({
    resolver: zodResolver(configSchema),
    defaultValues: {
      // 基本信息配置
      author: '',
      
      // 后端配置
      packageName: '',
      entityBase: '',
      backendRootDir: '',
      entityPath: '',
      mapperPath: '',
      servicePath: '',
      controllerPath: '',
      
      // 前端配置
      frontendRootDir: '',
    },
  })

  // 加载配置
  const loadConfig = async () => {
    try {
      setLoading(true)
      const response = await codeGeneratorConfigApi.getConfig()
      // API返回的是AxiosResponse，需要取data字段
      form.reset(response.data)
    } catch (error) {
      console.error('加载配置失败:', error)
      toast.error('加载配置失败')
    } finally {
      setLoading(false)
    }
  }

  // 保存配置
  const handleSave = async (data: ConfigFormData) => {
    try {
      setSaving(true)
      await codeGeneratorConfigApi.updateConfig(data)
      toast.success('配置保存成功')
    } catch (error) {
      console.error('保存配置失败:', error)
      toast.error('保存配置失败')
    } finally {
      setSaving(false)
    }
  }

  // 重置为默认配置
  const handleReset = () => {
    form.reset({
      // 基本信息配置
      author: 'ruanzh',
      
      // 后端配置
      packageName: 'com.ruanzh',
      entityBase: 'com.ruanzh.commons.entity.BaseEntity',
      backendRootDir: 'ruan-modules',
      entityPath: 'entity',
      mapperPath: 'dao',
      servicePath: 'service',
      controllerPath: 'controller',
      
      // 前端配置
      frontendRootDir: 'ruan-frontend/src/modules',
    })
    toast.success('已重置为默认配置')
  }

  useEffect(() => {
    loadConfig()
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="text-center">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
          <p className="text-gray-600">加载配置中...</p>
        </div>
      </div>
    )
  }

  return (
    <div className="container mx-auto py-6">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">代码生成器配置</h1>
        <p className="text-gray-600 mt-2">配置代码生成器的基本信息和路径设置</p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>全局配置</CardTitle>
          <CardDescription>
            设置代码生成器的全局配置信息，这些配置将应用于所有生成的代码
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={form.handleSubmit(handleSave)} className="space-y-6">
            {/* 基本信息配置 */}
            <div className="space-y-4">
              <h3 className="text-lg font-medium text-gray-900">基本信息</h3>
              <div className="grid grid-cols-1 gap-4">
                <div className="space-y-2">
                  <Label htmlFor="author">作者</Label>
                  <Input
                    id="author"
                    {...form.register('author')}
                    placeholder="请输入作者名称"
                  />
                  {form.formState.errors.author && (
                    <p className="text-sm text-red-600">{form.formState.errors.author.message}</p>
                  )}
                </div>
              </div>
            </div>

            {/* 后端配置 */}
            <div className="space-y-4">
              <h3 className="text-lg font-medium text-gray-900">后端配置</h3>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="space-y-2">
                  <Label htmlFor="packageName">包名</Label>
                  <Input
                    id="packageName"
                    {...form.register('packageName')}
                    placeholder="com.ruanzh"
                  />
                  {form.formState.errors.packageName && (
                    <p className="text-sm text-red-600">{form.formState.errors.packageName.message}</p>
                  )}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="entityBase">实体基类</Label>
                  <Input
                    id="entityBase"
                    {...form.register('entityBase')}
                    placeholder="com.ruanzh.commons.entity.BaseEntity"
                  />
                  {form.formState.errors.entityBase && (
                    <p className="text-sm text-red-600">{form.formState.errors.entityBase.message}</p>
                  )}
                </div>

                <div className="space-y-2 md:col-span-2">
                  <Label htmlFor="backendRootDir">后端根目录</Label>
                  <Input
                    id="backendRootDir"
                    {...form.register('backendRootDir')}
                    placeholder="ruan-modules"
                  />
                  {form.formState.errors.backendRootDir && (
                    <p className="text-sm text-red-600">{form.formState.errors.backendRootDir.message}</p>
                  )}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="entityPath">实体类路径</Label>
                  <Input
                    id="entityPath"
                    {...form.register('entityPath')}
                    placeholder="entity"
                  />
                  {form.formState.errors.entityPath && (
                    <p className="text-sm text-red-600">{form.formState.errors.entityPath.message}</p>
                  )}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="mapperPath">Mapper路径</Label>
                  <Input
                    id="mapperPath"
                    {...form.register('mapperPath')}
                    placeholder="dao"
                  />
                  {form.formState.errors.mapperPath && (
                    <p className="text-sm text-red-600">{form.formState.errors.mapperPath.message}</p>
                  )}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="servicePath">Service路径</Label>
                  <Input
                    id="servicePath"
                    {...form.register('servicePath')}
                    placeholder="service"
                  />
                  {form.formState.errors.servicePath && (
                    <p className="text-sm text-red-600">{form.formState.errors.servicePath.message}</p>
                  )}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="controllerPath">Controller路径</Label>
                  <Input
                    id="controllerPath"
                    {...form.register('controllerPath')}
                    placeholder="controller"
                  />
                  {form.formState.errors.controllerPath && (
                    <p className="text-sm text-red-600">{form.formState.errors.controllerPath.message}</p>
                  )}
                </div>
              </div>
            </div>

            {/* 前端配置 */}
            <div className="space-y-4">
              <h3 className="text-lg font-medium text-gray-900">前端配置</h3>
              <div className="grid grid-cols-1 gap-4">
                <div className="space-y-2">
                  <Label htmlFor="frontendRootDir">前端根目录</Label>
                  <Input
                    id="frontendRootDir"
                    {...form.register('frontendRootDir')}
                    placeholder="ruan-frontend/src/modules"
                  />
                  {form.formState.errors.frontendRootDir && (
                    <p className="text-sm text-red-600">{form.formState.errors.frontendRootDir.message}</p>
                  )}
                </div>
              </div>
            </div>

            {/* 操作按钮 */}
            <div className="flex justify-between pt-6 border-t">
              <Button
                type="button"
                variant="outline"
                onClick={handleReset}
                disabled={saving}
              >
                重置默认
              </Button>
              <Button
                type="submit"
                disabled={saving}
              >
                {saving ? '保存中...' : '保存配置'}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}