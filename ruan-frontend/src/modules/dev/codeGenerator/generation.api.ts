import { apiClient } from '@/modules/commons/lib/api/client'
import type {
  GenerationOptions,
  GenerationResult,
  BatchGenerationResult,
  PreviewRequest,
  GenerateRequest,
  BatchGenerateRequest,
} from './types'

/**
 * 代码生成API服务
 */
export const generationApi = {
  /**
   * 预览代码
   */
  previewCode: (data: PreviewRequest) =>
    apiClient.post<Record<string, string>>('/api/dev/code-generator/preview', data),

  /**
   * 生成代码
   */
  generateCode: (data: GenerateRequest) =>
    apiClient.post<GenerationResult>('/api/dev/code-generator/generate', data),

  /**
   * 批量生成代码
   */
  batchGenerate: (data: BatchGenerateRequest) =>
    apiClient.post<BatchGenerationResult>('/api/dev/code-generator/batch-generate', data),

  /**
   * 下载生成的代码文件
   */
  downloadCode: (configId: number, options: GenerationOptions) =>
    apiClient.post<Blob>('/api/dev/code-generator/download', {
      configId,
      options,
    }, {
      responseType: 'blob',
    }),

  /**
   * 批量下载生成的代码文件
   */
  batchDownload: (configIds: number[], options: GenerationOptions) =>
    apiClient.post<Blob>('/api/dev/code-generator/batch-download', {
      configIds,
      options,
    }, {
      responseType: 'blob',
    }),
}