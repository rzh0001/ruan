import { apiClient } from '@/modules/commons/lib/api/client'

/**
 * 代码生成器配置类型（与数据库字段名保持一致）
 */
export interface CodeGeneratorConfig {
  // 基本信息配置
  author: string
  
  // 后端配置（字段名与数据库保持一致）
  packageName: string        // 包名
  entityBase: string         // 实体基类
  backendRootDir: string     // 后端根目录
  entityPath: string         // 实体类路径
  mapperPath: string         // Mapper路径
  servicePath: string        // Service路径
  controllerPath: string     // Controller路径
  
  // 前端配置
  frontendRootDir: string    // 前端根目录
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