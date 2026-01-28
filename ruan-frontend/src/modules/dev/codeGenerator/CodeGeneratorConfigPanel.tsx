'use client'

import React, { useState, useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Separator } from '@/components/ui/separator'
import { toast } from 'sonner'
import { TextField, CheckboxField } from '@/components/form'
import { useCodeGeneratorConfig, useUpdateCodeGeneratorConfig, useResetCodeGeneratorConfig } from './codeGeneratorConfig.hooks'
import { generationApi } from './generation.api'
import type { DevTableConfig } from '@/modules/dev/tableConfig/tableConfig.types'

// 配置表单验证模式
const configSchema = z.object({
  // 基本信息配置
  author: z.string().min(1, '作者不能为空'),
  
  // 后端配置（字段名与数据库保持一致）
  packageName: z.string().min(1, '包名不能为空').regex(/^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)*$/, '包名格式不正确'),
  entityBase: z.string().min(1, '实体基类不能为空'),
  backendRootDir: z.string().min(1, '后端根目录不能为空'),
  entityPath: z.string().min(1, '实体类路径不能为空'),
  mapperPath: z.string().min(1, 'Mapper路径不能为空'),
  servicePath: z.string().min(1, 'Service路径不能为空'),
  controllerPath: z.string().min(1, 'Controller路径不能为空'),
  
  // 前端配置（字段名与数据库保持一致）
  frontendRootDir: z.string().min(1, '前端根目录不能为空'),
  
  // 后端代码生成选项 - 使用数字类型以兼容CheckboxField（1表示true，0表示false）
  genBackend: z.number(),
  genEntity: z.number(),
  genController: z.number(),
  genService: z.number(),
  genMapper: z.number(),
  genDto: z.number(),
  
  // 前端代码生成选项
  genFrontend: z.number(),
  genFrontendApi: z.number(),
  genFrontendTypes: z.number(),
  genFrontendForm: z.number(),
  genFrontendPages: z.number(),
  genFrontendHooks: z.number(),
})

type ConfigFormData = z.infer<typeof configSchema>

// 用于代码生成的配置类型（布尔类型的生成选项，不包含前端UI控制的总开关）
export type CodeGenerationConfig = Omit<ConfigFormData, 'genBackend' | 'genFrontend' | 'genEntity' | 'genController' | 'genService' | 'genMapper' | 'genDto' | 'genFrontendApi' | 'genFrontendTypes' | 'genFrontendForm' | 'genFrontendPages' | 'genFrontendHooks'> & {
  genEntity: boolean
  genController: boolean
  genService: boolean
  genMapper: boolean
  genDto: boolean
  genFrontendApi: boolean
  genFrontendTypes: boolean
  genFrontendForm: boolean
  genFrontendPages: boolean
  genFrontendHooks: boolean
}

interface CodeGeneratorConfigPanelProps {
  tableConfig?: DevTableConfig
  tableConfigId?: number
  onGenerate?: (config: CodeGenerationConfig) => void
  /** 是否激活，用于控制数据请求 */
  isActive?: boolean
}

export function CodeGeneratorConfigPanel({
  tableConfig,
  tableConfigId,
  onGenerate,
  isActive = true
}: CodeGeneratorConfigPanelProps) {
  const [generating, setGenerating] = useState(false)
  const [downloading, setDownloading] = useState(false)

  // 使用React Query hooks
  const { data: configData, isLoading: configLoading } = useCodeGeneratorConfig({
    enabled: isActive
  })
  const updateConfigMutation = useUpdateCodeGeneratorConfig()
  const resetConfigMutation = useResetCodeGeneratorConfig()

  const form = useForm<ConfigFormData>({
    resolver: zodResolver(configSchema),
    defaultValues: {
      // 基本信息配置
      author: '',
      
      // 后端配置（字段名与数据库保持一致）
      packageName: '',
      entityBase: '',
      backendRootDir: '',
      entityPath: '',
      mapperPath: '',
      servicePath: '',
      controllerPath: '',
      
      // 前端配置（字段名与数据库保持一致）
      frontendRootDir: '',
      
      // 代码生成选项 - 默认全部启用
      genBackend: 1,
      genEntity: 1,
      genController: 1,
      genService: 1,
      genMapper: 1,
      genDto: 1,
      genFrontend: 1,
      genFrontendApi: 1,
      genFrontendTypes: 1,
      genFrontendForm: 1,
      genFrontendPages: 1,
      genFrontendHooks: 1,
    },
  })

  // 当配置数据加载完成时，更新表单
  useEffect(() => {
    if (configData) {
      const formData = {
        // 基本信息配置
        author: configData.author || '',
        
        // 后端配置 - 使用数据库字段名
        packageName: configData.packageName || '',
        entityBase: configData.entityBase || '',
        backendRootDir: configData.backendRootDir || '',
        entityPath: configData.entityPath || '',
        mapperPath: configData.mapperPath || '',
        servicePath: configData.servicePath || '',
        controllerPath: configData.controllerPath || '',
        
        // 前端配置 - 使用数据库字段名
        frontendRootDir: configData.frontendRootDir || '',
        
        // 代码生成选项：默认全选
        genBackend: 1,
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        genFrontend: 1,
        genFrontendApi: 1,
        genFrontendTypes: 1,
        genFrontendForm: 1,
        genFrontendPages: 1,
        genFrontendHooks: 1,
      }
      
      form.reset(formData)
    }
  }, [configData, form])

  // 监听后端总开关变化
  const watchGenBackend = form.watch('genBackend')
  useEffect(() => {
    if (watchGenBackend === 0) {
      // 后端总开关关闭时，关闭所有后端选项
      form.setValue('genEntity', 0)
      form.setValue('genController', 0)
      form.setValue('genService', 0)
      form.setValue('genMapper', 0)
      form.setValue('genDto', 0)
    }
  }, [watchGenBackend, form])

  // 监听前端总开关变化
  const watchGenFrontend = form.watch('genFrontend')
  useEffect(() => {
    if (watchGenFrontend === 0) {
      // 前端总开关关闭时，关闭所有前端选项
      form.setValue('genFrontendApi', 0)
      form.setValue('genFrontendTypes', 0)
      form.setValue('genFrontendForm', 0)
      form.setValue('genFrontendPages', 0)
      form.setValue('genFrontendHooks', 0)
    }
  }, [watchGenFrontend, form])

  // 保存配置
  const handleSaveConfig = async (data: ConfigFormData) => {
    try {
      // 只保存配置字段，不保存生成选项
      const configForSave = {
        author: data.author,
        packageName: data.packageName,
        entityBase: data.entityBase,
        backendRootDir: data.backendRootDir,
        entityPath: data.entityPath,
        mapperPath: data.mapperPath,
        servicePath: data.servicePath,
        controllerPath: data.controllerPath,
        frontendRootDir: data.frontendRootDir,
      }
      
      await updateConfigMutation.mutateAsync(configForSave)
    } catch (error) {
      // 错误已在mutation中处理
      console.error('保存配置失败:', error)
    }
  }

  // 测试下载代码（无需认证）
  const handleTestDownload = async () => {
    try {
      setDownloading(true)
      
      if (!tableConfigId) {
        toast.error('缺少表配置ID，无法下载代码')
        return
      }
      
      console.log('开始测试下载代码，配置ID:', tableConfigId)
      
      // 直接调用无需认证的测试接口
      const response = await fetch(`/api/dev/code-generation/download/${tableConfigId}/test`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
      })
      
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`)
      }
      
      // 获取响应的Blob数据
      const blob = await response.blob()
      
      // 创建下载链接
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      
      // 使用表名作为文件名
      const tableName = tableConfig?.tableName || 'generated-code'
      link.download = `${tableName}-test-code.zip`
      
      // 触发下载
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
      
      toast.success('测试代码下载成功！')
    } catch (error: unknown) {
      console.error('测试下载代码失败:', error)
      const errorMessage = error instanceof Error ? error.message : '未知错误'
      toast.error(`测试下载失败: ${errorMessage}`)
    } finally {
      setDownloading(false)
    }
  }

  // 下载代码
  const handleDownload = async (data: ConfigFormData) => {
    try {
      setDownloading(true)
      
      // 将数字类型的代码生成选项转换为布尔类型，排除总开关字段
      const { genBackend, genFrontend, ...restData } = data
      const configForGeneration = {
        ...restData,
        genEntity: data.genEntity === 1,
        genController: data.genController === 1,
        genService: data.genService === 1,
        genMapper: data.genMapper === 1,
        genDto: data.genDto === 1,
        genFrontendApi: data.genFrontendApi === 1,
        genFrontendTypes: data.genFrontendTypes === 1,
        genFrontendForm: data.genFrontendForm === 1,
        genFrontendPages: data.genFrontendPages === 1,
        genFrontendHooks: data.genFrontendHooks === 1,
      }
      
      if (!tableConfigId) {
        toast.error('缺少表配置ID，无法下载代码')
        return
      }
      
      console.log('开始下载代码，配置ID:', tableConfigId)
      console.log('生成选项:', configForGeneration)
      
      // 调用下载API
      const response = await generationApi.downloadCode(tableConfigId, configForGeneration)
      
      console.log('下载响应:', response)
      
      // 检查响应数据类型
      if (!response.data || !(response.data instanceof Blob)) {
        console.error('响应数据不是Blob类型:', response.data)
        toast.error('下载失败：响应数据格式错误')
        return
      }
      
      // 创建下载链接
      const blob = new Blob([response.data], { type: 'application/zip' })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      
      // 使用表名作为文件名
      const tableName = tableConfig?.tableName || 'generated-code'
      link.download = `${tableName}-code.zip`
      
      // 触发下载
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
      
      toast.success('代码下载成功！')
    } catch (error: unknown) {
      console.error('下载代码失败:', error)
      
      // 类型安全的错误处理
      interface ApiError {
        status?: number
        code?: number
        message?: string
        response?: { data?: unknown }
      }
      
      const apiError = error as ApiError
      
      console.error('错误详情:', {
        message: apiError.message || (error instanceof Error ? error.message : '未知错误'),
        status: apiError.status,
        code: apiError.code,
        response: apiError.response?.data
      })
      
      // 根据错误类型显示不同的提示
      if (apiError.status === 401) {
        toast.error('请先登录后再下载代码')
      } else if (apiError.status === 403) {
        toast.error('没有权限下载代码')
      } else if (apiError.status === 404) {
        toast.error('下载接口不存在')
      } else {
        const errorMessage = apiError.message || (error instanceof Error ? error.message : '未知错误')
        toast.error(`下载代码失败: ${errorMessage}`)
      }
    } finally {
      setDownloading(false)
    }
  }

  // 生成代码
  const handleGenerate = async (data: ConfigFormData) => {
    try {
      setGenerating(true)
      
      // 将数字类型的代码生成选项转换为布尔类型，排除总开关字段
      const { genBackend, genFrontend, ...restData } = data
      const configForGeneration = {
        ...restData,
        genEntity: data.genEntity === 1,
        genController: data.genController === 1,
        genService: data.genService === 1,
        genMapper: data.genMapper === 1,
        genDto: data.genDto === 1,
        genFrontendApi: data.genFrontendApi === 1,
        genFrontendTypes: data.genFrontendTypes === 1,
        genFrontendForm: data.genFrontendForm === 1,
        genFrontendPages: data.genFrontendPages === 1,
        genFrontendHooks: data.genFrontendHooks === 1,
      }
      
      if (onGenerate) {
        await onGenerate(configForGeneration)
      } else if (tableConfigId) {
        // 默认生成逻辑：直接调用API，不传overwrite参数，由后端控制
        const result = await generationApi.generateCode(tableConfigId, configForGeneration)
        if (result.data.success) {
          toast.success('代码生成成功！')
        } else {
          toast.error('代码生成失败：' + result.data.message)
        }
      } else {
        toast.error('缺少表配置ID，无法生成代码')
      }
    } catch (error) {
      console.error('生成代码失败:', error)
      toast.error('生成代码失败')
    } finally {
      setGenerating(false)
    }
  }

  // 重置为默认配置
  const handleReset = async () => {
    try {
      const response = await resetConfigMutation.mutateAsync()
      
      // 使用后端返回的默认配置更新表单
      const configData = {
        // 基本信息配置
        author: response.data.author || '',
        
        // 后端配置 - 使用数据库字段名
        packageName: response.data.packageName || '',
        entityBase: response.data.entityBase || '',
        backendRootDir: response.data.backendRootDir || '',
        entityPath: response.data.entityPath || '',
        mapperPath: response.data.mapperPath || '',
        servicePath: response.data.servicePath || '',
        controllerPath: response.data.controllerPath || '',
        
        // 前端配置 - 使用数据库字段名
        frontendRootDir: response.data.frontendRootDir || '',
        
        // 代码生成选项：默认全选
        genBackend: 1,
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        genFrontend: 1,
        genFrontendApi: 1,
        genFrontendTypes: 1,
        genFrontendForm: 1,
        genFrontendPages: 1,
        genFrontendHooks: 1,
      }
      
      form.reset(configData)
    } catch (error) {
      // 错误已在mutation中处理
      console.error('重置默认配置失败:', error)
    }
  }

  useEffect(() => {
    // 使用React Query hook自动加载配置，无需手动调用
  }, [])

  if (configLoading) {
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
    <div className="space-y-4">

      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleGenerate)} className="space-y-4">
          {/* 代码生成选项 */}
          <div className="space-y-4">
            {/* 后端代码生成选项 */}
            <div className="space-y-4">
              <div className="flex items-center gap-4 pb-2 border-b">
                <h4 className="text-md font-medium text-gray-700">后端代码</h4>
                <CheckboxField
                  control={form.control}
                  name="genBackend"
                  label="总开关"
                />
              </div>
              <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4 pl-4">
                <CheckboxField
                  control={form.control}
                  name="genEntity"
                  label="实体类"
                  disabled={form.watch('genBackend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genController"
                  label="控制器"
                  disabled={form.watch('genBackend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genService"
                  label="服务层"
                  disabled={form.watch('genBackend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genMapper"
                  label="Mapper"
                  disabled={form.watch('genBackend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genDto"
                  label="DTO"
                  disabled={form.watch('genBackend') === 0}
                />
              </div>
            </div>

            {/* 前端代码生成选项 */}
            <div className="space-y-4">
              <div className="flex items-center gap-4 pb-2 border-b">
                <h4 className="text-md font-medium text-gray-700">前端代码</h4>
                <CheckboxField
                  control={form.control}
                  name="genFrontend"
                  label="总开关"
                />
              </div>
              <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4 pl-4">
                <CheckboxField
                  control={form.control}
                  name="genFrontendApi"
                  label="API服务层"
                  disabled={form.watch('genFrontend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genFrontendTypes"
                  label="类型定义"
                  disabled={form.watch('genFrontend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genFrontendForm"
                  label="表单组件"
                  disabled={form.watch('genFrontend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genFrontendPages"
                  label="页面组件"
                  disabled={form.watch('genFrontend') === 0}
                />
                
                <CheckboxField
                  control={form.control}
                  name="genFrontendHooks"
                  label="Hooks"
                  disabled={form.watch('genFrontend') === 0}
                />
              </div>
            </div>
          </div>

          <Separator />

          {/* 基本信息配置 */}
          <div className="space-y-2">
            <h3 className="text-base font-medium text-gray-900">基本信息</h3>
            <div className="grid grid-cols-2 gap-4">
              <TextField
                control={form.control}
                name="author"
                label="作者"
                required
                placeholder="请输入作者名称"
              />
            </div>
          </div>

          <Separator />

          {/* 后端配置 */}
          <div className="space-y-2">
            <h3 className="text-base font-medium text-gray-900">后端配置</h3>
            <div className="grid grid-cols-2 gap-4">
              <TextField
                control={form.control}
                name="packageName"
                label="包名"
                required
                placeholder="com.ruanzh"
              />

              <TextField
                control={form.control}
                name="entityBase"
                label="实体基类"
                required
                placeholder="com.ruanzh.commons.entity.BaseEntity"
              />

              <TextField
                control={form.control}
                name="backendRootDir"
                label="后端根目录"
                required
                placeholder="ruan-modules"
              />

              <TextField
                control={form.control}
                name="entityPath"
                label="实体类路径"
                required
                placeholder="entity"
              />

              <TextField
                control={form.control}
                name="mapperPath"
                label="Mapper路径"
                required
                placeholder="dao"
              />

              <TextField
                control={form.control}
                name="servicePath"
                label="Service路径"
                required
                placeholder="service"
              />

              <TextField
                control={form.control}
                name="controllerPath"
                label="Controller路径"
                required
                placeholder="controller"
              />
            </div>
          </div>

          <Separator />

          {/* 前端配置 */}
          <div className="space-y-2">
            <h3 className="text-base font-medium text-gray-900">前端配置</h3>
            <div className="grid grid-cols-2 gap-4">
              <TextField
                control={form.control}
                name="frontendRootDir"
                label="前端根目录"
                required
                placeholder="ruan-frontend/src/modules"
              />
            </div>
          </div>

          <Separator />

          {/* 操作按钮 */}
          <div className="flex justify-between pt-3">
            <div className="flex gap-3">
              <Button
                type="button"
                variant="outline"
                onClick={handleReset}
                disabled={generating || updateConfigMutation.isPending || downloading}
              >
                {resetConfigMutation.isPending ? '重置中...' : '重置默认'}
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => handleSaveConfig(form.getValues())}
                disabled={generating || updateConfigMutation.isPending || downloading}
              >
                {updateConfigMutation.isPending ? '保存中...' : '保存配置'}
              </Button>
            </div>
            
            <div className="flex gap-3">
              <Button
                type="button"
                variant="outline"
                onClick={() => handleDownload(form.getValues())}
                disabled={generating || updateConfigMutation.isPending || downloading}
                className="min-w-24"
              >
                {downloading ? '下载中...' : '下载代码'}
              </Button>
              
              <Button
                type="submit"
                disabled={generating || updateConfigMutation.isPending || downloading}
                className="min-w-24"
              >
                {generating ? '生成中...' : '生成代码'}
              </Button>
            </div>
          </div>
        </form>
      </Form>
    </div>
  )
}