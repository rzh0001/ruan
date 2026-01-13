'use client'

import { useState, useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { Separator } from '@/components/ui/separator'
import { toast } from 'sonner'
import { TextField, CheckboxField } from '@/modules/commons/components/FormField'
import { codeGeneratorConfigApi } from './codeGeneratorConfig.api'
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
  
  // 代码生成选项 - 使用数字类型以兼容CheckboxField（1表示true，0表示false）
  genEntity: z.number(),
  genController: z.number(),
  genService: z.number(),
  genMapper: z.number(),
  genDto: z.number(),
  genFrontend: z.number(),
})

type ConfigFormData = z.infer<typeof configSchema>

// 用于代码生成的配置类型（布尔类型的生成选项）
export type CodeGenerationConfig = Omit<ConfigFormData, 'genEntity' | 'genController' | 'genService' | 'genMapper' | 'genDto' | 'genFrontend'> & {
  genEntity: boolean
  genController: boolean
  genService: boolean
  genMapper: boolean
  genDto: boolean
  genFrontend: boolean
}

interface CodeGeneratorConfigPanelProps {
  tableConfig?: DevTableConfig
  tableConfigId?: number
  onGenerate?: (config: CodeGenerationConfig) => void
}

export function CodeGeneratorConfigPanel({
  tableConfig,
  tableConfigId,
  onGenerate
}: CodeGeneratorConfigPanelProps) {
  const [loading, setLoading] = useState(false)
  const [generating, setGenerating] = useState(false)
  const [saving, setSaving] = useState(false)
  const [downloading, setDownloading] = useState(false)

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
      genEntity: 1,
      genController: 1,
      genService: 1,
      genMapper: 1,
      genDto: 1,
      genFrontend: 1,
    },
  })

  // 加载配置
  const loadConfig = async () => {
    try {
      setLoading(true)
      console.log('开始加载代码生成器配置...')
      const response = await codeGeneratorConfigApi.getConfig()
      console.log('API返回的配置数据:', response.data)
      
      // 直接使用API返回的数据，字段名已经保持一致，不提供默认值
      const configData = {
        // 基本信息配置
        author: response.data.author || '',
        
        // 后端配置 - 使用数据库字段名，不提供默认值
        packageName: response.data.packageName || '',
        entityBase: response.data.entityBase || '',
        backendRootDir: response.data.backendRootDir || '',
        entityPath: response.data.entityPath || '',
        mapperPath: response.data.mapperPath || '',
        servicePath: response.data.servicePath || '',
        controllerPath: response.data.controllerPath || '',
        
        // 前端配置 - 使用数据库字段名，不提供默认值
        frontendRootDir: response.data.frontendRootDir || '',
        
        // 代码生成选项：默认全选，不从后端获取
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        genFrontend: 1,
      }
      
      console.log('处理后的配置数据:', configData)
      form.reset(configData)
      console.log('配置加载完成')
    } catch (error) {
      console.error('加载配置失败:', error)
      toast.error('加载配置失败')
      
      // 如果加载失败，使用空配置
      console.log('使用空配置')
      form.reset({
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
        
        // 代码生成选项：默认全选
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        genFrontend: 1,
      })
    } finally {
      setLoading(false)
    }
  }

  // 保存配置
  const handleSaveConfig = async (data: ConfigFormData) => {
    try {
      setSaving(true)
      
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
      
      await codeGeneratorConfigApi.updateConfig(configForSave)
      toast.success('配置保存成功')
    } catch (error) {
      console.error('保存配置失败:', error)
      toast.error('保存配置失败')
    } finally {
      setSaving(false)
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
      
      // 将数字类型的代码生成选项转换为布尔类型
      const configForGeneration = {
        ...data,
        genEntity: data.genEntity === 1,
        genController: data.genController === 1,
        genService: data.genService === 1,
        genMapper: data.genMapper === 1,
        genDto: data.genDto === 1,
        genFrontend: data.genFrontend === 1,
      }
      
      if (!tableConfigId) {
        toast.error('缺少表配置ID，无法下载代码')
        return
      }
      
      console.log('开始下载代码，配置ID:', tableConfigId)
      console.log('生成选项:', configForGeneration)
      
      // 调用下载API
      const response = await generationApi.downloadCode(tableConfigId, {
        ...configForGeneration,
        overwrite: false, // 下载时不需要覆盖文件
      })
      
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
      
      // 将数字类型的代码生成选项转换为布尔类型
      const configForGeneration = {
        ...data,
        genEntity: data.genEntity === 1,
        genController: data.genController === 1,
        genService: data.genService === 1,
        genMapper: data.genMapper === 1,
        genDto: data.genDto === 1,
        genFrontend: data.genFrontend === 1,
      }
      
      if (onGenerate) {
        await onGenerate(configForGeneration)
      } else if (tableConfigId) {
        // 默认生成逻辑：直接调用API
        const options = {
          ...configForGeneration,
          overwrite: false, // 默认不覆盖
        }
        const result = await generationApi.generateCode(tableConfigId, options)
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
      setSaving(true)
      console.log('调用后端重置默认配置接口...')
      const response = await codeGeneratorConfigApi.resetToDefault()
      console.log('重置默认配置成功:', response.data)
      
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
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        genFrontend: 1,
      }
      
      form.reset(configData)
      toast.success('已重置为默认配置')
    } catch (error) {
      console.error('重置默认配置失败:', error)
      toast.error('重置默认配置失败')
    } finally {
      setSaving(false)
    }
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
    <div className="space-y-4">

      <Form {...form}>
        <form onSubmit={form.handleSubmit(handleGenerate)} className="space-y-4">
          {/* 代码生成选项 */}
          <div className="space-y-2">
            <h3 className="text-base font-medium text-gray-900">代码生成选项</h3>
            <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-3">
              <CheckboxField
                control={form.control}
                name="genEntity"
                label="实体类"
              />
              
              <CheckboxField
                control={form.control}
                name="genController"
                label="控制器"
              />
              
              <CheckboxField
                control={form.control}
                name="genService"
                label="服务层"
              />
              
              <CheckboxField
                control={form.control}
                name="genMapper"
                label="Mapper"
              />
              
              <CheckboxField
                control={form.control}
                name="genDto"
                label="DTO"
              />
              
              <CheckboxField
                control={form.control}
                name="genFrontend"
                label="前端代码"
              />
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
                disabled={generating || saving || downloading}
              >
                重置默认
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => handleSaveConfig(form.getValues())}
                disabled={generating || saving || downloading}
              >
                {saving ? '保存中...' : '保存配置'}
              </Button>
            </div>
            
            <div className="flex gap-3">
              <Button
                type="button"
                variant="outline"
                onClick={() => handleDownload(form.getValues())}
                disabled={generating || saving || downloading}
                className="min-w-24"
              >
                {downloading ? '下载中...' : '下载代码'}
              </Button>
              
              <Button
                type="submit"
                disabled={generating || saving || downloading}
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