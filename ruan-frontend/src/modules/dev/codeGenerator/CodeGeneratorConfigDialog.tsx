'use client'

import { useState, useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  LargeDialog,
  LargeDialogContent,
  LargeDialogHeader,
  LargeDialogTitle,
} from '@/components/ui/large-dialog'
import { Button } from '@/components/ui/button'
import { Form } from '@/components/ui/form'
import { toast } from 'sonner'
import { TextField, CheckboxField } from '@/modules/commons/components/FormField'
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
  
  // 代码生成选项 - 使用数字类型以兼容CheckboxField
  genEntity: z.number(),
  genController: z.number(),
  genService: z.number(),
  genMapper: z.number(),
  genDto: z.number(),
  genVo: z.number(),
  genFrontend: z.number(),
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
      
      // 代码生成选项 - 默认全部启用
      genEntity: 1,
      genController: 1,
      genService: 1,
      genMapper: 1,
      genDto: 1,
      genVo: 1,
      genFrontend: 1,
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
        // 如果有表配置，使用表配置中的基本信息，但代码生成选项使用默认值
        genEntity: 1,
        genController: 1,
        genService: 1,
        genMapper: 1,
        genDto: 1,
        genVo: 1,
        genFrontend: 1,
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
      genEntity: 1,
      genController: 1,
      genService: 1,
      genMapper: 1,
      genDto: 1,
      genVo: 1,
      genFrontend: 1,
    })
    toast.success('已重置为默认配置')
  }

  useEffect(() => {
    if (open) {
      loadConfig()
    }
  }, [open]) // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <LargeDialog open={open} onOpenChange={onOpenChange}>
      <LargeDialogContent className="max-h-[90vh] overflow-y-auto">
        <LargeDialogHeader>
          <LargeDialogTitle>
            代码生成配置
            {tableConfig && (
              <span className="text-sm font-normal text-gray-600 ml-2">
                - {tableConfig.tableName}
              </span>
            )}
          </LargeDialogTitle>
        </LargeDialogHeader>

        {loading ? (
          <div className="flex items-center justify-center h-64">
            <div className="text-center">
              <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
              <p className="text-gray-600">加载配置中...</p>
            </div>
          </div>
        ) : (
          <Form {...form}>
            <form onSubmit={form.handleSubmit(handleGenerate)} className="space-y-8">
              {/* 代码生成选项 */}
              <div className="space-y-4">
                <h3 className="text-lg font-medium text-gray-900">代码生成选项</h3>
                <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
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
                    name="genVo"
                    label="VO"
                  />
                  
                  <CheckboxField
                    control={form.control}
                    name="genFrontend"
                    label="前端代码"
                  />
                </div>
              </div>

              {/* 基本信息配置 */}
              <div className="space-y-4">
                <h3 className="text-lg font-medium text-gray-900">基本信息</h3>
                <TextField
                  control={form.control}
                  name="author"
                  label="作者"
                  required
                  placeholder="请输入作者名称"
                />
              </div>

              {/* 后端配置 */}
              <div className="space-y-4">
                <h3 className="text-lg font-medium text-gray-900">后端配置</h3>
                <div className="space-y-4">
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
                <h3 className="text-lg font-medium text-gray-900">前端配置</h3>
                <TextField
                  control={form.control}
                  name="frontendRootDir"
                  label="前端根目录"
                  required
                  placeholder="ruan-frontend/src/modules"
                />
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
          </Form>
        )}
      </LargeDialogContent>
    </LargeDialog>
  )
}