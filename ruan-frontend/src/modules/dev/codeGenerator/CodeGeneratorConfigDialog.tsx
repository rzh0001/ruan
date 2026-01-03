'use client'

import { useState, useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Checkbox } from '@/components/ui/checkbox'
import { toast } from 'sonner'
import { codeGeneratorConfigApi } from './codeGeneratorConfig.api'
import type { DevTableConfig } from '@/modules/dev/tableConfig/tableConfig.types'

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
  
  // 代码生成选项
  genEntity: z.boolean(),
  genController: z.boolean(),
  genService: z.boolean(),
  genMapper: z.boolean(),
  genDto: z.boolean(),
  genVo: z.boolean(),
  genFrontend: z.boolean(),
})

type ConfigFormData = z.infer<typeof configSchema>

interface CodeGeneratorConfigDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  tableConfig?: DevTableConfig
  onGenerate?: (config: ConfigFormData) => void
}

export function CodeGeneratorConfigDialog({
  open,
  onOpenChange,
  tableConfig,
  onGenerate
}: CodeGeneratorConfigDialogProps) {
  const [loading, setLoading] = useState(false)
  const [generating, setGenerating] = useState(false)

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
      
      // 代码生成选项
      genEntity: true,
      genController: true,
      genService: true,
      genMapper: true,
      genDto: true,
      genVo: true,
      genFrontend: true,
    },
  })

  // 加载配置
  const loadConfig = async () => {
    try {
      setLoading(true)
      const response = await codeGeneratorConfigApi.getConfig()
      // 合并配置数据和代码生成选项
      const configData = {
        ...response.data,
        // 如果有表配置，使用表配置中的生成选项
        genEntity: tableConfig?.genEntity === 1 || true,
        genController: tableConfig?.genController === 1 || true,
        genService: tableConfig?.genService === 1 || true,
        genMapper: tableConfig?.genMapper === 1 || true,
        genDto: tableConfig?.genDto === 1 || true,
        genVo: tableConfig?.genVo === 1 || true,
        genFrontend: tableConfig?.genFrontend === 1 || true,
      }
      form.reset(configData)
    } catch (error) {
      console.error('加载配置失败:', error)
      toast.error('加载配置失败')
    } finally {
      setLoading(false)
    }
  }

  // 生成代码
  const handleGenerate = async (data: ConfigFormData) => {
    try {
      setGenerating(true)
      
      if (onGenerate) {
        await onGenerate(data)
      } else {
        // 默认生成逻辑
        toast.success('代码生成成功')
      }
      
      onOpenChange(false)
    } catch (error) {
      console.error('生成代码失败:', error)
      toast.error('生成代码失败')
    } finally {
      setGenerating(false)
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
      
      // 代码生成选项
      genEntity: true,
      genController: true,
      genService: true,
      genMapper: true,
      genDto: true,
      genVo: true,
      genFrontend: true,
    })
    toast.success('已重置为默认配置')
  }

  useEffect(() => {
    if (open) {
      loadConfig()
    }
  }, [open]) // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>
            代码生成配置
            {tableConfig && (
              <span className="text-sm font-normal text-gray-600 ml-2">
                - {tableConfig.tableName}
              </span>
            )}
          </DialogTitle>
        </DialogHeader>

        {loading ? (
          <div className="flex items-center justify-center h-64">
            <div className="text-center">
              <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
              <p className="text-gray-600">加载配置中...</p>
            </div>
          </div>
        ) : (
          <form onSubmit={form.handleSubmit(handleGenerate)} className="space-y-6">
            {/* 代码生成选项 */}
            <div className="space-y-4">
              <h3 className="text-lg font-medium text-gray-900">代码生成选项</h3>
              <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-4">
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genEntity"
                    checked={form.watch('genEntity')}
                    onCheckedChange={(checked) => form.setValue('genEntity', !!checked)}
                  />
                  <Label htmlFor="genEntity" className="text-sm">实体类</Label>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genController"
                    checked={form.watch('genController')}
                    onCheckedChange={(checked) => form.setValue('genController', !!checked)}
                  />
                  <Label htmlFor="genController" className="text-sm">控制器</Label>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genService"
                    checked={form.watch('genService')}
                    onCheckedChange={(checked) => form.setValue('genService', !!checked)}
                  />
                  <Label htmlFor="genService" className="text-sm">服务层</Label>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genMapper"
                    checked={form.watch('genMapper')}
                    onCheckedChange={(checked) => form.setValue('genMapper', !!checked)}
                  />
                  <Label htmlFor="genMapper" className="text-sm">Mapper</Label>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genDto"
                    checked={form.watch('genDto')}
                    onCheckedChange={(checked) => form.setValue('genDto', !!checked)}
                  />
                  <Label htmlFor="genDto" className="text-sm">DTO</Label>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genVo"
                    checked={form.watch('genVo')}
                    onCheckedChange={(checked) => form.setValue('genVo', !!checked)}
                  />
                  <Label htmlFor="genVo" className="text-sm">VO</Label>
                </div>
                
                <div className="flex items-center space-x-2">
                  <Checkbox
                    id="genFrontend"
                    checked={form.watch('genFrontend')}
                    onCheckedChange={(checked) => form.setValue('genFrontend', !!checked)}
                  />
                  <Label htmlFor="genFrontend" className="text-sm">前端代码</Label>
                </div>
              </div>
            </div>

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
                disabled={generating}
              >
                重置默认
              </Button>
              
              <div className="flex gap-2">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => onOpenChange(false)}
                  disabled={generating}
                >
                  取消
                </Button>
                <Button
                  type="submit"
                  disabled={generating}
                >
                  {generating ? '生成中...' : '生成代码'}
                </Button>
              </div>
            </div>
          </form>
        )}
      </DialogContent>
    </Dialog>
  )
}