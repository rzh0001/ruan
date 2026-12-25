'use client'

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'

import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import { defaultQueryConfig } from '@/utils/query-utils'
import type {
  ApiKeyPermissionOption,
  UserApiKeyCreateDto,
  UserApiKeyCreatedVO,
  UserApiKeyQuery,
  UserApiKeyScopesDto,
  UserApiKeyVO,
} from './apiKey.types'

/** 查询键前缀：API Key 列表/可达权限列表统一失效时用。 */
export const API_KEY_QUERY_KEY = 'userApiKeys'
/** 账户可达接口权限列表查询键。 */
export const API_SCOPES_QUERY_KEY = 'userApiKeyScopes'

/**
 * 用户 API Key 自管 API（登录用户只能操作自己的 Key）。
 *
 * 响应经 apiClient 拦截器解包：`Result{code,message,data}` → 返回对象带 `data` 字段。
 * 端点均无 `@RequirePermission`，API Key 认证的请求访问会被 403；未登录 401。
 */
export const apiKeyApi = {
  /** 列表（分页，仅当前登录账户的 Key；只返回公开元数据，不含 secret）。 */
  getPage: (params: UserApiKeyQuery) =>
    apiClient.get<Page<UserApiKeyVO>>('/api/user/apikey', { params }),

  /** 创建（归属当前登录账户）：secret 仅此一次返回，响应 Cache-Control: no-store。 */
  create: (data: UserApiKeyCreateDto) =>
    apiClient.post<UserApiKeyCreatedVO>('/api/user/apikey', data),

  /** 吊销（置 revoked=1，仅当前账户的 key；他人 key → 404）。 */
  revoke: (id: string) => apiClient.delete<void>(`/api/user/apikey/${id}`),

  /** 轮换：新建一行并立即吊销旧行，新 secret 仅一次返回。 */
  rotate: (id: string) => apiClient.post<UserApiKeyCreatedVO>(`/api/user/apikey/${id}/rotate`),

  /** 改允许的接口权限码上限（仅当前账户的 key；写入校验 ⊆ 账户实际可达码）。 */
  updateAllowedPermissionCodes: (id: string, allowedPermissionCodes: string[]) =>
    apiClient.put<UserApiKeyVO>(`/api/user/apikey/${id}/scopes`, {
      allowedPermissionCodes,
    } satisfies UserApiKeyScopesDto),

  /** 当前账户实际持有且 API Key 可达的接口权限码列表（含中文名/描述/分组）。 */
  getAvailablePermissions: () => apiClient.get<ApiKeyPermissionOption[]>('/api/user/apikey/scopes'),
}

/** 列表查询（分页 + 名称模糊）。 */
export function useApiKeyPage(params: UserApiKeyQuery) {
  return useQuery({
    queryKey: [API_KEY_QUERY_KEY, 'page', params],
    queryFn: () => apiKeyApi.getPage(params),
    ...defaultQueryConfig,
  })
}

/** 账户可达接口权限列表（含中文名/描述/分组；可能为空）。 */
export function useAvailablePermissions() {
  return useQuery({
    queryKey: [API_SCOPES_QUERY_KEY],
    queryFn: () => apiKeyApi.getAvailablePermissions(),
    ...defaultQueryConfig,
  })
}

/** 统一错误提示：优先展示后端返回的中文 message。 */
function showError(error: unknown, fallback: string) {
  const message = error instanceof Error && error.message ? error.message : fallback
  toast.error(message)
}

/** 创建 API Key（成功后刷新列表）。 */
export function useCreateApiKey() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: UserApiKeyCreateDto) => apiKeyApi.create(data),
    onSuccess: () => qc.invalidateQueries({ queryKey: [API_KEY_QUERY_KEY] }),
    onError: (error) => showError(error, '创建 API 密钥失败'),
  })
}

/** 吊销 API Key（成功后刷新列表）。 */
export function useRevokeApiKey() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => apiKeyApi.revoke(id),
    onSuccess: () => {
      toast.success('API 密钥已吊销')
      return qc.invalidateQueries({ queryKey: [API_KEY_QUERY_KEY] })
    },
    onError: (error) => showError(error, '吊销失败'),
  })
}

/** 轮换 API Key（成功后刷新列表）。 */
export function useRotateApiKey() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => apiKeyApi.rotate(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: [API_KEY_QUERY_KEY] }),
    onError: (error) => showError(error, '轮换失败'),
  })
}

/** 修改允许的接口权限码（成功后刷新列表）。 */
export function useUpdateApiKeyAllowedPermissionCodes() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, allowedPermissionCodes }: { id: string; allowedPermissionCodes: string[] }) =>
      apiKeyApi.updateAllowedPermissionCodes(id, allowedPermissionCodes),
    onSuccess: () => {
      toast.success('接口权限已更新')
      return qc.invalidateQueries({ queryKey: [API_KEY_QUERY_KEY] })
    },
    onError: (error) => showError(error, '保存接口权限失败'),
  })
}
