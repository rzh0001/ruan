/**
 * 通用导入导出工具函数
 * 提供文件下载、上传等常用功能
 */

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

/** 返回 true 表示通过，返回字符串为错误提示（由 FilePicker 统一提示） */
export function validateUploadFile(file: File, options: FileValidationOptions = {}): string | true {
  const {
    allowedTypes = [
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
      'application/vnd.ms-excel'
    ],
    maxSize,
    maxSizeMB = 10
  } = options

  if (!allowedTypes.includes(file.type)) {
    return '请选择Excel文件（.xlsx或.xls）'
  }

  const finalMaxSize = maxSize ?? maxSizeMB * 1024 * 1024
  if (file.size > finalMaxSize) {
    const limitMB = finalMaxSize / (1024 * 1024)
    return `文件大小不能超过 ${Number.isInteger(limitMB) ? limitMB : limitMB.toFixed(2)}MB`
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