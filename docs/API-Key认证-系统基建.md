# API Key 认证（系统基建）

> 归属：**全局认证基建，不属于项目管理（PM）模块**。供所有需要 agent/机器身份认证的场景复用。
> 相关文档：AI 任务平台 PRD（业务权限模型、PM 模块接入示例）；ruan 现有 Sa-Token / 数据权限体系。
> 日期：2026-12-25 ｜ 状态：v1.0（方案 E：端点白名单 + 三段式权限码上限）

## 说明

API Key 只做一件事：**证明"这个请求代表哪个 sys_account"**。它不赋予任何业务权限——账号的系统角色/项目角色/数据权限由各业务模块自己的权限体系决定。验签通过后走"请求级身份贯通"，不建 Sa-Token 会话。

---

## 1. 认证方案（key + secret + HMAC 签名）

**为什么 key+secret**：单 key 是"持有即身份"，泄露即冒充；key(public 标识)+secret(private 凭据)+HMAC 签名让 **secret 永不裸传网络**——客户端用 secret 对请求签名，服务端验签，抓包也拿不到 secret。key 作为公开标识天然用于审计定位"哪把 key"。

**凭据组成**
- **key（public）**：如 `pk_8f3a1b2c`（中性前缀，非 PM 专属），公开标识，可进日志/代码，用于查库、审计；
- **secret（private）**：如 `sk_<随机>`，熵 ≥256bit，仅创建时展示一次，库里只存 hash，永不传输；
- 一把 key 绑定一个 `sys_account.id` 与一组允许的三段式接口权限码（`allowed_permission_codes`，空集表示不允许任何接口）。

**sys_api_key 表**（全局基建）
```sql
CREATE TABLE sys_api_key (
  id           BINARY(16) NOT NULL COMMENT '主键UUIDv7',
  account_id   BINARY(16) NOT NULL COMMENT '绑定的sys_account.id',
  name         VARCHAR(100) NOT NULL COMMENT 'Key名称/用途',
  `key`        VARCHAR(32) NOT NULL COMMENT '公开标识，如pk_8f3a1b2c；格式 pk_[0-9a-z]{8,28}',
  secret_hash  VARCHAR(64) NOT NULL COMMENT 'hex(SHA-256(secret))，64位小写hex，不存明文',
  allowed_permission_codes JSON NOT NULL DEFAULT ('[]') COMMENT 'API Key 允许的三段式接口权限码',
  scopes       JSON NOT NULL DEFAULT ('[]') COMMENT '【已废弃】旧技术白名单，恒写[]，不复用/不解析/不参与判定',
  last_used_at DATETIME NULL COMMENT '最后使用时间（节流更新，见 §4）',
  expires_at   DATETIME NULL COMMENT '过期时间，NULL=永不过期',
  revoked      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否吊销（业务状态，与 deleted 分工）',
  created      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by   BINARY(16) NULL,
  updated      DATETIME NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by   BINARY(16) NULL,
  version      BIGINT NOT NULL DEFAULT 0,
  deleted      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常 1=已删除',
  delete_time  BIGINT NOT NULL DEFAULT 0 COMMENT '删除时间戳（唯一键差分）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_api_key_key (`key`),
  KEY idx_sys_api_key_account (account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API Key(key+secret认证)';
```
> key **字符串永不复用**：退役只靠 `revoked=1` / `expires_at`，唯一键不含 delete_time（历史审计按 key 可归属）。

**请求头与签名协议（钉死编码）**
- 头：`X-Api-Key: <public key>`、`X-Api-Signature: <hex小写HMAC>`、`X-Api-Timestamp: <unix毫秒>`、`X-Api-Nonce: <≥128bit随机hex>`；
- 密钥派生：客户端 `k = SHA-256(secret)` 得到 32 字节原始 key，签名 `HMAC-SHA256(k, canonical)`；服务端从库取 `secret_hash`（64 hex）→ **hex decode 回 32 字节** 作 HMAC key 验签；签名输出 hex 小写；比较用 `MessageDigest.isEqual`（先校验 hex 长度/合法性）；
- canonical 串：`METHOD + "\n" + path(规范化,不含query) + "\n" + canonicalQuery + "\n" + timestamp + "\n" + nonce + "\n" + bodyHash`；
  - canonicalQuery：参数按 name 字典序、同名按 value 序，`URLEncoder` 编码（空格=`%20`），无 query 用空串；重复/空值参数按规则排序后拼接；
  - bodyHash：
    - JSON/form：SHA-256(raw body)，空 body 用 `SHA-256("")` 固定值；**服务端在拦截器前用 `ContentCachingRequestWrapper` 包装（带大小上限，超限 413），保证验签后 controller 仍可读请求体**；
    - **multipart/form-data（上传）**：**不签 raw multipart body**——`bodyHash = SHA256(canonicalMultipartMeta)`，canonicalMultipartMeta 覆盖**全部非文件字段**（按 name 排序 `name=value`）与**每个文件**（`fieldName + "\n" + filename + "\n" + size + "\n" + SHA256(file)`，多文件按 fieldName 排序），覆盖所有字段与文件；chunked/无 Content-Length 时以实际流长度校验且受大小上限约束；
    - **服务端校验机制（写死）**：在 Spring multipart 解析之后、Controller 之前（参数解析器/ControllerAdvice 或过滤器缓冲临时文件请求体，内存/临时文件上限可配、超限 413），对已解析 MultipartFile 与字段重算 canonicalMultipartMeta 比对；禁止 preHandle 边读流边校验却让 controller 读空流；
- 服务端校验顺序：解析头 → 凭据混用判定（见 §2）→ 查 key（内部身份，见 §2）→ revoked/deleted/expires → timestamp ±5min → nonce 按 key 隔离 Redis SETNX（TTL ≥ 2×窗口，10–15min；**Redis 故障与 nonce 重复必须区分**：故障返回 503、重复返回 401，不得吞掉故障原因）→ 重算 HMAC 恒定时间比对 → 建身份。

---

## 2. 请求级身份贯通（A 方案）

**问题（已核实 ruan 现行代码）**：`LoginAccountContextInterceptor`（order 90）preHandle 固定 `clear()` 后 `resolveAndBind()`；`@SaCheckPermission`/`SaTokenUtils`/`OperationLogAspect` 依赖 Sa 登录态；数据权限方言对未登录查询注入 `1=0`。所以：① 不建 Sa 会话、仅写 ThreadLocal 不够；② **引导期查 key/账号/权限必须显式内部身份**。

**请求处理链**
1. `ApiKeyInterceptor`（order 85）：
   - **凭据混用判定（全载体）**：同一请求若同时出现 `X-Api-Key` 与任一用户 token 载体（`Authorization: Bearer`、`token` 头、cookie `token`、query 参数 token）→ 401；重复/空值 `X-Api-Key` 头 → 401；带了非法 key 不得 fallback 到 web 链（必须 401 终止）；
   - **认证上下文引导（方案 C：不借用"内部查询"标记）**：查 `sys_api_key` → 查 `sys_account` → `permissionLoadService.buildLoginAccount(sysAccount)` 全包在 `SystemContext.callAsAuthentication(...)` 里（见下方"认证上下文设计"）；`finally` 清理认证上下文；
   - 校验顺序（写死，与 §1 一致）：解析头/全载体混用/重复值校验 →（认证上下文内）查 key + 账号/status → revoked/deleted/expires → timestamp ±5min → nonce 防重放 → 重算 HMAC 验签（失败 401）→ 端点白名单（失败 403，见 §3）→ `buildLoginAccount` → 写请求属性 `API_KEY_IDENTITY`/`AUTH_TYPE=apikey`/`API_KEY_PUBLIC`；**不调用 StpUtil.login**；
   - 单测回归：非超管普通成员/agent 首请求能通过 key 校验（防引导期 1=0）。
2. `LoginAccountContextInterceptor`（order 90，改造）：preHandle 先 `clear()`；若存在 `API_KEY_IDENTITY` → `LoginAccountContext.bind(快照)` 返回 true（不调 resolveAndBind）；否则原逻辑。`resolve()` 保持只读 Sa 会话，不读请求属性。
3. `SaInterceptor`（order 100，改造）：通过 `RequestContextHolder` 取请求属性，存在 `API_KEY_IDENTITY` 直接放行；否则 `StpUtil.checkLogin()`。注意 CORS 预检/OPTIONS 不误伤。
4. `MustChangePasswordInterceptor`（order 110）：apikey 请求读请求属性跳过（现实现是 `StpUtil.isLogin()`=false 自然放行，显式跳过需读属性）。
5. `afterCompletion`（order 90）：`LoginAccountContext.clear()`；85 阶段拒绝时未 bind 快照，无泄漏。

**鉴权职责边界（认证层 vs 业务层）**
- 认证层（本基建）：证明身份 + 端点白名单 + key 侧权限码上限；**不判业务权限**；
- 业务层（各模块）：`@RequirePermission` 系统域准入码判定 + 项目/数据权限 + 细粒度规则；
- `@RequirePermission` 是全局注解（`String value()` 三段式权限码，读 `LoginAccountContext` 快照，web 与 apikey 共用）；API Key 请求先判 `code ∈ key.allowedPermissionCodes`（超管 `*` 不穿透），再判账号权限，缺快照或 `ApiKeyIdentity` 一律 403；与 `@SaCheckPermission` 同一 handler 只用一种。

**必须改造的读身份入口（逐类，含内部守卫）**
| 类 | 改法 |
|---|---|
| `SaTokenConfiguration` | 注册 ApiKeyInterceptor(85)、SaInterceptor lambda 读请求属性放行 apikey |
| `LoginAccountContextInterceptor` | apikey bind 快照、不覆盖 |
| `LoginAccountContext` | 增 `bind(Snapshot)`；`resolve()`/`get()` 不变 |
| `SaTokenUtils` | 全部读方法（`getLoginAccount/getLoginIdAsUuid/getLoginAccountId/hasPermission/hasAnyPermission/hasRole/hasAnyRole/getAccessibleDeptIds/isDeptLeader/getDataScope/getDeptId/canAccessDept`）**优先读快照，且内部 `StpUtil.isLogin()` 守卫也要改为快照优先**（否则快照已 bind 却仍 return false）；写会话方法 `updateLoginAccount/clearPermissionCache` 对 apikey 禁止调用 |
| `BaseController.isLogin()` | 改为快照优先（apikey 可达端点可能调用） |
| `RuanDataPermissionDialect.loadLoginAccount()` | 无快照时回退 StpUtil 不变；order 85 只写请求属性 + 用 `AUTH_CONTEXT` 放行元数据查询，快照在 order 90 bind 后才生效，方言运行时快照已存在 |
| `OperationLogAspect` | `currentOperator()` 优先读快照；写 `authType`（统一取 `AUTH_TYPE` 请求属性，web 无属性时 Sa device default→web）、`apiKey`（取 `API_KEY_PUBLIC`，web 为 NULL）、`traceId`（MDC）；见 §5 |
| `SaTokenStpInterface` | 无需改（仅 web 链路） |
**认证上下文设计（方案 C，ruan 全局基建改造）**

`finishLogin` 用 `SystemContext.callAsInternal` 是借用"定时任务/内部查询"标记绕过匿名 1=0，语义不精确。方案 C 给"认证期查询"一等公民身份，且与"内部查询"平级但**更收窄**：

1. `SystemContext` 新增 `AUTH_CONTEXT` ThreadLocal（与 `INTERNAL_QUERY` 独立，支持嵌套、`finally` 恢复、`clear()` 同步清理、**不跨线程/不 propagate**）：`callAsAuthentication(Supplier<T>)` / `runAsAuthentication(Runnable)` / `isAuthentication()`。
2. **方言改造顺序（写死，基于 ruan 现码）**：`INSERT` 早退 → `isInternalQuery()` 早退（保留在最前，让 `SysConfigServiceImpl.getConfigValue` 这类嵌套 internal 仍生效）→ **`isAuthentication()` 逐表判定（在 `!isLoggedIn()` 之前！）** → `!isLoggedIn()` 注入 1=0 → `loadLoginAccount`。
   - **伪代码（绕过两个早退 gate：`!isLoggedIn()` 与 `loginAccount==null`）**：`prepareAuth`：`INSERT→return; if(isInternalQuery()) return; if(isAuthentication()){ 遍历 QueryTables：白名单表跳过、非白名单表加 1=0；注入并 return; } if(!isLoggedIn()){ 注入 1=0; return; } loadLoginAccount(); if(loginAccount==null){ 注入 1=0; return; } ...`；`appendSingleRowAuth` 同理在 `!isLoggedIn()` 前插 auth 分支；
   - **逐表判定，不得在 `prepareAuth(QueryWrapper)` 顶层直接 return**（顶层放行会把 join 的业务表一起放过，是安全漏洞）；认证分支独立走 auth-aware 逐表循环，常规路径仍走 `buildQueryAuthCondition` / `buildSingleRowAuthCondition`：表在 `AUTH_METADATA_TABLES` 白名单→跳过条件；不在→仍注入 `1=0`；单测覆盖 auth+单表白名单通过/非白名单 1=0/join 含业务表 1=0；
3. **`AUTH_METADATA_TABLES` 白名单（按 `buildLoginAccount`/`finishLogin` 实际 QueryWrapper 链路逐表核对）**：`sys_api_key`、`sys_account`、`sys_account_dept`（**关键：`DataScopeMergeService` 走 QueryWrapper 查它，漏了会让普通部门用户 managedDeptIds 为空、数据范围回落 SELF_ONLY**）、`sys_role`、`sys_role_permission`、`sys_permission`、`sys_dept`、`sys_position`；`sys_data_permission` 现走原生 @Select 旁路方言、暂不必列；`sys_config` 由嵌套 internal 放行、不必列；**新增认证期 QueryWrapper 查询必须同步评审并更新白名单**；
4. 适用范围：`ApiKeyInterceptor` 与 `AuthServiceImpl.finishLogin`（**仅包住查账号/buildLoginAccount/写 sys_account 等 DB 段，会话建立与事件发布放到上下文外以缩小特权窗口**）改用 `callAsAuthentication`；`AuthServiceImpl` 其余认证入口（register:83、登录账号查询:148、激活:160、邮箱登录查询:204）**暂留 `callAsInternal`**（涉及 register/activate 的更多表如 sys_password_history，迁移白名单另行评审）；定时任务/启动初始化仍用 `callAsInternal`；
5. 安全边界：`callAsAuthentication` 只能由认证入口调用；认证上下文内禁止请求参数驱动的业务查询（静态/集成门禁扫描 `StpUtil` 直调 + 非白名单 QueryWrapper 表）；
6. 单测回归：① 普通部门用户登录后 managedDeptIds/dataScope 与纯 web 登录一致；② API Key agent 首请求通过 key 校验；③ 认证上下文查业务表仍 1=0；④ 嵌套 internal 生效；⑤ 异常后 `AUTH_CONTEXT` 清理。


---

## 3. API Key 端点白名单 + 权限码上限（方案 E）

- **注册机制（以 `@RequirePermission` 为锚）**：`ApiKeyEndpointRegistry`（`SmartInitializingSingleton`）启动时按 Bean 名 `requestMappingHandlerMapping` 扫描全部 handler，收集带 `@RequirePermission`（方法级或类级）的端点及注解声明的权限码。启动 fail-fast 校验：带 `@RequirePermission` 的 handler **必须**带 `@OperationLog`、**禁止**带 `@SaCheckPermission`（含类级/方法级）、注解码不得为空白；未提供则抛 `IllegalStateException` 启动失败。
- **匹配规则**：`ApiKeyInterceptor`(85) 用 Spring 已匹配的 `HandlerMethod` 查 `ApiKeyEndpointRegistry.isAllowed(Method)`，**不按原始 requestURI 字符串匹配**（防尾斜杠/编码/`..`/matrix param 绕过）；未注册端点一律 403（默认拒绝）。`RequirePermissionInterceptor`(95) 对 `AUTH_TYPE=apikey` 且无 `@RequirePermission` 的端点一律 403（守住 `/api/user/apikey/**` 六端点，API Key 不能管理自身）。
- **权限码上限（key 侧先判）**：`ApiKeyInterceptor` 把 `allowedPermissionCodes` 写入 `ApiKeyIdentity`；order 95 先判 `code ∈ key.allowedPermissionCodes`（严格字面量，超管 `*` 不穿透、空集 fail-closed），再判账号权限（允许 superAdmin / 全串 `*`）；Service 层（`ProjectPermissionService` 的 `require`/`hasPermission`/`requireProjectOwner`/`hasSystemPermission` 及 BizService 绕过分支）同口径先判 key 侧；缺 `LoginAccountContext.Snapshot` 或 `ApiKeyIdentity` 一律 403。
- **冷启动可见项目与任务状态推进**：`GET /api/pm/project/my-projects`（`@RequirePermission(pm:module:access)` + `@OperationLog`）返回当前账户可见项目的最小只读列表（`id/key/name/repoUrl/baseBranch`），API Key 与 Web 登录态同口径由 `PmProjectScopeProvider` 过滤（仅成员项目；API Key 超管/管理码放行须 key 显式允许 `pm:project:manage`，否则回落成员项目维度），不要求 `projectId` 也不额外要求 `pm:project:read`；原 `GET /api/pm/project` 对 API Key「必须传 `projectId` 且具备 `pm:project:read`」的约束不变。任务状态推进在项目域 `pm:task:edit` 之外允许「任务执行人 + `pm:task:verify`」，API Key 所选路径的权限码须同时在 `allowedPermissionCodes` 内，且不放开 `PUT /api/pm/task/{id}` 等字段编辑。
- **账户可达码派生（不写死名单）**：`GET /api/user/apikey/scopes` 返回当前账户实际持有且 API Key 可达的码列表（`code`/`name`/`description`/`domain`/`module`，中文元数据来自 `sys_permission`）：
  - 系统域集合 = `ApiKeyEndpointRegistry.usedPermissionCodes()`（`@RequirePermission` 运行期实际使用的码，当前 2 个：`pm:module:access`、`pm:project:create`）∩ `PermissionLoadServiceImpl.loadUserPermissions(accountId)` ∩ `sys_permission(permission_type=3 AND status=1)`；
  - 项目域集合 = `PmPermissionCodes.PROJECT_CODES`（33 个 `pm:*` 动作码，含 `pm:plan:read`/`pm:task-state:read`/`pm:project:read`）∩ 账户所有有效项目的角色权限并集 ∩ `sys_permission(permission_type=3 AND status=1)`；与系统域 2 码合计最多 35 个可达码，`pm:project:manage` 不在可授予码内；UI 明示「跨项目并集上限，实际还受目标项目角色权限约束」。
  - 超管展示具体码、不展示 `*`；创建/修改写入校验 `allowedPermissionCodes ⊆ 账户实际可达码`（超管同样校验），禁止 `*`/旧 5 组粗码/菜单码/未持有码；空集 `[]` 表示不允许任何接口（fail-closed）。
- **存储与缓存**：`sys_api_key.allowed_permission_codes JSON NOT NULL DEFAULT ('[]')`，旧 `scopes` 保留列恒写 `[]`、注释标废弃、不复用/不解析/不参与判定；缓存键升级为 `apikey:meta:v2:{sha256(key)}` 且 `ApiKeyCredential.serialVersionUID=2L`，沿用 `apikey:meta:v2:gen` 代际失效，旧条目立即失配；反序列化失败/无集合按空集 fail-closed 403。

---

## 4. 密钥治理与缓存

- **编码**：secret_hash = 64 位小写 hex；HMAC key = hex decode 后的 32 字节；签名输出 hex 小写；key 格式 `pk_[0-9a-z]{8,28}`；nonce ≥128bit hex；
- **吊销即时性（统一一条路径）**：每请求内部身份查表拿 key 元数据（§2），并走短 TTL 缓存（`key → 元数据`，60s，键 `apikey:meta:v2:{sha256(key)}`）；吊销时置 `revoked=1` 并写 Redis 黑名单（键 `apikey:revoked:{sha256(key)}`，TTL 与 key 的 expires_at 一致；`expires_at IS NULL` 时永不过期并随 key 清理）；校验时缓存命中也查黑名单，命中即 401；**吊销写 Redis 失败时 fail-closed（拒绝该 key 所有请求并告警）**；**本方案选：短 TTL 缓存 + revoke 黑名单**；
- **buildLoginAccount 缓存**：`(account_id) → LoginAccount` Redis 60s，角色/权限/账号 status 变更联动 `clearUserPermissionCache` 钩子清缓存；Redis 故障 fail-closed；
- **last_used_at**：节流更新（>60s 才写库），避免每请求写放大；
- **限流**：`RedisUtil.incrementWithExpire` 是**固定窗口计数**（非滑动窗口），按 key/account/IP 计数；**认证前按 IP 限流**（IP 用 `IpUtil` 取，只信可信代理后的转发头）防 key 探测打满 DB；默认可配置阈值：单 key 100次/min、单 IP 200次/min，超限 429 并带 `Retry-After`；Redis 故障 fail-closed；
- **异常告警**：长期不用突然活跃、异地 IP、高频验签失败、nonce 重放突增。

---

## 5. 审计字段与 Key 生命周期

- **操作审计加三列（迁移 + 索引）**：`sys_operation_log` 增 `auth_type VARCHAR(16)`、`api_key VARCHAR(32)`、`trace_id VARCHAR(64)`（迁移片段见下）；`SysOperationLog` 实体/DTO/查询接口的前端筛选同步；
- **auth_type 单一来源（本轮定）**：apikey 拦截器写请求属性 `AUTH_TYPE=apikey`；web 不新增拦截器，审计切面按「`AUTH_TYPE` 属性 > Sa device 映射（default→web）」取值；**`email` 枚举删除**（email 登录与普通登录共用 doFinishLogin，不单独打标，统一记 web）；
- **三列迁移片段**：`ALTER TABLE sys_operation_log ADD COLUMN auth_type VARCHAR(16) NULL COMMENT '认证方式', ADD COLUMN api_key VARCHAR(32) NULL COMMENT 'API Key公开标识', ADD COLUMN trace_id VARCHAR(64) NULL COMMENT '链路追踪号'`，对 `api_key`、`trace_id` 建普通索引（随 `V1__init_full.sql` 建表）；
- **@OperationLog 覆盖**：所有 apikey 可达端点必须带 `@OperationLog`（否则调用不留审计），作为基建约束 + 门禁测试；
- **Key 生命周期接口**：`POST /api/user/apikey`（创建，secret 仅此一次返回，响应 `Cache-Control: no-store`，禁止入日志/审计 params）、`GET /api/user/apikey`（列表，仅显 key 前缀/元数据）、`DELETE /api/user/apikey/{id}`（置 `revoked=1`，不物理/逻辑删）、`POST /api/user/apikey/{id}/rotate`（**新建一行、生成新 `pk_` + 新 `sk_`，旧行置 `revoked=1` 立即吊销**，新 secret 仅此一次返回；沿用 key 字符串永不复用约束）、`PUT /api/user/apikey/{id}/scopes`（改允许的接口权限码 `allowedPermissionCodes`）、`GET /api/user/apikey/scopes`（账户实际可达接口权限及中文元数据）；任意登录用户自管自己的 Key（行级隔离由 `UserScopeProvider` 强制 `account_id = 当前账户`），不需要 `sys:apikey:manage`；创建时校验绑定账号存在且状态正常，写入校验 `⊆ 账户实际可达码`；不写 sys_login_log（agent 无登录会话语义）。

---

## 6. 验收用例（14 条）

1. 签名向量：给定 secret/canonical 串，验签通过；改任一字段失败；
2. HMAC 编码：hex decode 后 32 字节作 key，与客户端一致；
3. 时间窗：`|now - timestamp| <= 300000ms`（边界含）通过、超出 401；
4. nonce 重放：同 key+nonce 二次请求 401；Redis 故障 503（非 401）；
5. 凭据混用：X-Api-Key + Bearer/token 头/cookie/query 任一同时出现 → 401；
6. multipart 上传：canonicalMultipartMeta（全字段+每文件摘要）一致且大小合规通过；字段篡改/文件摘要不一致/超大拒绝；controller 仍能读文件流；
7. 认证上下文回归：非超管 agent 首请求通过 key 校验（AUTH_CONTEXT 仅放行 AUTH_METADATA_TABLES 白名单）；认证上下文内查业务表仍被 1=0 拦截；finishLogin 迁移到 callAsAuthentication 后普通登录回归通过；
8. 端点白名单：未注册端点 403、路径变形（尾斜杠/编码/..）不能绕过；
9. 审计三列落库：auth_type/api_key/trace_id 正确写入，web 请求 api_key 为 NULL；
10. 限流/吊销：超阈值 429（带 Retry-After）、吊销后黑名单命中 401、写 Redis 失败 fail-closed、last_used_at 节流符合预期。
11. 上传字段篡改：等长修改 multipart 表单字段（如 projectId）被拒；多文件/单文件摘要一致通过且 controller 可读。
12. JSON/form body 可重放：验签后 controller 读到完整 body，超限 413。
13. AUTH_TYPE 来源：web 记 web、apikey 记 apikey、email 登录记 web、api_key 列 web 为 NULL。
14. `ApiKeyEndpointRegistry` 启动契约：`@RequirePermission` 必须有 `@OperationLog`、禁 `@SaCheckPermission`；未标注端点不进白名单。

> 状态：v1.0（方案 E 定稿落地：端点白名单 + 账户可达三段式权限码上限；`sys_api_key` 结构随 `V1__init_full.sql` 全量终态建立）。
