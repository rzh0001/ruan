/**
 * 用户个人域 API Key 类型定义（与后端 UserApiKeyVO / UserApiKeyCreatedVO / UserApiKeyCreateDto 对齐）。
 *
 * - 响应经 apiClient 拦截器解包：`Result{code,message,data}` → `{ ...response, data }`，调用方读 `res.data`。
 * - 自管：任意登录用户只能看到/管理自己的 Key（后端 UserScopeProvider 强制 account_id = 当前登录账户）。
 */

/** 列表 / 详情 / 改 scope 响应（不含 secret）。 */
export interface UserApiKeyVO {
  id: string
  accountId: string
  name: string
  /** 公开标识 pk_...（可进日志/审计，非 secret） */
  key: string
  /** 技术白名单 scope 列表；可为空数组 */
  scopes: string[]
  /** 最后使用时间；可能为 null */
  lastUsedAt?: string | null
  /** 过期时间；null/空 = 永不过期 */
  expiresAt?: string | null
  /** 是否吊销：0=正常，1=已吊销 */
  revoked: number
  /** 创建时间 */
  created?: string
}

/** 创建 / 轮换响应：secret 仅此一次返回（响应 Cache-Control: no-store）。 */
export interface UserApiKeyCreatedVO {
  id: string
  accountId: string
  name: string
  key: string
  /** secret 明文 sk_...（仅此一次返回，禁止落日志/审计） */
  secret: string
  scopes: string[]
  expiresAt?: string | null
  created?: string
}

/** 创建请求：归属当前登录账户（不接受 accountId）。 */
export interface UserApiKeyCreateDto {
  /** 名称（必填、trim，≤100） */
  name: string
  /** 技术白名单 scope 列表（可空） */
  scopes?: string[]
  /** 过期时间（可空 = 永不过期）；格式 yyyy-MM-dd HH:mm:ss（后端 LocalDateTime） */
  expiresAt?: string | null
}

/** 列表查询参数（只查自己的 Key，不接受 accountId 过滤）。 */
export interface UserApiKeyQuery {
  pageNum?: number
  pageSize?: number
  /** 名称模糊匹配 */
  name?: string
}

/** 修改 scope 请求。 */
export interface UserApiKeyScopesDto {
  scopes: string[]
}
