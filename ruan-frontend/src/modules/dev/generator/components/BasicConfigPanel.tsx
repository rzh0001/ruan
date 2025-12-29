'use client'

import React from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Form } from '@/components/ui/form'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import { Separator } from '@/components/ui/separator'
import { Settings, Code, Database, Folder } from 'lucide-react'
import { TextField, TextareaField } from '@/modules/commons/components/FormField'
import type { CodeGenConfig, CodeGenConfigUpdateDto } from '../types'

// 表单验证Schema
const basicConfigSchema = z.object({
  tableName: z.string().min(1, '表名不能为空'),
  tableComment: z.string().optional(),
  moduleName: z.string().min(1, '模块名称不能为空'),
  packageName: z.string().min(1, '包名不能为空'),
  className: z.string().min(1, '类名不能为空'),
  functionName: z.string().min(1, '功能名称不能为空'),
  author: z.string().optional(),
  backendPath: z.string().optional(),
  frontendPath: z.string().optional(),
  // 生成选项
  genEntity: z.boolean(),
  genController: z.boolean(),
  genService: z.boolean(),
  genMapper: z.boolean(),
  genDto: z.boolean(),
  genVo: z.boolean(),
  genFrontend: z.boolean(),
  // 树形结构配置
  isTreeStructure: z.boolean(),
  parentIdField: z.string().optional(),
  treeNameField: z.string().optional(),
  treeCodeField: z.string().optional(),
  treeSortField: z.string().optional(),
  treeLevelField: z.string().optional(),
  treePathField: z.string().optional(),
})

type BasicConfigFormData = z.infer<typeof basicConfigSchema>

interface BasicConfigPanelProps {
  /** 配置数据 */
  config: CodeGenConfig
  /** 更新回调 */
  onUpdate: (updates: Partial<CodeGenConfigUpdateDto>) => void
  /** 是否只读模式 */
  readonly?: boolean
  /** 加载状态 */
  loading?: boolean
}

/**
 * 基础配置面板组件
 * 提供表的基础信息配置和生成选项配置
 */
export function BasicConfigPanel({
  config,
  onUpdate,
  readonly = false,
  loading = false
}: BasicConfigPanelProps) {
  const form = useForm<BasicConfigFormData>({
    resolver: zodResolver(basicConfigSchema),
    defaultValues: {
      tableName: config.tableName || '',
      tableComment: config.tableComment || '',
      moduleName: config.moduleName || '',
      packageName: config.packageName || '',
      className: config.className || '',
      functionName: config.functionName || '',
      author: config.author || '',
      backendPath: config.backendPath || '',
      frontendPath: config.frontendPath || '',
      // 生成选项 - 转换为boolean
      genEntity: (config.genEntity || 0) === 1,
      genController: (config.genController || 0) === 1,
      genService: (config.genService || 0) === 1,
      genMapper: (config.genMapper || 0) === 1,
      genDto: (config.genDto || 0) === 1,
      genVo: (config.genVo || 0) === 1,
      genFrontend: (config.genFrontend || 0) === 1,
      // 树形结构配置
      isTreeStructure: (config.isTreeStructure || 0) === 1,
      parentIdField: config.parentIdField || '',
      treeNameField: config.treeNameField || '',
      treeCodeField: config.treeCodeField || '',
      treeSortField: config.treeSortField || '',
      treeLevelField: config.treeLevelField || '',
      treePathField: config.treePathField || '',
    },
  })

  // 监听表单变化并自动保存
  React.useEffect(() => {
    const subscription = form.watch((data) => {
      if (!readonly) {
        // 转换boolean为number
        const updates: Partial<CodeGenConfigUpdateDto> = {
          id: config.id,
          tableName: data.tableName,
          tableComment: data.tableComment,
          moduleName: data.moduleName,
          packageName: data.packageName,
          className: data.className,
          functionName: data.functionName,
          author: data.author,
          backendPath: data.backendPath,
          frontendPath: data.frontendPath,
          // 生成选项
          genEntity: data.genEntity ? 1 : 0,
          genController: data.genController ? 1 : 0,
          genService: data.genService ? 1 : 0,
          genMapper: data.genMapper ? 1 : 0,
          genDto: data.genDto ? 1 : 0,
          genVo: data.genVo ? 1 : 0,
          genFrontend: data.genFrontend ? 1 : 0,
          // 树形结构配置
          isTreeStructure: data.isTreeStructure ? 1 : 0,
          parentIdField: data.parentIdField,
          treeNameField: data.treeNameField,
          treeCodeField: data.treeCodeField,
          treeSortField: data.treeSortField,
          treeLevelField: data.treeLevelField,
          treePathField: data.treePathField,
          version: config.version,
        }
        onUpdate(updates)
      }
    })
    return () => subscription.unsubscribe()
  }, [form, config.id, config.version, onUpdate, readonly])

  const isTreeStructure = form.watch('isTreeStructure')

  return (
    <div className="space-y-6">
      <Form {...form}>
        {/* 基础信息 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Database className="mr-2 h-5 w-5" />
              基础信息
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <TextField
                control={form.control}
                name="tableName"
                label="表名"
                required
                placeholder="请输入表名"
                disabled={readonly || loading}
                description="数据库表名，不可修改"
              />
              
              <TextField
                control={form.control}
                name="tableComment"
                label="表注释"
                placeholder="请输入表注释"
                disabled={readonly || loading}
                description="表的业务描述"
              />
              
              <TextField
                control={form.control}
                name="moduleName"
                label="模块名称"
                required
                placeholder="请输入模块名称"
                disabled={readonly || loading}
                description="如：system、dev、job等"
              />
              
              <TextField
                control={form.control}
                name="packageName"
                label="包名"
                required
                placeholder="请输入包名"
                disabled={readonly || loading}
                description="Java包名，如：com.ruanzh.sys"
              />
              
              <TextField
                control={form.control}
                name="className"
                label="类名"
                required
                placeholder="请输入类名"
                disabled={readonly || loading}
                description="Java类名，如：SysAccount"
              />
              
              <TextField
                control={form.control}
                name="functionName"
                label="功能名称"
                required
                placeholder="请输入功能名称"
                disabled={readonly || loading}
                description="业务功能描述，如：账户管理"
              />
              
              <TextField
                control={form.control}
                name="author"
                label="作者"
                placeholder="请输入作者"
                disabled={readonly || loading}
                description="代码作者信息"
              />
            </div>
          </CardContent>
        </Card>

        {/* 路径配置 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Folder className="mr-2 h-5 w-5" />
              路径配置
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <TextField
                control={form.control}
                name="backendPath"
                label="后端代码路径"
                placeholder="请输入后端代码路径"
                disabled={readonly || loading}
                description="后端代码生成路径，留空使用默认路径"
              />
              
              <TextField
                control={form.control}
                name="frontendPath"
                label="前端代码路径"
                placeholder="请输入前端代码路径"
                disabled={readonly || loading}
                description="前端代码生成路径，留空使用默认路径"
              />
            </div>
          </CardContent>
        </Card>

        {/* 生成选项 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Code className="mr-2 h-5 w-5" />
              生成选项
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {/* 后端代码生成选项 */}
              <div className="space-y-3">
                <h4 className="font-medium text-sm text-gray-700">后端代码</h4>
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genEntity" className="text-sm">
                      生成实体类
                    </Label>
                    <Switch
                      id="genEntity"
                      checked={form.watch('genEntity')}
                      onCheckedChange={(checked) => form.setValue('genEntity', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                  
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genController" className="text-sm">
                      生成控制器
                    </Label>
                    <Switch
                      id="genController"
                      checked={form.watch('genController')}
                      onCheckedChange={(checked) => form.setValue('genController', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                  
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genService" className="text-sm">
                      生成服务层
                    </Label>
                    <Switch
                      id="genService"
                      checked={form.watch('genService')}
                      onCheckedChange={(checked) => form.setValue('genService', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                  
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genMapper" className="text-sm">
                      生成Mapper
                    </Label>
                    <Switch
                      id="genMapper"
                      checked={form.watch('genMapper')}
                      onCheckedChange={(checked) => form.setValue('genMapper', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                </div>
              </div>

              {/* DTO/VO生成选项 */}
              <div className="space-y-3">
                <h4 className="font-medium text-sm text-gray-700">数据传输对象</h4>
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genDto" className="text-sm">
                      生成DTO
                    </Label>
                    <Switch
                      id="genDto"
                      checked={form.watch('genDto')}
                      onCheckedChange={(checked) => form.setValue('genDto', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                  
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genVo" className="text-sm">
                      生成VO
                    </Label>
                    <Switch
                      id="genVo"
                      checked={form.watch('genVo')}
                      onCheckedChange={(checked) => form.setValue('genVo', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                </div>
              </div>

              {/* 前端代码生成选项 */}
              <div className="space-y-3">
                <h4 className="font-medium text-sm text-gray-700">前端代码</h4>
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <Label htmlFor="genFrontend" className="text-sm">
                      生成前端代码
                    </Label>
                    <Switch
                      id="genFrontend"
                      checked={form.watch('genFrontend')}
                      onCheckedChange={(checked) => form.setValue('genFrontend', checked)}
                      disabled={readonly || loading}
                    />
                  </div>
                </div>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* 树形结构配置 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Settings className="mr-2 h-5 w-5" />
              树形结构配置
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <Label htmlFor="isTreeStructure" className="text-sm font-medium">
                  启用树形结构
                </Label>
                <p className="text-xs text-gray-500 mt-1">
                  启用后将生成支持树形结构的代码
                </p>
              </div>
              <Switch
                id="isTreeStructure"
                checked={isTreeStructure}
                onCheckedChange={(checked) => form.setValue('isTreeStructure', checked)}
                disabled={readonly || loading}
              />
            </div>

            {isTreeStructure && (
              <>
                <Separator />
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <TextField
                    control={form.control}
                    name="parentIdField"
                    label="父ID字段"
                    placeholder="请输入父ID字段名"
                    disabled={readonly || loading}
                    description="如：parent_id"
                  />
                  
                  <TextField
                    control={form.control}
                    name="treeNameField"
                    label="树节点名称字段"
                    placeholder="请输入树节点名称字段"
                    disabled={readonly || loading}
                    description="如：name"
                  />
                  
                  <TextField
                    control={form.control}
                    name="treeCodeField"
                    label="树节点编码字段"
                    placeholder="请输入树节点编码字段"
                    disabled={readonly || loading}
                    description="如：code"
                  />
                  
                  <TextField
                    control={form.control}
                    name="treeSortField"
                    label="树节点排序字段"
                    placeholder="请输入树节点排序字段"
                    disabled={readonly || loading}
                    description="如：sort_order"
                  />
                  
                  <TextField
                    control={form.control}
                    name="treeLevelField"
                    label="树层级字段"
                    placeholder="请输入树层级字段"
                    disabled={readonly || loading}
                    description="如：level"
                  />
                  
                  <TextField
                    control={form.control}
                    name="treePathField"
                    label="树路径字段"
                    placeholder="请输入树路径字段"
                    disabled={readonly || loading}
                    description="如：path"
                  />
                </div>
              </>
            )}
          </CardContent>
        </Card>
      </Form>
    </div>
  )
}