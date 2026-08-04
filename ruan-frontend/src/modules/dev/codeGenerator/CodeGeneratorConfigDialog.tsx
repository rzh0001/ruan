'use client'

import { useState, useEffect, useRef } from 'react'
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
import { Form } from '@/components/ui/form'
import { toast } from 'sonner'
import { TextField, CheckboxField } from '@/components/form'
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

// 用于代码生成的配置类型（布尔类型的生成选项）
export type CodeGenerationConfig = Omit<ConfigFormData, 
  'genBackend' | 'genEntity' | 'genController' | 'genService' | 'genMapper' | 'genDto' | 
  'genFrontend' | 'genFrontendApi' | 'genFrontendTypes' | 'genFrontendForm' | 'genFrontendPages' | 'genFrontendHooks'
> & {
  genBackend: boolean
  genEntity: boolean
  genController: boolean
  genService: boolean
  genMapper: boolean
  genDto: boolean
  genFrontend: boolean
  genFrontendApi: boolean
  genFrontendTypes: boolean
  genFrontendForm: boolean
  genFrontendPages: boolean
  genFrontendHooks: boolean
}

interface CodeGeneratorConfigDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  tableConfig?: DevTableConfig
  tableConfigId?: string
  onGenerate?: (config: CodeGenerationConfig) => void
}

export function CodeGeneratorConfigDialog({
  open,
  onOpenChange,
  tableConfig,
  tableConfigId,
  onGenerate
}: CodeGeneratorConfigDialogProps) {
  const [loading, setLoading] = useState(false)
  const [generating, setGenerating] = useState(false)
  const [saving, setSaving] = useState(false)
  const isUserAction = useRef(false)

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
      
      // 后端代码生成选项 - 默认全部启用
      genBackend: 1,
      genEntity: 1,
      genController: 1,
      genService: 1,
      genMapper: 1,
      genDto: 1,
      
      // 前端代码生成选项 - 默认全部启用
      genFrontend: 1, // 前端代码默认也生成
      genFrontendApi: 1,
      genFrontendTypes: 1,
      genFrontendForm: 1,
      genFrontendPages: 1,
      genFrontendHooks: 1,
    },
  })

  // 监听后端总开关变化
  const watchGenBackend = form.watch('genBackend')
  
  useEffect(() => {
    // 只有在用户操作时才触发联动
    if (!isUserAction.current) {
      return
    }
    
    if (watchGenBackend === 1) {
      // 后端总开关开启时，开启所有后端选项
      form.setValue('genEntity', 1)
      form.setValue('genController', 1)
      form.setValue('genService', 1)
      form.setValue('genMapper', 1)
      form.setValue('genDto', 1)
    } else if (watchGenBackend === 0) {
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
    // 只有在用户操作时才触发联动
    if (!isUserAction.current) {
      return
    }
    
    if (watchGenFrontend === 1) {
      // 前端总开关开启时，开启所有前端选项
      form.setValue('genFrontendApi', 1)
      form.setValue('genFrontendTypes', 1)
      form.setValue('genFrontendForm', 1)
      form.setValue('genFrontendPages', 1)
      form.setValue('genFrontendHooks', 1)
    } else if (watchGenFrontend === 0) {
      // 前端总开关关闭时，关闭所有前端选项
      form.setValue('genFrontendApi', 0)
      form.setValue('genFrontendTypes', 0)
      form.setValue('genFrontendForm', 0)
      form.setValue('genFrontendPages', 0)
      form.setValue('genFrontendHooks', 0)
    }
  }, [watchGenFrontend, form])

  // 当对话框打开时，重置用户操作标志
  useEffect(() => {
    if (open) {
      isUserAction.current = false
      loadConfig().finally(() => {
        // 配置加载完成后，开始监听用户操作
        setTimeout(() => {
          isUserAction.current = true
        }, 100)
      })
    }
  }, [open]) // eslint-disable-line react-hooks/exhaustive-deps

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
        
        // 后端代码生成选项：默认全选，不从后端获取
        genBackend: 1,
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        
        // 前端代码生成选项：默认全选，不从后端获取
        genFrontend: 1, // 前端代码默认也生成
        genFrontendApi: 1,
        genFrontendTypes: 1,
        genFrontendForm: 1,
        genFrontendPages: 1,
        genFrontendHooks: 1,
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
        
        // 后端代码生成选项：默认全选
        genBackend: 1,
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        
        // 前端代码生成选项：默认全选
        genFrontend: 1, // 前端代码默认也生成
        genFrontendApi: 1,
        genFrontendTypes: 1,
        genFrontendForm: 1,
        genFrontendPages: 1,
        genFrontendHooks: 1,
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

  // 生成代码
  const handleGenerate = async (data: ConfigFormData) => {
    try {
      setGenerating(true)
      
      // 将数字类型的代码生成选项转换为布尔类型
      const configForGeneration = {
        ...data,
        genBackend: data.genBackend === 1,
        genEntity: data.genEntity === 1,
        genController: data.genController === 1,
        genService: data.genService === 1,
        genMapper: data.genMapper === 1,
        genDto: data.genDto === 1,
        genFrontend: data.genFrontend === 1,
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
      
      onOpenChange(false)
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
        
        // 后端代码生成选项：默认全选
        genBackend: 1,
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        
        // 前端代码生成选项：默认全选
        genFrontend: 1, // 前端代码默认也生成
        genFrontendApi: 1,
        genFrontendTypes: 1,
        genFrontendForm: 1,
        genFrontendPages: 1,
        genFrontendHooks: 1,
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



  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent width="70%" className="max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>
            代码生成配置
            {tableConfig && (
              <span className="text-sm font-normal text-muted-foreground ml-2">
                - {tableConfig.tableName}
              </span>
            )}
          </DialogTitle>
        </DialogHeader>

        {loading ? (
          <div className="flex items-center justify-center h-64">
            <div className="text-center">
              <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
              <p className="text-muted-foreground">加载配置中...</p>
            </div>
          </div>
        ) : (
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleGenerate)} className="space-y-8">
              {/* 代码生成选项 */}
              <div className="space-y-6">
                <h3 className="text-lg font-medium text-foreground">代码生成选项</h3>
                
                {/* 后端代码生成选项 */}
                <div className="space-y-4">
                  <div className="flex items-center gap-4 pb-2 border-b">
                    <h4 className="text-md font-medium text-muted-foreground">后端代码</h4>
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
                  </div>
                </div>

                {/* 前端代码生成选项 */}
                <div className="space-y-4">
                  <div className="flex items-center gap-4 pb-2 border-b">
                    <h4 className="text-md font-medium text-muted-foreground">前端代码</h4>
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
                    />
                    
                    <CheckboxField
                      control={form.control}
                      name="genFrontendTypes"
                      label="类型定义"
                    />
                    
                    <CheckboxField
                      control={form.control}
                      name="genFrontendForm"
                      label="表单组件"
                    />
                    
                    <CheckboxField
                      control={form.control}
                      name="genFrontendPages"
                      label="页面组件"
                    />
                    
                    <CheckboxField
                      control={form.control}
                      name="genFrontendHooks"
                      label="Hooks"
                    />
                  </div>
                </div>
              </div>

              {/* 基本信息配置 */}
              <div className="space-y-4">
                <h3 className="text-lg font-medium text-foreground">基本信息</h3>
                <div className='grid grid-cols-2'>
                  <TextField
                    control={form.control}
                    name="author"
                    label="作者"
                    required
                    placeholder="请输入作者名称"
                  />
                
                </div>
              </div>
              {/* 后端配置 */}
              <div className="space-y-4">
                <h3 className="text-lg font-medium text-foreground">后端配置</h3>
                <div className="grid grid-cols-2 space-y-4">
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

              {/* 前端配置 */}
              <div className="space-y-4">
                <h3 className="text-lg font-medium text-foreground">前端配置</h3>
                <div className='grid grid-cols-2'>
                  <TextField
                    control={form.control}
                    name="frontendRootDir"
                    label="前端根目录"
                    required
                    placeholder="ruan-frontend/src/modules"
                  />
                </div>
              </div>

              {/* 操作按钮 */}
              <div className="flex justify-between pt-6 border-t">
                <div className="flex gap-3">
                  <Button
                    type="button"
                    variant="outline"
                    onClick={handleReset}
                    disabled={generating || saving}
                  >
                    重置默认
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    onClick={() => handleSaveConfig(form.getValues())}
                    disabled={generating || saving}
                  >
                    {saving ? '保存中...' : '保存配置'}
                  </Button>
                </div>
                
                <div className="flex gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    onClick={() => onOpenChange(false)}
                    disabled={generating || saving}
                  >
                    取消
                  </Button>
                  <Button
                    type="submit"
                    disabled={generating || saving}
                  >
                    {generating ? '生成中...' : '生成代码'}
                  </Button>
                </div>
              </div>
            </form>
          </Form>
        )}
      </DialogContent>
    </Dialog>
  )
}