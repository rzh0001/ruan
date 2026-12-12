'use client'

import { useState } from 'react'
import { toast } from 'sonner'
import { Plus, Edit3, Trash2, Server, HardDrive, Cloud } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger,
} from '@/components/ui/dialog'
import { usePermission } from '@/hooks/usePermission'
import {
  useFileConfigPage, useCreateFileConfig, useUpdateFileConfig, useDeleteFileConfig,
} from './file.hooks'
import type { FileConfigCreate, FileConfigUpdate } from './file.types'

export function FileConfigPage() {
  const [pageNum, setPageNum] = useState(1)
  const [editConfig, setEditConfig] = useState<FileConfigUpdate | null>(null)
  const [showDialog, setShowDialog] = useState(false)

  const { data: pageData, isLoading } = useFileConfigPage({ pageNum, pageSize: 20 })
  const createConfig = useCreateFileConfig()
  const updateConfig = useUpdateFileConfig()
  const deleteConfig = useDeleteFileConfig()
  const { hasPermission } = usePermission()
  const canCreate = hasPermission('file:config:create')
  const canUpdate = hasPermission('file:config:update')
  const canDelete = hasPermission('file:config:delete')

  const configs = pageData?.data?.records ?? []

  const handleSave = async (formData: FileConfigCreate | FileConfigUpdate) => {
    try {
      if ('id' in formData) {
        await updateConfig.mutateAsync(formData)
        toast.success('配置已更新')
      } else {
        await createConfig.mutateAsync(formData)
        toast.success('配置已创建')
      }
      setShowDialog(false)
      setEditConfig(null)
    } catch {
      toast.error('保存失败')
    }
  }

  const handleDelete = async (id: string) => {
    if (!confirm('确定删除此配置？')) return
    try {
      await deleteConfig.mutateAsync(id)
      toast.success('配置已删除')
    } catch {
      toast.error('删除失败')
    }
  }

  const getStorageIcon = (type: string) => {
    switch (type) {
      case 'local': return <HardDrive className="h-4 w-4" />
      case 'minio': return <Cloud className="h-4 w-4" />
      default: return <Server className="h-4 w-4" />
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold whitespace-nowrap">文件存储配置</h1>
        <Dialog open={showDialog} onOpenChange={setShowDialog}>
          {canCreate && (
            <DialogTrigger asChild>
              <Button><Plus className="h-4 w-4" />新增配置</Button>
            </DialogTrigger>
          )}
          <DialogContent className="max-w-lg">
            <DialogHeader>
              <DialogTitle>{editConfig ? '编辑存储配置' : '新增存储配置'}</DialogTitle>
            </DialogHeader>
            {/* 配置表单将在下一轮迭代完善 */}
            <div className="space-y-4 py-4">
              <p className="text-sm text-muted-foreground">配置表单待完善...</p>
              <Button onClick={() => setShowDialog(false)} variant="outline" className="w-full">取消</Button>
            </div>
          </DialogContent>
        </Dialog>
      </div>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {configs.map(config => (
          <Card key={config.id}>
            <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
              <CardTitle className="text-sm font-medium flex items-center gap-2">
                {getStorageIcon(config.storageType)}
                {config.configName}
                {config.isDefault && (
                  <span className="text-xs bg-primary/10 text-primary px-1.5 py-0.5 rounded">默认</span>
                )}
              </CardTitle>
              <div className="flex gap-1">
                {canUpdate && (
                  <Button variant="ghost" size="icon" className="h-7 w-7"
                    onClick={() => { setEditConfig(config); setShowDialog(true) }}>
                    <Edit3 className="h-3.5 w-3.5" />
                  </Button>
                )}
                {canDelete && !config.isDefault && (
                  <Button variant="ghost" size="icon" className="h-7 w-7 text-destructive"
                    onClick={() => handleDelete(config.id)}>
                    <Trash2 className="h-3.5 w-3.5" />
                  </Button>
                )}
              </div>
            </CardHeader>
            <CardContent>
              <div className="text-xs space-y-1 text-muted-foreground">
                <p>类型: {config.storageType.toUpperCase()}</p>
                <p>状态: {config.status === 1 ? '已启用' : '已禁用'}</p>
                {config.maxFileSize > 0 && (
                  <p>限制: {(config.maxFileSize / 1024 / 1024).toFixed(0)} MB</p>
                )}
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* 分页 */}
      {pageData?.data && pageData.data.totalPage > 1 && (
        <div className="flex items-center justify-center gap-2 mt-4">
          <Button variant="outline" size="sm" disabled={pageNum <= 1}
            onClick={() => setPageNum(p => Math.max(1, p - 1))}>
            上一页
          </Button>
          <span className="text-sm text-muted-foreground">
            {pageNum} / {pageData.data.totalPage}
          </span>
          <Button variant="outline" size="sm"
            disabled={pageNum >= pageData.data.totalPage}
            onClick={() => setPageNum(p => p + 1)}>
            下一页
          </Button>
        </div>
      )}
    </div>
  )
}
