'use client'

import { useState } from 'react'
import { Upload, FileDown, X, AlertCircle, CheckCircle2, Loader2 } from 'lucide-react'
import { FilePicker } from '@/components/FilePicker'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Progress } from '@/components/ui/progress'
import { toast } from 'sonner'
import { validateUploadFile, type FileValidationOptions } from '@/utils/import-export'

/**
 * 通用导入对话框组件
 * 
 * 提供完整的导入流程：
 * 1. 下载模板
 * 2. 选择文件
 * 3. 上传并显示进度
 * 4. 显示导入结果
 */

export interface ImportResult {
  successCount: number
  failCount: number
  errors?: string[]
}

interface ImportDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  title?: string
  description?: string
  templateName?: string
  onDownloadTemplate?: () => Promise<void>
  onImport: (file: File) => Promise<ImportResult>
  onSuccess?: () => void
  validationOptions?: FileValidationOptions
}

export function ImportDialog({
  open,
  onOpenChange,
  title = '导入数据',
  description = '请选择要导入的Excel文件',
  templateName = '导入模板',
  onDownloadTemplate,
  onImport,
  onSuccess,
  validationOptions,
}: ImportDialogProps) {
  const [selectedFile, setSelectedFile] = useState<File | null>(null)
  const [uploading, setUploading] = useState(false)
  const [uploadProgress, setUploadProgress] = useState(0)
  const [result, setResult] = useState<ImportResult | null>(null)
  const [downloadingTemplate, setDownloadingTemplate] = useState(false)

  // 重置状态
  const resetState = () => {
    setSelectedFile(null)
    setUploading(false)
    setUploadProgress(0)
    setResult(null)
  }

  // 关闭对话框
  const handleClose = () => {
    if (!uploading) {
      resetState()
      onOpenChange(false)
    }
  }

  // 文件改变（格式与大小由 FilePicker 统一校验）
  const handleFileSelect = (file: File) => {
    setSelectedFile(file)
    setResult(null)
  }

  // 移除文件
  const handleRemoveFile = () => {
    setSelectedFile(null)
    setResult(null)
  }

  // 下载模板
  const handleDownloadTemplate = async () => {
    if (!onDownloadTemplate) return

    try {
      setDownloadingTemplate(true)
      await onDownloadTemplate()
    } catch (error) {
      console.error('模板下载失败:', error)
      toast.error('模板下载失败，请稍后重试')
    } finally {
      setDownloadingTemplate(false)
    }
  }

  // 执行导入
  const handleImport = async () => {
    if (!selectedFile) return

    try {
      setUploading(true)
      setUploadProgress(0)

      // 模拟进度（实际项目中可以使用axios的onUploadProgress）
      const progressInterval = setInterval(() => {
        setUploadProgress((prev) => {
          if (prev >= 90) {
            clearInterval(progressInterval)
            return 90
          }
          return prev + 10
        })
      }, 200)

      const importResult = await onImport(selectedFile)
      
      clearInterval(progressInterval)
      setUploadProgress(100)
      setResult(importResult)

      // 显示结果提示
      if (importResult.successCount > 0) {
        toast.success(`导入成功：${importResult.successCount} 条记录`)
        onSuccess?.()
      }

      if (importResult.failCount > 0) {
        toast.warning(`导入失败：${importResult.failCount} 条记录`)
      }

      if (importResult.successCount === 0 && importResult.failCount === 0) {
        toast.info('没有有效的数据需要导入')
      }
    } catch (error) {
      console.error('导入失败:', error)
      toast.error('导入失败，请检查文件格式')
      setResult({
        successCount: 0,
        failCount: 0,
        errors: ['导入失败，请检查文件格式是否正确']
      })
    } finally {
      setUploading(false)
    }
  }

  // 格式化文件大小
  const formatFileSize = (bytes: number): string => {
    if (bytes < 1024) return `${bytes} B`
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(2)} KB`
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
  }

  return (
    <>
      <Dialog open={open} onOpenChange={handleClose}>
        <DialogContent className="sm:max-w-[500px]">
          <DialogHeader>
            <DialogTitle>{title}</DialogTitle>
            <DialogDescription>{description}</DialogDescription>
          </DialogHeader>

          <div className="space-y-4 py-4">
            {/* 下载模板按钮 */}
            {onDownloadTemplate && (
              <div className="flex items-center justify-between p-4 bg-primary/5 border border-primary/20">
                <div className="flex items-center gap-2">
                  <FileDown className="h-5 w-5 text-primary" />
                  <div>
                    <p className="text-sm font-medium text-primary">下载 {templateName}</p>
                    <p className="text-xs text-primary/70">请先下载模板，按照模板格式填写数据</p>
                  </div>
                </div>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={handleDownloadTemplate}
                  disabled={downloadingTemplate}
                >
                  {downloadingTemplate ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      下载中...
                    </>
                  ) : (
                    <>
                      <FileDown className="h-4 w-4" />
                      下载模板
                    </>
                  )}
                </Button>
              </div>
            )}

            {/* 文件选择区域 */}
            <FilePicker
              onSelect={([file]) => handleFileSelect(file)}
              accept=".xlsx,.xls"
              validator={(file) => validateUploadFile(file, validationOptions)}
              disabled={uploading}
              className="space-y-2"
            >
              <p className="text-sm font-medium">选择文件</p>

              {!selectedFile ? (
                <div
                  role="button"
                  tabIndex={uploading ? -1 : 0}
                  aria-label="选择导入文件"
                  onKeyDown={(event) => {
                    if (event.key === 'Enter' || event.key === ' ') {
                      event.preventDefault()
                      event.currentTarget.click()
                    }
                  }}
                  className="flex flex-col items-center justify-center p-8 border-2 border-dashed border-border cursor-pointer hover:border-primary hover:bg-primary/5 group-data-[dragging=true]:border-primary group-data-[dragging=true]:bg-primary/5 transition-colors"
                >
                  <Upload className="h-10 w-10 text-muted-foreground/60 mb-2" />
                  <p className="text-sm text-muted-foreground mb-1">点击选择文件或拖拽文件到此处</p>
                  <p className="text-xs text-muted-foreground">支持 .xlsx 和 .xls 格式，最大 10MB</p>
                </div>
              ) : (
                <div className="flex items-center justify-between p-4 bg-muted/50 border border-border">
                  <div className="flex items-center gap-3 flex-1 min-w-0">
                    <div className="flex-shrink-0 w-10 h-10 bg-chart-3/10 flex items-center justify-center">
                      <FileDown className="h-5 w-5 text-green-600" />
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-foreground truncate">
                        {selectedFile.name}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        {formatFileSize(selectedFile.size)}
                      </p>
                    </div>
                  </div>
                  {!uploading && (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={(event) => {
                        event.stopPropagation()
                        handleRemoveFile()
                      }}
                      className="flex-shrink-0"
                    >
                      <X className="h-4 w-4" />
                    </Button>
                  )}
                </div>
              )}
            </FilePicker>

            {/* 上传进度 */}
            {uploading && (
              <div className="space-y-2">
                <div className="flex items-center justify-between text-sm">
                  <span className="text-muted-foreground">上传进度</span>
                  <span className="font-medium">{uploadProgress}%</span>
                </div>
                <Progress value={uploadProgress} className="h-2" />
              </div>
            )}

            {/* 导入结果 */}
            {result && (
              <div className="space-y-2">
                {result.successCount > 0 && (
                  <Alert className="border-chart-3/30 bg-chart-3/10">
                    <CheckCircle2 className="h-4 w-4 text-green-600" />
                    <AlertDescription className="text-green-700">
                      成功导入 {result.successCount} 条记录
                    </AlertDescription>
                  </Alert>
                )}

                {result.failCount > 0 && (
                  <Alert className="border-destructive/30 bg-destructive/10">
                    <AlertCircle className="h-4 w-4 text-destructive" />
                    <AlertDescription className="text-destructive">
                      <div className="space-y-1">
                        <p>导入失败 {result.failCount} 条记录</p>
                        {result.errors && result.errors.length > 0 && (
                          <ul className="text-xs space-y-1 mt-2 max-h-32 overflow-y-auto">
                            {result.errors.map((error, index) => (
                              <li key={index} className="text-destructive/80">• {error}</li>
                            ))}
                          </ul>
                        )}
                      </div>
                    </AlertDescription>
                  </Alert>
                )}
              </div>
            )}
          </div>

          {/* 操作按钮 */}
          <div className="flex justify-end gap-2">
            <Button
              variant="outline"
              onClick={handleClose}
              disabled={uploading}
            >
              {result ? '关闭' : '取消'}
            </Button>
            {!result && (
              <Button
                onClick={handleImport}
                disabled={!selectedFile || uploading}
              >
                {uploading ? (
                  <>
                    <Loader2 className="h-4 w-4 animate-spin" />
                    导入中...
                  </>
                ) : (
                  <>
                    <Upload className="h-4 w-4" />
                    开始导入
                  </>
                )}
              </Button>
            )}
          </div>
        </DialogContent>
      </Dialog>
    </>
  )
}