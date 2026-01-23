'use client'

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { codeGeneratorConfigApi } from './codeGeneratorConfig.api'
import type { CodeGeneratorConfig } from './codeGeneratorConfig.api'
import { toast } from 'sonner'
import { defaultQueryConfig } from '@/utils/query-utils'

/**
 * 获取代码生成器配置
 */
export function useCodeGeneratorConfig(options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['codeGeneratorConfig'],
    queryFn: async () => {
      const response = await codeGeneratorConfigApi.getConfig()
      return response.data
    },
    enabled: options?.enabled !== false,
    ...defaultQueryConfig,
  })
}

/**
 * 更新代码生成器配置
 */
export function useUpdateCodeGeneratorConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (config: CodeGeneratorConfig) => codeGeneratorConfigApi.updateConfig(config),
    onSuccess: () => {
      toast.success('配置保存成功')
      queryClient.invalidateQueries({ queryKey: ['codeGeneratorConfig'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '配置保存失败')
    },
  })
}

/**
 * 重置为默认配置
 */
export function useResetCodeGeneratorConfig() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: () => codeGeneratorConfigApi.resetToDefault(),
    onSuccess: (response) => {
      toast.success('已重置为默认配置')
      queryClient.setQueryData(['codeGeneratorConfig'], response.data)
    },
    onError: (error: Error) => {
      toast.error(error.message || '重置默认配置失败')
    },
  })
}