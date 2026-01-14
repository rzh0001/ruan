import { apiClient } from '@/modules/commons/lib/api/client'
import type {
  GenerationOptions,
  GenerationResult,
  BatchGenerationResult,
  BatchGenerateRequest,
  GeneratedFile,
} from './types'

/**
 * 代码生成API服务
 */
export const generationApi = {
  /**
   * 预览代码（仅内容）
   */
  previewCode: (configId: number, options: GenerationOptions) =>
    apiClient.post<Record<string, string>>(`/api/dev/code-generation/preview/${configId}`, options),

  /**
   * 预览代码（包含文件路径）
   */
  previewCodeWithPath: (configId: number, options: GenerationOptions) =>
    apiClient.post<GeneratedFile[]>(`/api/dev/code-generation/preview-with-path/${configId}`, options),

  /**
   * 生成代码
   */
  generateCode: (configId: number, options: GenerationOptions) =>
    apiClient.post<GenerationResult>(`/api/dev/code-generation/generate/${configId}`, options),

  /**
   * 批量生成代码
   */
  batchGenerate: (data: BatchGenerateRequest) =>
    apiClient.post<BatchGenerationResult>('/api/dev/code-generation/generate/batch', data),

  /**
   * 下载生成的代码文件
   */
  downloadCode: (configId: number, options: GenerationOptions) =>
    apiClient.post<Blob>(`/api/dev/code-generation/download/${configId}`, options, {
      responseType: 'blob',
    }),

  /**
   * 批量下载生成的代码文件
   */
  batchDownload: (data: BatchGenerateRequest) =>
    apiClient.post<Blob>('/api/dev/code-generation/download/batch', data, {
      responseType: 'blob',
    }),
}