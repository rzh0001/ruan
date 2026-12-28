# 权限系统三段式权限码契约（单一真相源）

> 用户决策（m00209）：scope = 系统性全量修复；permcode = 改注解统一到三段式 + 补种子。
> 本文件是所有权限码改动的唯一权威来源。任何 Controller 注解、SQL 种子、前端权限消费都必须与此表一致。

## 1. 命名规则

三段式：`{模块}:{资源}:{动作}`

- 模块：`system` / `job` / `file` / `dev` / `dashboard`
- 资源：与 `sys_menu.permission_code` 的资源段对齐，采用驼峰，如 `account` / `role` / `dictData` / `jobInfo` / `fileConfig`
- 动作：`view` / `create` / `update` / `delete` / `export` / `count`，以及扩展动作 `logView`（仅 `job:jobLog:logView`，仅授予 admin 角色）、`manage`（V25 种子 `sys:apikey:manage`、**V26 已退役**——API Key 生命周期改为用户自管，不再需要该权限码）
- 举例：`file:config:view`（文件配置-查看，资源为 `config` 而非 `fileConfig`，故第二段是 `config`）、`system:dictData:export`、`job:jobInfo:count`。种子与注解中的码一律用这种三段式，第二段严格取资源前缀表（见第 2 节）。

**禁止**：任何两段式码（如 `user:export`、`job:count`、`dict_data:export`、`loginLog:export`）一律消除。

## 2. 接口 → 权限码映射

标准 CRUD 模式（适用每个资源 Controller）统一映射：

| 接口 | 方法 | 权限码动作 |
|---|---|---|
| `POST` 根路径 create | 创建 | `:create` |
| `DELETE /{id}` remove | 删除 | `:delete` |
| `DELETE /batch` removeBatch | 批量删除 | `:delete` |
| `PUT` 根路径 update | 更新 | `:update` |
| `GET /page` page | 分页 | `:view` |
| `GET /{id}` getInfo | 详情 | `:view` |
| `GET /list` list | 列表 | `:view` |
| `GET /export` export | 导出 | `:export` |
| `GET /count` count | 统计 | `:count` |

### 2.1 system 标准资源（10 个，含 export/count）

| Controller | 资源前缀 | 已有坏码 → 新码 |
|---|---|---|
| SysAccountController | `system:account` | `user:export`→`system:account:export`, `user:count`→`system:account:count` |
| SysRoleController | `system:role` | `role:export`→`system:role:export`, `role:count`→`system:role:count` |
| SysDeptController | `system:dept` | `dept:export`→`system:dept:export`, `dept:count`→`system:dept:count` |
| SysMenuController | `system:menu` | `menu:export`→`system:menu:export`, `menu:count`→`system:menu:count` |
| SysDictController | `system:dict` | `dict:export`→`system:dict:export`, `dict:count`→`system:dict:count` |
| SysDictDataController | `system:dictData` | `dict_data:export`→`system:dictData:export`, `dict_data:count`→`system:dictData:count` |
| SysConfigController | `system:config` | `config:export`→`system:config:export`, `config:count`→`system:config:count` |
| SysPositionController | `system:position` | `position:export`→`system:position:export`, `position:count`→`system:position:count` |
| SysPermissionController | `system:permission` | `permission:export`→`system:permission:export`, `permission:count`→`system:permission:count` |
| SysLoginLogController | `system:loginLog` | `loginLog:export`→`system:loginLog:export`, `loginLog:count`→`system:loginLog:count` |

**额外接口**：
- SysDeptController `GET /tree` → `system:dept:view`
- SysMenuController `GET /tree`, `GET /debug/all`, `GET /debug/enabled` → `system:menu:view`；**`GET /navigation` 不加注解**（导航基础设施，对所有登录用户开放，否则前端侧边栏全空）
- SysDictDataController `GET /tree`, `/tree/{dictCode}`, `/list/{dictCode}`, `/all/grouped`, `/all/grouped/simple`, `/label/*`, `/value/*`, `/exists/*` → `system:dictData:view`；`POST /cache/refresh` → `system:dictData:update`
- SysAccountController `GET /check-login-name`, `GET /check-email` → `system:account:view`（后台账号表单校验，防止任意低权限用户批量枚举账号/邮箱；注册接口自身在 `AuthServiceImpl.register` 内查重，不走这两个接口）

### 2.2 system 关联表资源（4 个，无 export/count）

| Controller | 资源前缀 | create | delete | update | view |
|---|---|---|---|---|---|
| SysRolePermissionController | `system:rolePermission` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |
| SysRoleMenuController | `system:roleMenu` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |
| SysAccountRoleController | `system:accountRole` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |
| SysDataPermissionController | `system:dataPermission` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |

### 2.3 AuthController — 不加权限注解

认证入口全部放行。`POST /reset-password` 保留已有 `@SaCheckRole("admin")`。

### 2.4 job 模块（2 个，标准 9 接口）

| Controller | 资源前缀 | 已有坏码 → 新码 |
|---|---|---|
| JobInfoController | `job:jobInfo` | `job:export`→`job:jobInfo:export`, `job:count`→`job:jobInfo:count` |
| JobLogController | `job:jobLog` | `jobLog:export`→`job:jobLog:export`, `jobLog:count`→`job:jobLog:count` |

**扩展动作（V16 新增，不修改 V1–V15 已发布迁移）**：
- `RuntimeLogController` `GET /api/job/runtime-log`、`GET /api/job/runtime-log/files` → `job:jobLog:logView` + `admin` 角色双门禁（运行日志正文仅超管可看；权限码种子见 `V16__seed_runtime_log_permission.sql`，`V18__adjust_job_menus.sql` 清理历史非 admin 授权，不纳入 V5 的 96 码基线）。

### 2.5 file 模块

**FileController**（`/api/file/sys-file`，用户文件操作，资源前缀 `file:my`）：
- GET download/preview/`/\{id\}`/page/share/list/user/page/user/folder/list/config/default → `file:my:view`
- POST upload/upload/batch/share/user/folder → `file:my:create`
- PUT /user/rename、POST /user/move、POST /user/favorite/* → `file:my:update`
- DELETE /\{id\}、DELETE /share/*、DELETE /user/*、POST /user/batch-delete → `file:my:delete`

**FileConfigController**（`/api/file/sys-file-config`，资源前缀 `file:config`）：
- GET page/list/\{\id\} → `file:config:view`
- POST → `file:config:create`；PUT → `file:config:update`；DELETE /\{id\} → `file:config:delete`

**PublicFileController**（`/api/public/file-share`）：不加注解（`/api/public/**` 已整体放行）。

### 2.6 API Key 管理（全局认证基建，2026-12 新增）

**UserApiKeyController**（`/api/user/apikey`，U2a 起迁移至 `ruan-module-user`，**用户自管**）：
- POST 根路径创建、GET 根路径列表、DELETE `/{id}` 吊销、POST `/{id}/rotate` 轮换、PUT `/{id}/scopes` 改允许的接口权限码、
  GET `/scopes` 当前账户**实际持有且 API Key 可达**的接口权限码列表（含 `code`/`name`/`description`/`domain`/`module`，中文元数据来自 `sys_permission`，供前端选择「接口权限」）
  → **不再需要 `sys:apikey:manage` 权限码**（已移除 `@ApiKeyPermission`，改用 `@RequirePermission`）：任意已登录用户（Sa-Token `checkLogin`）只能管理**自己的** Key；
   行级隔离由 `UserScopeProvider` 强制 `account_id = 当前登录账户`（superAdmin / dataScope=ALL 也不例外；他人 key id 查不到 → 404 语义）。
   旧路径 `/api/sys/apikey` 与旧 `SysApiKeyController` 已移除。
- **API Key 认证的请求不可访问本控制器**：这些端点没有 `@RequirePermission`，`ApiKeyEndpointRegistry` 白名单与 order 95 `RequirePermissionInterceptor` 默认拒绝（403）——API Key 不能管理 API Key 自身。
- 创建 DTO（`UserApiKeyCreateDto`）不含 `accountId`（服务端取当前登录账户）、查询 DTO（`UserApiKeyQueryDto`）不含 `accountId` 过滤（只查自己）。
- 权限码种子仍见 `V25__api_key_auth.sql`（仅 admin 授予），不纳入 V5 的 96 码基线，不计入第 3 节基线清单；
  **`sys:apikey:manage` 权限码已由 V26 退役**：`V26__retire_apikey_manage_permission.sql` 幂等物理删除
  `sys_role_permission`（先）与 `sys_permission`（后）中 `permission_code='sys:apikey:manage'` 的行（V25 文件不改），
  有效契约全集 97 个（基线 96 + V16 `job:jobLog:logView`）。
- **依赖不可用统一 HTTP 503**：吊销/轮换写黑名单失败抛 `BusinessException(503, ...)`，`GlobalExceptionHandler` 对
  `code == 503` 的业务异常返回 HTTP 503（body 仍 `Result{code:503}`），与认证拦截器对 Redis 故障返回的 HTTP 503 语义统一。
- **业务异常 HTTP 状态码统一**：`GlobalExceptionHandler` 将 `BusinessException` 的业务码映射为真实 HTTP 状态码——标准 4xx/5xx 直接映射（400/401/403/404/409/422/500/503 等）；历史非 HTTP 业务码按语义映射（1001/2001→404、1002/2002/4009→409、1003/2003→400、1004→401、1005/1006→403、其余→400），响应体保留原业务码 `Result{code,message}`（如 `REPEAT_REQUEST(4009)` → HTTP 409 + `body.code=4009`）；`BusinessException(503)` → HTTP 503 + `body.code=503`，与认证拦截器对 Redis 故障的 HTTP 503 语义统一。前端 `apiClient` 同时兼容「真实 HTTP 4xx/5xx + JSON」与历史「HTTP 200 + `body.code≠200`」两种响应。
- **并发安全（重要-6）**：`revoke`/`rotate`/`updateAllowedPermissionCodes` 都是**条件更新**（`UPDATE sys_api_key SET ... WHERE id=? AND revoked=0 AND version=?`，并写 `version=version+1` 乐观锁），不再「先读 revoked 再无条件 UPDATE」：
  - 两个并发 `rotate` 只有 `affected==1` 的一方继续写黑名单并签发新 key；另一方条件更新命中 0 行 → 抛 `BusinessException(ErrorCode.CONFLICT=409, "API Key 已被并发轮换或吊销，请刷新后重试")` 并回滚，不产生第二把有效 key；
  - `revoke` 条件未命中（0 行）后必须先用**当前读**（`SELECT ... WHERE id=? FOR UPDATE`，避免 REPEATABLE READ 旧快照）取最新行再判定：行已不存在 → 404；**最新行 `revoked=1` 才按幂等返回**（不重复写黑名单/清缓存）；最新行 `revoked=0`（被并发 `updateAllowedPermissionCodes` 等改了 version/其他字段）→ 抛 `CONFLICT(409, "API Key 已被并发修改，请刷新后重试")`，绝不把未吊销的 key 谎报成功；
  - `updateAllowedPermissionCodes` 条件未命中时同样用当前读复查最新行：已不存在 → 404，已吊销/被并发修改 → 409（不写已吊销行，避免幽灵写入）。
- **个人域强制隔离（U2a）**：`sys_api_key` 是用户个人隐私域表，由 `ruan-module-user` 的 `UserScopeProvider` 以 **STRICT**（`REPLACE + DENY`，`exact:sys_api_key`）注册（U1 范围条件规则）强制注入 `account_id = 当前登录账户`——superAdmin / dataScope=ALL 也不例外，且 provider 条件优先于 legacy 豁免（保留在 `EXEMPT_TABLES` 仅防 provider 未注册时旧链路注入 1=0）。`UserApiKeyServiceImpl.createCheck` 读 `sys_account` 存在性/状态校验走受控内部身份（`SystemContext.callAsInternal`，仅此一处）。认证上下文（API Key 验签查 key）与内部查询在 provider 之前早退，不受过滤。

**认证缓存与失效（重要-2 闭环）**：
- key 元数据 60s 缓存 `apikey:meta:v2:{sha256(key)}`（值 `MetaCacheEntry`，记录写入时的按 key 元数据代际
  `apikey:meta:v2:gen:{sha256(key)}`）；LoginAccount 快照 60s 缓存 `apikey:account:{accountId}`
  （值 `AccountCacheEntry`，记录写入时的全局代际 `apikey:account:gen` 与账号级代际
  `apikey:account:gen:{accountId}`）。
- 失效 = 递增对应代际（`INCR`，O(1) 使旧条目立即失配）：角色/权限/部门/菜单变更统一走
   `SysAccountBizService.clearAllUsersPermissionCache`（递增全局代际）；账号变更走 `clearUserPermissionCache`/
   `SysAccountServiceImpl.updateSuccess`；Key 的接口权限码变更/吊销/轮换走 `UserApiKeyServiceImpl`（递增 meta 代际 + 删除条目）。
  **所有失效在事务提交后（afterCommit / 无事务时立即）执行**，避免「清缓存后、提交前」并发请求把旧快照回填进缓存。
- **代际读写必须同一种序列化**：代际键用 UTF-8 字符串 key + Redis 原生 ASCII 整数（`RedisUtil.incrementOrThrow` /
  `getLongOrThrow` 走模板 keySerializer + `INCRBY`/`GET` 原始字节），**不能**用 `redisUtil.get`（JDK 反序列化器读 ASCII
  整数会抛异常被吞返回 null→0，代际失效失效）。**代际键无 TTL**：是常驻计数器（每账号/每 key 一个整数），过期归零
  会让旧代际条目重新命中，所以不可设 TTL。
- **采样-回填竞态闭环**：读库前先采样代际，写缓存条目带采样代际；写前复核当前代际仍等于采样值，不等或代际读取
  失败则不写缓存（fail-closed）。代际读取失败按未命中处理（不返回可能已失效的旧条目）。
- **账号状态**：`resolveCredential` 缓存命中直接返回缓存凭据（`accountStatus` 仅供参考、**不作为拒绝依据**）、
  `buildLoginAccount` 命中直接返回快照；实时账号状态由拦截器在 **HMAC 验签通过后** 调 `readAccountStatus`
  统一校验一次且为**唯一权威**（`getStatus=1` 才放行；失败 503 与「账号冻结/不存在 401」严格区分）。
- **TTL 60s 仅作失效失败（INCR 异常只告警）时的兜底**。
- 认证顺序：纯头校验（enabled → X-Api-Key 数量/非空/格式 `pk_[0-9a-z]{8,28}` → 混用 → 签名头数量/语法 →
  IP 限流 → timestamp 窗）→ 查 key → revoked/deleted/expires → HMAC 验签 → 吊销黑名单 → 账号状态（实时）→
   nonce SETNX → 端点白名单 → buildLoginAccount → 单 key 限流 → 写属性；**头校验失败前不包装/不读 body**。
- form-urlencoded 参数还原：query string 按独立 URI encoding 解析（默认 UTF-8，可由 `app.apikey.uri-charset` 配置——**Spring 属性绑定（`ApiKeyProperties.uriCharset`）与 JVM 系统属性同名都生效，系统属性优先**，均非法回退 UTF-8），body 按 request charset 解析，二者互不影响。
- **PUT/PATCH/DELETE 的 urlencoded 参数（小项 3）**：这些方法的表单体由 Spring `FormContentFilter`（默认启用，order -9900）解析并包一层；`RepeatableReadRequestWrapper` 对这三个方法**只解析 query、不解析 body**（body 由 FormContentFilter 统一合并），最终 query 在前、body 在后、各一份无重复（不经 FormContentFilter 会二次合并成重复值）。若部署禁用 `spring.mvc.formcontent.filter.enabled`，PUT/PATCH/DELETE 的 body 表单参数不保证可用（**已知边界**）：这类调用应改用 JSON body 或 query 参数。
- **已知边界清单（已声明，不改）**：
  - `ApiKeyRequestWrapperFilter` 在 `CorsFilter` 之前，其早期 413/429/503 响应不带 CORS 头（服务端 API Key 客户端不依赖浏览器 CORS）；
  - multipart + chunked（无 Content-Length）时前置阈值不可用，依赖容器层 `spring.servlet.multipart.max-request-size` 与拦截器约束；
  - 代际键（`apikey:meta:v2:gen:*` / `apikey:account:gen*`）**无 TTL**：是常驻计数器（过期归零会让旧代际条目重新命中），不可设 TTL；
  - `RedisUtil.getLongOrThrow` 对非数字脏值按 0 处理（视为「未初始化代际」，fail-closed 方向：旧代际条目不会因脏值被进一步命中——值为 0 只能匹配写入时也是 0 的条目，等效缓存未命中并回源）；Redis 不可用/执行异常仍抛 `RedisAccessException`（调用方 fail-closed）。

### 2.7 权限注解约定

- `@SaCheckPermission`：Sa-Token 会话权限码（web 链路，经 `SaTokenStpInterface` 从会话权限加载）；
- `@RequirePermission`：全局注解（`com.ruanzh.annotation`），`String value()` 为三段式权限码，读 `LoginAccountContext`
  快照（web 与 API Key 共用，缺快照 fail-closed）；与 `@SaCheckPermission` 同一 handler 只用一种。
  - **superAdmin 通配语义（重要-7）**：账号侧由 `RequirePermissionInterceptor` 判定 =「`LoginAccount.isSuperAdmin()`（roles 含 `admin`，`PermissionLoadServiceImpl` 口径）或权限集合含全串 `"*"`（Sa-Token 通配语义，与 `SaTokenStpInterface` 对超管返回 `["*"]` 一致）→ 放行任意 `@RequirePermission`；否则按权限码字面量比对」。通配只认全串 `*`，不做前缀/子串匹配，**且只作用于账号侧、不穿透 key 侧上限**。
  - **API Key 侧先判上限**：`RequirePermissionInterceptor`(95) 与 Service 层先判 `code ∈ ApiKeyIdentity.allowedPermissionCodes`（严格字面量，超管 `*` 不穿透、空集 fail-closed），再判账号权限；缺 `LoginAccountContext.Snapshot` 或 `ApiKeyIdentity` 一律 403。
  - **API Key 管理改为用户自管（`/api/user/apikey`），不标注 `@RequirePermission`**：任意登录用户管理自己的 Key（行级隔离由 `UserScopeProvider` 强制 `account_id = 当前登录账户`）；`sys:apikey:manage` 权限码已由 V26 退役（V25 种子仍保留、不改 V25；V26 物理删除该码及授权）。
- **API Key 可达端点（带 `@RequirePermission` 的 handler）只接受 `@RequirePermission`**：`ApiKeyEndpointRegistry` 启动扫描时
  强制 `@OperationLog`、遇 `@SaCheckPermission`（含与 `@RequirePermission` 同时标注，类级/方法级）直接 fail-fast，
  提示只使用 `@RequirePermission`（否则白名单通过但权限判定走 Sa-Token 会话，形成绕过路径）。

### 2.8 PM 模块权限码与角色作用域（V28 种子 + V30 细粒度读码）

- **角色作用域** `sys_role.scope`（V28 加列，`VARCHAR(16) NOT NULL DEFAULT 'system'`，存量角色统一回落 `system`，索引 `idx_role_scope`）：
  `system`=系统角色（现有 admin/user 等全局权限）/ `project`=项目角色（PM 模块项目内权限）。两域正交，复用
  `sys_role` + `sys_role_permission` + `sys_permission` 一套基础设施；写 `sys_role_permission` 时校验域约束：
  系统角色只能绑系统域码、项目角色只能绑项目域码（`PermissionDomain`）；账号角色分配拒绝 `scope=project` 角色；
  固定项目角色 `project_owner`/`project_admin`/`project_member` 不可改 `role_code`、不可删。
- **系统域码（scope=system 角色持有，3 个）**：`pm:module:access`（进入项目管理模块、看自己参与的项目）、
  `pm:project:create`（创建项目，创建者自动成为 owner）、`pm:project:manage`（全局项目管理：读/改任意项目设置、
  介入任意项目成员管理；**不含删除项目**——仅 owner 可删；不含项目内任务写操作——需项目角色）。
- **项目域码（scope=project 角色持有，33 个，按 projectId 动态查）**：
  - 任务：`pm:task:read`/`pm:task:create`/`pm:task:comment`/`pm:task:edit`/`pm:task:delete`/`pm:task:verify`；
  - 标准/案例：`pm:standard:read`/`pm:standard:create`/`pm:standard:update`/`pm:standard:delete`、
    `pm:case:read`/`pm:case:create`/`pm:case:update`/`pm:case:delete`；
  - 附件：`pm:attachment:upload`/`pm:attachment:read`/`pm:attachment:delete`；
  - Bad Case：`pm:badcase:read`/`pm:badcase:create`/`pm:badcase:update`/`pm:badcase:delete`；
  - 成员/项目/计划：`pm:member:read`/`pm:member:invite`/`pm:member:approve`/`pm:member:update`/`pm:member:remove`、
    `pm:project:read`（V30）/`pm:project:update`、`pm:plan:read`（V30）/`pm:plan:create`/`pm:plan:update`/`pm:plan:delete`；
  - 任务状态：`pm:task-state:read`（V30，仅查看生效状态列表；状态写操作仍走 `pm:project:update` 或 `pm:project:manage`）。
  - 状态可自由编辑（无状态机、无 `pm:task:transition` 流转码）；`pm:project:update` 属项目域码（非系统域）。
  - 状态推进权限：持有项目域 `pm:task:edit` 时沿用既有口径（默认 `project_member` 仅 `assignee`/`reporter` 可改）；
    未持有 `pm:task:edit` 时，任务执行人（`assignee_id=当前账户`）可凭 `pm:task:verify` 推进自己被分派任务的状态
    （`PUT /api/pm/task/{id}/status` 与 `POST /api/pm/task/{id}/comments-with-status` 的状态动作），不放开其他字段编辑
    （`PUT /api/pm/task/{id}` 仍要求 `pm:task:edit`）；API Key 请求所选路径的权限码均须同时在
    `allowedPermissionCodes` 内。
- **API Key 冷启动项目列表**：`GET /api/pm/project/my-projects`（入口 `pm:module:access` + `@OperationLog`）返回当前
  账户可见项目的最小只读列表（`id/key/name/repoUrl/baseBranch`），不分页、不要求 `projectId`；数据范围与 Web 登录态
  同口径由 `PmProjectScopeProvider` 过滤（普通账户仅成员项目；API Key 超管/管理码放行须同时允许 `pm:project:manage`，
  否则回落成员项目维度）；仅读，不泄露其他项目。原有 `GET /api/pm/project` 对 API Key「必须传 `projectId` 且具备
  `pm:project:read`」的约束不变。
- **默认授权（V28 + V30）**：`admin`（系统角色，`scope=system`）只授予 PM 系统域 3 码
  `pm:module:access`、`pm:project:create`、`pm:project:manage`——项目域码只能由 `scope=project` 的项目角色持有
  （`PermissionDomain` / `SysRolePermissionServiceImpl` 域约束：系统角色只能绑系统域码、项目角色只能绑项目域码）；
  `user` 授予 `pm:module:access` + `pm:project:create`；
  项目角色 `project_owner`（全部项目域码）/`project_admin`（owner 全部除 owner 专属，另含 `pm:project:update`、
  `pm:member:*`、`pm:plan:*`、`pm:task:delete`、`pm:badcase:update/delete`）/`project_member`（全部 read +
  `pm:task:create/comment/edit/verify`、标准/案例增删改、附件上传/读/删、`pm:badcase:create`、`pm:member:read`）；
  V30 新增的 `pm:plan:read`/`pm:task-state:read`/`pm:project:read` 均授予上述三个默认项目角色，不授予系统角色。
- **判权（PRD §5.8.2）**：系统域码进 `LoginAccount.permissions`（`@RequirePermission`/`@SaCheckPermission`）；项目域码由
  `ProjectPermissionService.require(projectId, code)` 按 `pm_project_member → role_id → sys_role_permission`
  动态查（Redis 60s 缓存，成员/角色/账号变更 afterCommit 失效，Redis 故障 fail-closed；无成员/项目已删→404，
  是成员但无码→403）。owner 专属动作（删项目、转让 owner）校验 `role_code=project_owner`。
- **数据权限**：`pm_*` 11 张表由 PM 方言规则 `prefix:pm_*`（`REPLACE + FALLBACK_GLOBAL`，provider
  `PmProjectScopeProvider`，永不返回 null；放行返回 `1 = 1`）按成员项目/项目未删过滤；superAdmin 与
  `pm:project:manage` 持有者放行（API Key 请求须叠加 `pm:project:manage ∈ key.allowedPermissionCodes`，否则回落成员项目维度）；`pm_task_state.project_id IS NULL` 全局模板行可读；
  `pm_project_member`/`pm_project_member_manage` 本人行可读。详见 `docs/PM技术设计.md` §2.2。

## 3. SQL 种子（sys_permission + sys_role_permission）

- 表：`sys_permission` 的 DDL 在 V1（V1:178-199），`permission_code` 有 UNIQUE 约束，`permission_type` 默认 3；**V1 中没有任何 `sys_permission` INSERT**，不要就地修改 V1（会触发 checksum mismatch）。**96 个权限码种子统一定义在 `V5__permission_code_seed.sql`**。
- V5 以 `INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)` 一次性写入 96 条，id 用 `UUID_TO_BIN(UUID())`，`permission_name` 用中文描述；`permission_code` 的 UNIQUE 约束 + `INSERT IGNORE` 保证种子段可重复执行。
- 授权：超管角色 `018cc251-f400-71d7-834f-5e1cc912b79f` 授予**全部 96 个**权限码；普通用户角色 `018cc251-f401-7c58-8b8d-7f32383c0581` 授予**18 个** `:view` 码（只读）。
- 授权 SQL 的实际幂等写法为 `INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id) SELECT UUID_TO_BIN(UUID()), <role_uuid>, p.id FROM sys_permission p WHERE p.permission_code IN (...)`：依赖 `sys_role_permission` 上 `(role_id, permission_id)` 的唯一键 + `INSERT IGNORE` 避免重复运行冲突，**不是** `WHERE NOT EXISTS` 也不是 `ON DUPLICATE KEY UPDATE`。数量由 V5 的 `permission_code IN (...)` 列表精确锁定（admin 96 / user 18）。
- **不要**引入任何 `dev:` 前缀权限码（V2__remove_dev_module.sql 会清理 dev 菜单/权限）。

完整权限码清单（共 96 个）：
- system:account: {create,update,delete,view,export,count} (6)
- system:role: {create,update,delete,view,export,count} (6)
- system:dept: {create,update,delete,view,export,count} (6)
- system:menu: {create,update,delete,view,export,count} (6)
- system:dict: {create,update,delete,view,export,count} (6)
- system:dictData: {create,update,delete,view,export,count} (6)
- system:config: {create,update,delete,view,export,count} (6)
- system:position: {create,update,delete,view,export,count} (6)
- system:permission: {create,update,delete,view,export,count} (6)
- system:loginLog: {create,update,delete,view,export,count} (6)
- system:rolePermission: {create,update,delete,view} (4)
- system:roleMenu: {create,update,delete,view} (4)
- system:accountRole: {create,update,delete,view} (4)
- system:dataPermission: {create,update,delete,view} (4)
- job:jobInfo: {create,update,delete,view,export,count} (6)
- job:jobLog: {create,update,delete,view,export,count} (6)
- file:my: {create,update,delete,view} (4)
- file:config: {create,update,delete,view} (4)

**扩展码（当前有效 1 个 + 历史退役 1 个）**：
- `job:jobLog:logView`（任务日志-查看运行日志，三段式扩展动作 `logView`，由 V16 种子并仅授予 admin）；
- V25 的 "API Key 管理" 权限码（三段式扩展动作 `manage`，V25 种子并仅授予 admin）——**V26 已退役**：`V26__retire_apikey_manage_permission.sql` 按 permission_code 精确匹配物理删除 `sys_role_permission` 与 `sys_permission` 中该码及授权（不改 V25 文件）；API Key 管理改为用户自管 `/api/user/apikey`，登录即可管自己的 Key，不再需要权限码。

均不改写 V5 的 96 码基线。当前契约有效全集 = 基线 96 + 扩展 1（`job:jobLog:logView`）= **97** 个（V25 的 API Key 管理权限码已由 V26 退役，不在有效全集；历史种子过 98 个）。

- **V18 菜单授权**：`sys_role_menu` 对 `job:jobInfo`、`job:jobLog`、`job:runtimeLog` 分别使用独立固定 UUID v7 授权给超管，避免 `INSERT ... SELECT ... WHERE menu_code IN (...)` 共用主键只生效一条。
- **V19 数据字典**：新增 `job_exec_status`，`0=成功`（绿）/`1=失败`（红）；`job_log.status` 使用该字典，禁止复用语义相反的 `YES_NO`。

注：`:view` 类码在 sys_menu.permission_code 中也存在同名字段的场景——sys_permission 表与 sys_menu 是两个独立表，允许同 code 分别存在；`loadUserPermissions` 取并集去重。但为审计清晰，sys_permission 种子仍完整写入全部 96 个码（含 view）。

## 4. 后端逻辑修复

1. **邮箱放行**：`ruan-commons/.../SaTokenConfiguration.java:51` 改 `excludePathPatterns("/api/auth/loginByEmail")` → `"/api/auth/login-by-email"`。
2. **superAdmin 注入**：`PermissionLoadServiceImpl.buildLoginAccount` 中根据 `roles.contains("admin")` 或 `accountType==1` 设置 `loginAccount.setSuperAdmin(true)`。
3. **superAdmin 鉴权放行**：`SaTokenStpInterface.getPermissionList` 中，若 `isSuperAdmin()` 返回 `List.of("*")`（Sa-Token 通配）或直接放行所有注解；`getRoleList` 同理。需确认 `@SaCheckPermission` 在 `*` 下放行——Sa-Token 默认支持 `*` 通配符。
4. **数据权限 CUSTOM**：接线 `hasDataPermission/getAccessibleDataIds`（SysDataPermissionService/Mapper）到实际数据查询链路，超管与 ALL 数据范围放行。
5. **单条主键操作 byId 越权修复**：`ruan-commons/.../RuanDataPermissionDialect.java` 的两个 `StringBuilder` 变体 `prepareAuth`（`String schema, String tableName, ...` 与 `TableInfo, ...`）原本继承父类空实现，导致 `getById`/`updateById`/`deleteById` 等单条主键操作绕过数据权限（列表查询有部门/本人过滤，按主键访问却无过滤）。现已落地注入：向 whereSql 末尾追加 ` AND \`col\` IN (...)`（部门维度）或 ` AND \`owner\` = 'userId'`（SELF_ONLY），权限值以 SQL 字面量内联（UUID 安全）。同时把 `QueryWrapper` 变体从「仅 SELECT 注入」放宽为「INSERT 外均注入」，覆盖 `updateByQuery`/`deleteByQuery` 同类越权。放行规则与查询链路一致（未登录/超管/ALL/表未注册 → 不注入）；**dataScope 为空、SELF_ONLY 缺 userId、部门档位无可用部门时改为注入失败关闭哨兵**（`...0005` / `...0006`），不再静默放行。回归测试：`ruan-commons/src/test/java/com/ruanzh/orm/RuanDataPermissionDialectTest.java`（11 项：含失败关闭、未注册表拒绝、豁免表放行等断言，全绿）。

## 5. 前端修复

- `src/proxy.ts`：白名单含 `/file`、`/test`；Edge 中间件只做 token **存在性初筛**（读 cookie/header，无验签能力），合法性由后端在每个 `/api` 请求上经 Sa-Token 校验，401 时由 `src/lib/client.ts` 清除本地会话并跳转登录。不存在 httpOnly cookie 实现，当前 cookie 由前端写入（SameSite=Lax，30 天）。
- `src/stores/auth.ts` / `src/lib/auth.ts`：消费 `user.permissions`、`user.roles`，暴露 `hasPermission(code)` / `hasRole(code)`；会话唯一源为 zustand persist 的 `auth-storage`，不再写 `localStorage['user']`；登出同步清本地并异步调用 `POST /api/auth/logout`；切部门有请求序号保护，过期响应丢弃。
- 侧边栏/路由：用后端返回的 `menus` + 权限码过滤；按钮级：create/update/delete/export 按 `:xxx` 码控制显示。
- token 存储：token 同时存 `localStorage['token']`（API 客户端读取）与前端写入的 cookie（中间件读取）；用户数据只存 `auth-storage`，跨窗口同步监听其 storage 事件并抑制回写自激。

## 6. 数据权限分层契约（角色能级 + 部门上下文）

> 方案 B 决策：数据权限与功能权限分层，**切部门只改变数据可见范围，不改变功能权限**。

- **功能权限（全局、登录时确定）**：`user.permissions` / `user.roles` / `user.menus` 在登录时由 `PermissionLoadServiceImpl` 加载，来源为角色与菜单，**与会话当前部门无关**。会话级切换部门时不重算，前端菜单/按钮权限码保持不变。
- **数据权限（会话级、切部门重算）**：`sys_account_dept` 支持一个账户多部门；登录时解析默认部门（优先主部门 `is_primary=1`），会话只选中一个部门。`dataScope` / `effectiveDataScope` / `managedDeptIds` / `currentDeptId` 由 `DataScopeMergeService.applyDeptScope` 以选中部门为锚点重算，方言层逐请求从 Sa-Token 会话读取，不缓存。
- **合并规则**（`mergeEffectiveScope`）：超管或任一方为 `ALL(1)` → `ALL`；双方均空 → `SELF_ONLY(4)`（失败关闭，绝不把「未配置」当成全量放行）；其余取 `Math.max(roleScope, deptScope)`——角色能级是「最宽上限」，部门只能在角色允许范围内继续收紧，不能放宽到角色能级之外；`SELF_ONLY(4)` 优先于 `CUSTOM(5)`，避免数字比较把本人范围放大成自定义授权集合。例：角色 `DEPT_AND_CHILD(2)` + 部门 `DEPT_ONLY(3)` → `DEPT_ONLY(3)`。
- **CUSTOM(5)**：最终档位为 CUSTOM 时加载 `sys_data_permission` 的部门级授权，并与当前会话部门（含后代）**取交集**；无授权或无交集时注入失败关闭哨兵，查询为空。
- **存量兼容**：`sys_account.dept_id / position_id / data_scope` 三列保留作为回退来源。迁移脚本 V4 只回填显式配置过的 2~5 档，`1(ALL)/NULL` 落成 NULL 走继承，避免默认值放大权限。
- **Flyway 契约**：已发布迁移 V1 不得就地修改（会触发 checksum 校验失败）；权限码种子统一放在新增迁移 `V5__permission_code_seed.sql`（新增 96 条权限码种子 + admin 全量授权 + user 的 18 个 view 授权；V1 中并无 sys_permission INSERT），V4 只负责方案 B 结构变更与数据回填。V4 现作为**新库基线**保持内容不变。迁移顺序为 V1 → V2 → V3 → V4 → V5 → V6 → V7。对已应用过**草稿 V4** 的环境：须先 `flyway repair` 刷新 V4 的 checksum，否则 Flyway 会在 V4 处 checksum mismatch 而根本跑不下去；但 `flyway repair` **只刷新校验和，不会让已经 success 的草稿 V5 / V6 重跑**（草稿 V5 若少码会永久缺权限码，草稿 V6 的加固逻辑也不会再执行）。因此"repair 后再执行 V6"对已 success 的迁移无效：要么删除 `flyway_schema_history` 中 V5/V6 的成功记录让 Flyway 重新执行，要么（**推荐**）直接靠 `V7__permission_reconcile.sql` 幂等收敛——V7 在 SQL 中写死 96 码，补齐 sys_permission 种子 + admin/user 授权，并重复 V6 的幂等加固，在已应用最终 V5/V6 的库上为 no-op。V6 为幂等加固：用 information_schema + 动态 SQL 把 `sys_account_dept.data_scope` 中非 2~5（含旧 DEFAULT 1 复制来的 ALL）与 NULL 收紧为 NULL，补齐 idx_ad_account / idx_ad_dept / idx_position_dept 与 V3 三索引，缺列时补 `sys_position.dept_id/data_scope`。
- **范围条件规则（强制扩展点，个人域 / 项目域）**：`RuanDataPermissionDialect` 按**表模式**注册规则（`registerScopeCondition(ScopeRule)` / 对称 `unregisterScopeCondition(rule)`），不再有 `supports()`——「哪些表归它管」由规则声明。接口 `ScopeConditionProvider{ QueryCondition buildCondition(QueryTable table, LoginAccount account) }` 只剩条件构造。每条 `ScopeRule` = `pattern` + `provider` + `ScopeMode` + `ScopeNullPolicy`：
  - **表模式**：只支持 `exact`（`exact:表名`）与 `prefix`（`prefix:前缀*`，如 `user_*`），不做 glob、不开放正则；**解析与匹配两侧统一归一**：去 schema/反引号（`db.sys_api_key` / `` `db`.`sys_api_key` `` → `sys_api_key`）+ trim + 小写，再校验只允许 `[a-z0-9_*]`（非法字符/空白/分号/连字符 → **明确报错**，不再出现「注册不报错但永远不命中」的静默死规则）；**拒绝全表通配 `*`、拒绝 `**`（直接报错，不静默归一）**。exclude 同样归一/校验（只精确表名、不支持通配）。
  - **优先级**：`exact` 优先于 `prefix`；**prefix 之间不允许相互重叠**（互为前缀的两个 prefix 在 `freezeScopeConditionRules()` 启动 fail-fast，不是「最长 prefix 胜出」）。同表只取一条规则，不隐式叠加多条（需要多层叠加用一个 `COMBINE` provider 内部组合）。注册时重复 pattern 报错。
  - **exclude**：`registerScopeConditionExclude(表名)` 单独 API（只精确表名、不带 provider/mode、不支持通配）；与 exact 冲突启动报错；**只抑制 prefix**（exact 优先）；被排除表回落全局 legacy 链（非超管 dept/owner/未注册表 `1=0`，超管/ALL 放行，EXEMPT 照旧），**exclude 不等于公开/豁免**。
  - **启动冻结**：启动时打印规则清单（pattern/mode/nullPolicy/provider/exclude），`freezeScopeConditionRules()` 后注册/登记 exclude 直接报错（`unregister`/显式管理仅测试用）。`ScopeConditionRegistryConfiguration` 在 `SmartInitializingSingleton` 时冻结、`DisposableBean` 关闭时解锁（同 JVM 二次 Spring 上下文可重新注册）。
  - **模式**：`REPLACE`（provider 条件接管该表，**不再叠加 dept/owner**，超管/ALL 也必须注入）或 `COMBINE`（先算 legacy 条件——超管/ALL 的 legacy 为 null——再 AND provider 非空条件；超管/ALL 仍受 provider 约束，想放行由 provider 返回 null）。
  - **null 语义**：`FALLBACK_GLOBAL`（provider 返回 null → 回落 legacy，PM 等允许超管例外的场景）/`DENY`（null/空渲染/异常 → `1=0`，超管/ALL 也不放行）。个人域 `UserScopeProvider` 只能注册 **STRICT**（`REPLACE + DENY`，exact `sys_api_key`）且 provider 永不返回 null。
  - **明确区分**：未命中 / excluded → 走 legacy（主表）；provider 返回 null → 按 nullPolicy；provider 抛异常 → fail-closed `1=0` + warn（不向上抛）。
  - **JOIN / 别名**：`prepareAuth(QueryWrapper)` 逐表范围 = 主表（`CPI.getQueryTables`）+ 全部 JOIN 表（`CPI.getJoinTables`），含自连接多个别名；按实际 `QueryTable` 别名注入 `alias.col`（provider 用 `QueryColumn(table,"col")` 构造，单条路径无别名渲染 `col`）。JOIN 表只应用 provider 条件；legacy 的 dept/owner 仍只处理主表（不引入未注册表 `1=0` 副作用）。
  - **契约边界**：只覆盖 MyBatis-Flex 的 `QueryTable`/`QueryColumn` 结构化 SQL（主表、JOIN、自连接别名）。`QueryWrapper.where("EXISTS (SELECT ... FROM 个人表)")` 子查询字符串、原生 `@Select`/XML/`JdbcTemplate` **不经过 provider**；`SystemContext.isInternalQuery`、认证上下文早退（provider 之前）。internal 只限可信系统代码，不得包业务读取。**个人域表 DAO 必须全部走 QueryWrapper/BaseMapper 结构化查询**（`NativeSelectGuardTest` 门禁，U2 加裸 SQL 扫描门禁）。
  - **单条主键路径**（getById/updateById/deleteById 的 `StringBuilder` 变体）：无参数绑定，provider 条件必须渲染为不含 `?` 的内联字面量（`RawQueryCondition`）；安全字面量 helper `ScopeSqlLiterals`（UUID `UNHEX(REPLACE('uuid','-',''))`、字符串转义、时间格式化、数值/标识符校验）。渲染含 `?`/为空/抛异常 → **fail-closed `1=0` + warn**。
  - **插入回填边界**：`INSERT` 不随 `user_*` 通配隐式回填 `account_id`；个人域实体按**精确实体**（`UserOwnedEntity`）注册 `InsertListener`（或服务层显式装配），强制覆盖客户端传入的 `account_id`（= 当前登录账户），无登录上下文 fail-closed。个人域表**禁止 UPDATE/DELETE 改 `account_id` 归属**。
  - **个人域 STRICT + 启动校验**（u2a 复审修订）：`sys_api_key` **已从 `EXEMPT_TABLES` 移除**（只保留在 `AUTH_METADATA_TABLES` 认证白名单里，API Key 验签照旧）；`UserDataPermissionConfig` 以 STRICT（`REPLACE + DENY`）注册 `exact:sys_api_key`，并在启动完成后断言该 STRICT 规则存在 + 扫描所有 `@Table` 的 `UserOwnedEntity` 子类逐表要求有 STRICT exact 规则（缺失/非 STRICT → 启动失败）；规则缺失时 legacy 下非超管对 `sys_api_key` fail-closed `1=0`（不再全员放行）。
  - **防御纵深**（即便 provider 规则缺失）：`UserApiKeyServiceImpl` 的 `updateAllowedPermissionCodes`/`markRevokedConditionally` 的 `UpdateChain` WHERE 显式带 `account_id = 当前登录账户`；`reloadForUpdate` 当前读（内部身份）同样带 `ACCOUNT_ID`；`requireExisting` 读取后再校验归属（不一致 → 404）。`UserOwnedInsertListener` 强制覆盖客户端传入的 `account_id`（不信任入参）、无登录上下文 fail-closed（内部上下文写入个人域会抛异常，符合设计）。
  - **新建个人域表**：继承 `UserOwnedEntity` 的新表**必须同步注册 STRICT（`REPLACE + DENY`）exact 规则**（`UserDataPermissionConfig` 启动扫描校验会拒绝漏注册）；INSERT 回填不随 `user_*` 通配隐式作用于所有表，按精确实体/服务层显式装配。
  - 本轮 commons 落地扩展点；个人域 `UserScopeProvider` 由 `ruan-module-user` 以 STRICT 注册（`exact:sys_api_key`，`UserDataPermissionConfig`）。回归测试：`ruan-commons/src/test/java/com/ruanzh/orm/ScopeConditionProviderTest.java` 与 `ruan-module-user` 的 `UserScopeProviderTest` / `UserScopeProviderSqlPathTest` / `UserDataPermissionSpringContextTest` / `UserOwnedInsertListenerDispatchTest` / `UserScopeRuleStartupValidationTest` / `UserOwnedEntityRuleScanTest` / `UserApiKeyAccessMockMvcTest` / `UserScopeProviderSqlPathTest`。
- **前端切换契约**：`POST /api/auth/switch-dept` 返回刷新后的 `LoginAccount`；前端写回 store（唯一源 `auth-storage`）后按 queryKey 失效业务数据缓存（保留 `navigation-menu` / `sysDict` / `sysDictData` / `dictData` / `sysMenu` 等静态数据），避免 TanStack Query staleTime 导致看到旧部门数据；连续切换只接受最后一次响应，登出后到达的响应直接丢弃。

## 7. 验收标准

- 全项目 0 个两段式 `@SaCheckPermission` 码。
- 所有 96 个权限码在 sys_permission 表有种子、有超管授权。
- 邮箱登录可匿名访问；超管可访问所有接口。
- `mvn test` 与前端 `npm run build` 通过。
