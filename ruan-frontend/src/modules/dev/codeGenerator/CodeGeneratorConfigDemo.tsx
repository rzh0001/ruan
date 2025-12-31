'use client'

import { useState } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Separator } from '@/components/ui/separator'
import { Settings, Code, Database, FileText, Package, User } from 'lucide-react'

interface ConfigItem {
  key: string
  value: string
  description: string
  icon: React.ComponentType<{ className?: string }>
}

const mockBasicConfig: ConfigItem[] = [
  { key: 'author', value: 'ruanzh', description: '代码生成器作者', icon: User },
  { key: 'packageName', value: 'com.ruanzh.system', description: 'Java包名', icon: Package },
  { key: 'moduleName', value: 'system', description: '模块名称', icon: Code },
  { key: 'tablePrefix', value: 'sys_', description: '数据库表前缀', icon: Database },
  { key: 'superClass', value: 'com.ruanzh.commons.entity.BaseEntity', description: '实体类父类', icon: FileText },
]

const mockPathConfig: ConfigItem[] = [
  { key: 'outputDir', value: 'src/main/java', description: '代码输出目录', icon: FileText },
  { key: 'entityPath', value: 'entity', description: '实体类生成路径', icon: Code },
  { key: 'mapperPath', value: 'dao', description: 'Mapper接口生成路径', icon: Database },
  { key: 'servicePath', value: 'service', description: 'Service类生成路径', icon: Settings },
  { key: 'controllerPath', value: 'controller', description: 'Controller类生成路径', icon: Code },
]

export function CodeGeneratorConfigDemo() {
  const [activeTab, setActiveTab] = useState<'basic' | 'paths'>('basic')

  const currentConfig = activeTab === 'basic' ? mockBasicConfig : mockPathConfig

  return (
    <div className="space-y-6">
      {/* 标题 */}
      <div>
        <h2 className="text-2xl font-bold text-gray-900">代码生成器配置预览</h2>
        <p className="text-gray-600 mt-1">这是配置页面的效果预览，展示了类似你提供图片的布局风格</p>
      </div>

      {/* 标签切换 */}
      <div className="flex space-x-1 bg-gray-100 p-1 rounded-lg w-fit">
        <Button
          variant={activeTab === 'basic' ? 'default' : 'ghost'}
          size="sm"
          onClick={() => setActiveTab('basic')}
          className="px-4"
        >
          基本信息
        </Button>
        <Button
          variant={activeTab === 'paths' ? 'default' : 'ghost'}
          size="sm"
          onClick={() => setActiveTab('paths')}
          className="px-4"
        >
        路径配置
        </Button>
      </div>

      {/* 配置内容 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Settings className="h-5 w-5" />
            {activeTab === 'basic' ? '基本信息配置' : '路径配置'}
          </CardTitle>
          <CardDescription>
            {activeTab === 'basic' 
              ? '配置代码生成器的基本参数，包括作者、包名、模块名等'
              : '配置各类代码文件的生成路径'
            }
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {currentConfig.map((config, index) => (
            <div key={config.key}>
              <div className="flex items-center justify-between py-3">
                <div className="flex items-center space-x-3">
                  <div className="flex items-center justify-center w-8 h-8 bg-blue-100 rounded-lg">
                    <config.icon className="h-4 w-4 text-blue-600" />
                  </div>
                  <div>
                    <div className="font-medium text-gray-900">{config.description}</div>
                    <div className="text-sm text-gray-500">{config.key}</div>
                  </div>
                </div>
                <div className="text-right">
                  <Badge variant="secondary" className="font-mono text-xs">
                    {config.value}
                  </Badge>
                </div>
              </div>
              {index < currentConfig.length - 1 && <Separator />}
            </div>
          ))}
          
          <div className="pt-4 flex justify-end">
            <Button>
              保存修改
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* 说明信息 */}
      <Card className="bg-blue-50 border-blue-200">
        <CardContent className="pt-6">
          <div className="flex items-start space-x-3">
            <div className="flex items-center justify-center w-8 h-8 bg-blue-100 rounded-lg">
              <Settings className="h-4 w-4 text-blue-600" />
            </div>
            <div>
              <h3 className="font-medium text-blue-900">配置说明</h3>
              <p className="text-sm text-blue-700 mt-1">
                这些配置项将存储在系统配置表（sys_config）中，使用 module='code-generator' 进行分组管理。
                每个配置项对应一个数据库记录，支持动态更新和版本控制。
              </p>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}