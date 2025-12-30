'use client'

import { useState, useEffect } from 'react'
import { useRouter, useParams } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { ArrowLeft } from 'lucide-react'
import { AlertDialog, AlertDialogContent, AlertDialogHeader, AlertDialogTitle, AlertDialogDescription, AlertDialogFooter, AlertDialogCancel, AlertDialogAction } from '@/components/ui/alert-dialog'
import { TableConfigForm } from './TableConfigForm'
import { useUpdateTableConfig } from './tableConfig.hooks'
import { tableConfigApi } from './tableConfig.api'
import { useTabsStore } from '@/modules/commons/stores/tabs'
import { toast } from 'sonner'
import type { DevTableConfig, TableConfigUpdateDto } from './tableConfig.types'

export function TableConfigEditPage() {
  const router = useRouter()
  const params = useParams()
  const configId = params.id as string
  const { removeTab, updateTabTitle } = useTabsStore()
  
  const [hasUnsavedChanges, setHasUnsavedChanges] = useState(false)
  const [tableConfig, setTableConfig] = useState<DevTableConfig | null>(null)
  const [loading, setLoading] = useState(true)
  
  // 确认对话框状态
  const [confirmDialogOpen, setConfirmDialogOpen] = useState(false)
  const [pendingAction, setPendingAction] = useState<'cancel' | 'back' | null>(null)
  
  const updateMutation = useUpdateTableConfig()

  // 加载表配置数据
  useEffect(() => {
    const loadTableConfig = async () => {
      try {
        const response = await tableConfigApi.getById(Number(configId))
        setTableConfig(response.data)
        
        // 更新tab标题
        updateTabTitle(
          `table-config-edit-${configId}`,
          `编辑表配置 - ${response.data.tableName}`
        )
      } catch (error) {
        toast.error('加载表配置失败')
        router.push('/dev/tableConfig')
      } finally {
        setLoading(false)
      }
    }

    if (configId) {
      loadTableConfig()
    }
  }, [configId, updateTabTitle, router])

  // 如果没有ID参数，返回错误页面
  if (!configId) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-gray-900 mb-2">参数错误</h2>
          <p className="text-gray-600 mb-4">缺少配置ID参数</p>
          <Button onClick={() => router.push('/dev/tableConfig')}>
            返回表配置管理
          </Button>
        </div>
      </div>
    )
  }

  // 加载中状态
  if (loading) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto mb-4"></div>
          <p className="text-gray-600">加载中...</p>
        </div>
      </div>
    )
  }

  // 数据加载失败
  if (!tableConfig) {
    return (
      <div className="h-full flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-gray-900 mb-2">加载失败</h2>
          <p className="text-gray-600 mb-4">无法加载表配置数据</p>
          <Button onClick={() => router.push('/dev/tableConfig')}>
            返回表配置管理
          </Button>
        </div>
      </div>
    )
  }

  // 处理表单提交
  const handleFormSubmit = async (data: TableConfigUpdateDto) => {
    try {
      await updateMutation.mutateAsync(data)
      toast.success('表配置更新成功')
      setHasUnsavedChanges(false)
      
      // 关闭当前tab并返回列表页
      removeTab(`table-config-edit-${configId}`)
      router.push('/dev/tableConfig')
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 处理取消操作
  const handleCancel = () => {
    if (hasUnsavedChanges) {
      setPendingAction('cancel')
      setConfirmDialogOpen(true)
    } else {
      const tabId = `table-config-edit-${configId}`
      removeTab(tabId)
      router.push('/dev/tableConfig')
    }
  }

  // 返回列表页
  const handleBackToList = () => {
    if (hasUnsavedChanges) {
      setPendingAction('back')
      setConfirmDialogOpen(true)
    } else {
      router.push('/dev/tableConfig')
    }
  }

  // 确认离开
  const confirmLeave = () => {
    const tabId = `table-config-edit-${configId}`
    
    if (pendingAction === 'cancel') {
      removeTab(tabId)
      router.push('/dev/tableConfig')
    } else if (pendingAction === 'back') {
      router.push('/dev/tableConfig')
    }
    
    setConfirmDialogOpen(false)
    setPendingAction(null)
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面头部 */}
      <div className="flex items-center justify-between p-6 border-b bg-white">
        <div className="flex items-center gap-4">
          <Button
            variant="ghost"
            size="sm"
            onClick={handleBackToList}
            className="flex items-center gap-2"
          >
            <ArrowLeft className="h-4 w-4" />
            返回列表
          </Button>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">编辑表配置</h1>
            <p className="text-sm text-gray-600 mt-1">
              编辑数据表 <code className="bg-gray-100 px-2 py-1 rounded text-sm font-mono">{tableConfig.tableName}</code> 的配置
            </p>
          </div>
        </div>
        
        <div className="flex items-center gap-2">
          {hasUnsavedChanges && (
            <span className="text-sm text-orange-600 flex items-center gap-1">
              <div className="w-2 h-2 bg-orange-500 rounded-full"></div>
              有未保存的更改
            </span>
          )}
        </div>
      </div>

      {/* 表单内容区域 */}
      <div className="flex-1 overflow-y-auto bg-gray-50">
        <div className="max-w-6xl mx-auto p-6">
          <div className="bg-white rounded-lg shadow-sm border p-6">
            <TableConfigForm
              initialData={tableConfig}
              onSubmit={handleFormSubmit}
              onCancel={handleCancel}
              loading={updateMutation.isPending}
              onFormChange={() => setHasUnsavedChanges(true)}
            />
          </div>
        </div>
      </div>

      {/* 未保存更改确认对话框 */}
      <AlertDialog open={confirmDialogOpen} onOpenChange={setConfirmDialogOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>确认离开</AlertDialogTitle>
            <AlertDialogDescription>
              您有未保存的更改，确定要离开吗？未保存的更改将会丢失。
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={() => setConfirmDialogOpen(false)}>
              取消
            </AlertDialogCancel>
            <AlertDialogAction 
              onClick={confirmLeave}
              className="bg-red-600 hover:bg-red-700"
            >
              确定离开
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}