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
import { Settings, Database } from 'lucide-react'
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
  // 树形结构配置
  isTree: z.boolean(),
  treeNodeField: z.string().optional(),
  treeNameField: z.string().optional(),
  treeCodeField: z.string().optional(),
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
      // 树形结构配置
      isTree: (config.isTree || 0) === 1,
      treeNodeField: config.treeNodeField || '',
      treeNameField: config.treeNameField || '',
      treeCodeField: config.treeCodeField || '',
    },
  })

  // 监听表单变化并自动保存
  React.useEffect(() => {
    const subscription = form.watch((data) => {
      if (!readonly) {
        const updates: Partial<CodeGenConfigUpdateDto> = {
          id: config.id,
          tableName: data.tableName,
          tableComment: data.tableComment,
          moduleName: data.moduleName,
          packageName: data.packageName,
          className: data.className,
          functionName: data.functionName,
          author: data.author,
          // 树形结构配置
          isTree: data.isTree ? 1 : 0,
          treeNodeField: data.treeNodeField,
          treeNameField: data.treeNameField,
          treeCodeField: data.treeCodeField,
          version: config.version,
        }
        onUpdate(updates)
      }
    })
    return () => subscription.unsubscribe()
  }, [form, config.id, config.version, onUpdate, readonly])

  const isTree = form.watch('isTree')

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
                <Label htmlFor="isTree" className="text-sm font-medium">
                  启用树形结构
                </Label>
                <p className="text-xs text-gray-500 mt-1">
                  启用后将生成支持树形结构的代码
                </p>
              </div>
              <Switch
                id="isTree"
                checked={isTree}
                onCheckedChange={(checked) => form.setValue('isTree', checked)}
                disabled={readonly || loading}
              />
            </div>

            {isTree && (
              <>
                <Separator />
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <TextField
                    control={form.control}
                    name="treeNodeField"
                    label="树节点字段"
                    placeholder="请输入树节点字段名"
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
                </div>
              </>
            )}
          </CardContent>
        </Card>
      </Form>
    </div>
  )
}