/**
 * 通用导入导出工具函数
 * 提供文件下载、上传等常用功能
 */

import { toast } from 'sonner'

/**
 * 下载文件
 * @param blob 文件数据
 * @param filename 文件名
 * @param mimeType MIME类型
 */
export function downloadFile(blob: Blob, filename: string, mimeType?: string) {
  const url = window.URL.createObjectURL(new Blob([blob], { type: mimeType }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

/**
 * 下载Excel文件
 * @param data 响应数据
 * @param filename 文件名（不含扩展名）
 */
export function downloadExcel(data: BlobPart, filename: string) {
  const blob = new Blob([data], { 
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' 
  })
  const finalFilename = filename.endsWith('.xlsx') ? filename : `${filename}.xlsx`
  downloadFile(blob, finalFilename)
}

/**
 * 验证上传文件
 * @param file 文件对象
 * @param options 验证选项
 */
export interface FileValidationOptions {
  allowedTypes?: string[]
  maxSize?: number // 字节
  maxSizeMB?: number // MB
}

export function validateUploadFile(file: File, options: FileValidationOptions = {}): boolean {
  const {
    allowedTypes = [
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
      'application/vnd.ms-excel'
    ],
    maxSize,
    maxSizeMB = 10
  } = options

  // 验证文件类型
  if (!allowedTypes.includes(file.type)) {
    toast.error('请选择Excel文件（.xlsx或.xls）')
    return false
  }

  // 验证文件大小
  const finalMaxSize = maxSize || (maxSizeMB * 1024 * 1024)
  if (file.size > finalMaxSize) {
    toast.error(`文件大小不能超过${maxSizeMB}MB`)
    return false
  }

  return true
}

/**
 * 生成带时间戳的文件名
 * @param baseName 基础文件名
 * @param extension 扩展名（含点号）
 */
export function generateTimestampFilename(baseName: string, extension: string = '.xlsx'): string {
  const timestamp = new Date().toISOString().split('T')[0]
  return `${baseName}_${timestamp}${extension}`
}