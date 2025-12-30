'use client'

import { useState, useEffect } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { 
  Settings, 
  Save, 
  RefreshCw, 
  CheckCircle, 
  AlertCircle,
  FileText,
  Code,
  Database,
  User
} from 'lucide-react'
import { toast } from 'sonner'
import { Loading } from '@/modules/commons/components/Loading'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'

// 全局配置接口
interface GlobalConfig {
  // 基础配置
  author: string
  packageName: string
  moduleName: string
  
  // 路径配置
  backendPath: string
  frontendPath: string
  
  // 模板配置
  entityTemplate: string
  controllerTemplate: string
  serviceTemplate: string
  mapperTemplate: string
  
  // 其他配置
  enableSwagger: boolean
  enableValidation: boolean
  enableCache: boolean
  
  // 系统信息
  lastModified?: string
  version?: number
}

export function GlobalConfigPage() {
  const [config, setConfig] = useState<GlobalConfig | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [hasChanges, setHasChanges] = useState(false)
  const [resetDialogOpen, setResetDialogOpen] = useState(false)

  // 模拟加载配置数据
  useEffect(() => {
    const loadConfig = async () => {
      try {
        // TODO: 替换为实际的API调用
        await new Promise(resolve => setTimeout(resolve, 1000))
        
        const defaultConfig: GlobalConfig = {
          author: 'ruanzh',
          packageName: 'com.ruanzh',
          moduleName: 'system',
          backendPath: 'src/main/java',
          frontendPath: 'src/modules',
          entityTemplate: 'default',
          controllerTemplate: 'restful',
          serviceTemplate: 'standard',
          mapperTemplate: 'mybatis-flex',
          enableSwagger: true,
          enableValidation: true,
          enableCache: false,
          lastModified: new Date().toISOString(),
          version: 1
        }
        
        setConfig(defaultConfig)
      } catch (error) {
        toast.error('加载配置失败')
      } finally {
        setLoading(false)
      }
    }

    loadConfig()
  }, [])

  // 处理配置更新
  const handleConfigChange = (field: keyof GlobalConfig, value: any) => {
    if (!config) return
    
    setConfig(prev => ({
      ...prev!,
      [field]: value
    }))
    setHasChanges(true)
  }

  // 保存配置
  const handleSave = async () => {
    if (!config) return
    
    setSaving(true)
    try {
      // TODO: 替换为实际的API调用
      await new Promise(resolve => setTimeout(resolve, 1500))
      
      setConfig(prev => ({
        ...prev!,
        lastModified: new Date().toISOString(),
        version: (prev!.version || 0) + 1
      }))
      
      setHasChanges(false)
      toast.success('配置保存成功')
    } catch (error) {
      toast.error('配置保存失败')
    } finally {
      setSaving(false)
    }
  }

  // 重置配置
  const handleReset = () => {
    setResetDialogOpen(true)
  }

  // 确认重置配置
  const confirmReset = () => {
    // 重新加载默认配置
    setLoading(true)
    setTimeout(() => {
      const defaultConfig: GlobalConfig = {
        author: 'ruanzh',
        packageName: 'com.ruanzh',
        moduleName: 'system',
        backendPath: 'src/main/java',
        frontendPath: 'src/modules',
        entityTemplate: 'default',
        controllerTemplate: 'restful',
        serviceTemplate: 'standard',
        mapperTemplate: 'mybatis-flex',
        enableSwagger: true,
        enableValidation: true,
        enableCache: false,
        lastModified: new Date().toISOString(),
        version: 1
      }
      
      setConfig(defaultConfig)
      setHasChanges(true)
      setLoading(false)
      setResetDialogOpen(false)
      toast.success('配置已重置为默认值')
    }, 500)
  }

  if (loading) {
    return (
      <div className="h-full flex items-center justify-center">
        <Loading />
        <span className="ml-2 text-gray-600">正在加载全局配置...</span>
      </div>
    )
  }

  if (!config) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <AlertCircle className="mx-auto h-12 w-12 text-red-500 mb-4" />
          <h3 className="text-lg font-medium text-gray-900 mb-2">配置加载失败</h3>
          <p className="text-gray-500 mb-4">无法加载全局配置信息</p>
          <Button onClick={() => window.location.reload()}>
            <RefreshCw className="h-4 w-4 mr-2" />
            重新加载
          </Button>
        </div>
      </div>
    )
  }

  return (
    <div className="container mx-auto p-6 max-w-4xl">
      {/* 页面标题 */}
      <div className="mb-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold">全局配置</h1>
            <p className="text-gray-600 mt-2">代码生成器的全局配置设置</p>
          </div>
          
          {/* 状态和操作按钮 */}
          <div className="flex items-center space-x-4">
            {hasChanges && (
              <Badge variant="secondary" className="text-orange-600 bg-orange-100">
                <AlertCircle className="h-4 w-4 mr-1" />
                有未保存的更改
              </Badge>
            )}
            
            {!hasChanges && config.lastModified && (
              <Badge variant="secondary" className="text-green-600 bg-green-100">
                <CheckCircle className="h-4 w-4 mr-1" />
                配置已保存
              </Badge>
            )}
            
            <div className="flex space-x-2">
              <Button
                variant="outline"
                onClick={handleReset}
                disabled={saving}
              >
                <RefreshCw className="h-4 w-4 mr-2" />
                重置默认
              </Button>
              
              <Button
                onClick={handleSave}
                disabled={saving || !hasChanges}
              >
                <Save className="h-4 w-4 mr-2" />
                {saving ? '保存中...' : '保存配置'}
              </Button>
            </div>
          </div>
        </div>
      </div>

      <div className="space-y-6">
        {/* 基础配置 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <User className="mr-2 h-5 w-5" />
              基础配置
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <Label htmlFor="author">默认作者</Label>
                <Input
                  id="author"
                  value={config.author}
                  onChange={(e) => handleConfigChange('author', e.target.value)}
                  placeholder="请输入默认作者名称"
                />
              </div>
              
              <div>
                <Label htmlFor="packageName">默认包名</Label>
                <Input
                  id="packageName"
                  value={config.packageName}
                  onChange={(e) => handleConfigChange('packageName', e.target.value)}
                  placeholder="com.example"
                />
              </div>
              
              <div>
                <Label htmlFor="moduleName">默认模块名</Label>
                <Input
                  id="moduleName"
                  value={config.moduleName}
                  onChange={(e) => handleConfigChange('moduleName', e.target.value)}
                  placeholder="system"
                />
              </div>
            </div>
          </CardContent>
        </Card>

        {/* 路径配置 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Database className="mr-2 h-5 w-5" />
              路径配置
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <Label htmlFor="backendPath">后端代码路径</Label>
              <Input
                id="backendPath"
                value={config.backendPath}
                onChange={(e) => handleConfigChange('backendPath', e.target.value)}
                placeholder="src/main/java"
              />
            </div>
            
            <div>
              <Label htmlFor="frontendPath">前端代码路径</Label>
              <Input
                id="frontendPath"
                value={config.frontendPath}
                onChange={(e) => handleConfigChange('frontendPath', e.target.value)}
                placeholder="src/modules"
              />
            </div>
          </CardContent>
        </Card>

        {/* 模板配置 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <FileText className="mr-2 h-5 w-5" />
              模板配置
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <Label htmlFor="entityTemplate">实体类模板</Label>
                <Input
                  id="entityTemplate"
                  value={config.entityTemplate}
                  onChange={(e) => handleConfigChange('entityTemplate', e.target.value)}
                  placeholder="default"
                />
              </div>
              
              <div>
                <Label htmlFor="controllerTemplate">控制器模板</Label>
                <Input
                  id="controllerTemplate"
                  value={config.controllerTemplate}
                  onChange={(e) => handleConfigChange('controllerTemplate', e.target.value)}
                  placeholder="restful"
                />
              </div>
              
              <div>
                <Label htmlFor="serviceTemplate">服务层模板</Label>
                <Input
                  id="serviceTemplate"
                  value={config.serviceTemplate}
                  onChange={(e) => handleConfigChange('serviceTemplate', e.target.value)}
                  placeholder="standard"
                />
              </div>
              
              <div>
                <Label htmlFor="mapperTemplate">Mapper模板</Label>
                <Input
                  id="mapperTemplate"
                  value={config.mapperTemplate}
                  onChange={(e) => handleConfigChange('mapperTemplate', e.target.value)}
                  placeholder="mybatis-flex"
                />
              </div>
            </div>
          </CardContent>
        </Card>

        {/* 功能开关 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Settings className="mr-2 h-5 w-5" />
              功能开关
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <div>
                  <Label>启用Swagger文档</Label>
                  <p className="text-sm text-gray-500">自动生成API文档注解</p>
                </div>
                <input
                  type="checkbox"
                  checked={config.enableSwagger}
                  onChange={(e) => handleConfigChange('enableSwagger', e.target.checked)}
                  className="rounded"
                />
              </div>
              
              <Separator />
              
              <div className="flex items-center justify-between">
                <div>
                  <Label>启用参数验证</Label>
                  <p className="text-sm text-gray-500">自动添加参数验证注解</p>
                </div>
                <input
                  type="checkbox"
                  checked={config.enableValidation}
                  onChange={(e) => handleConfigChange('enableValidation', e.target.checked)}
                  className="rounded"
                />
              </div>
              
              <Separator />
              
              <div className="flex items-center justify-between">
                <div>
                  <Label>启用缓存支持</Label>
                  <p className="text-sm text-gray-500">自动添加缓存相关代码</p>
                </div>
                <input
                  type="checkbox"
                  checked={config.enableCache}
                  onChange={(e) => handleConfigChange('enableCache', e.target.checked)}
                  className="rounded"
                />
              </div>
            </div>
          </CardContent>
        </Card>

        {/* 系统信息 */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center">
              <Code className="mr-2 h-5 w-5" />
              系统信息
            </CardTitle>
          </CardHeader>
          <CardContent>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
              <div>
                <Label className="text-gray-600">最后修改时间</Label>
                <p className="font-mono">
                  {config.lastModified ? new Date(config.lastModified).toLocaleString() : '未知'}
                </p>
              </div>
              
              <div>
                <Label className="text-gray-600">配置版本</Label>
                <p className="font-mono">v{config.version || 1}</p>
              </div>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* 重置配置确认对话框 */}
      <AlertDialog open={resetDialogOpen} onOpenChange={setResetDialogOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认重置配置</AlertDialogTitle>
            <AlertDialogDescription>
              确定要重置所有配置吗？此操作将恢复默认设置，所有自定义配置将会丢失。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={() => setResetDialogOpen(false)}>
              取消
            </AlertDialogCancel>
            <AlertDialogAction 
              onClick={confirmReset}
              className="bg-red-600 hover:bg-red-700"
            >
              确定重置
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}