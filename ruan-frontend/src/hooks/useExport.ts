import { useCallback } from 'react'
import { downloadExcel, generateTimestampFilename } from '@/utils/import-export'
import { toast } from 'sonner'

/**
 * 统一导出逻辑 Hook
 * 封装下载 Excel / toast 反馈等重复逻辑
 */
export function useExport(
  exportFn: () => Promise<{ data: BlobPart }>,
  entityName: string,
) {
  return useCallback(async () => {
    try {
      const response = await exportFn()
      const filename = generateTimestampFilename(`${entityName}数据`, 'xlsx')
      downloadExcel(response.data, filename)
      toast.success('导出成功')
    } catch (error) {
      const message = error instanceof Error ? error.message : '未知错误'
      toast.error(`导出失败: ${message}`)
    }
  }, [exportFn, entityName])
}
