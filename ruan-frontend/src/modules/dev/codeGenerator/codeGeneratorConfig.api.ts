import { apiClient } from '@/modules/commons/lib/api/client'

/**
 * 代码生成器配置类型
 */
export interface CodeGeneratorConfig {
  // 基本信息配置
  author: string
  
  // 后端配置
  packageName: string
  entityBase: string
  backendRootDir: string
  entityPath: string
  mapperPath: string
  servicePath: string
  controllerPath: string
  
  // 前端配置
  frontendRootDir: string
}

export const codeGeneratorConfigApi = {
  // 获取代码生成器配置
  getConfig: () => 
    apiClient.get<CodeGeneratorConfig>('/api/dev/code-generator-config'),
  
  // 更新代码生成器配置
  updateConfig: (config: CodeGeneratorConfig) => 
    apiClient.put<CodeGeneratorConfig>('/api/dev/code-generator-config', config),
  
  // 重置为默认配置
  resetToDefault: () => 
    apiClient.post<CodeGeneratorConfig>('/api/dev/code-generator-config/reset'),
}