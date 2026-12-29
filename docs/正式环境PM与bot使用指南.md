# 正式环境 PM 与 bot 使用指南

> 面向正式环境（NAS 10.0.0.27）的项目管理（PM）使用者与 5 个 bot。规则入口见 `AGENTS.md`，API Key 协议细则见 `docs/API-Key认证-系统基建.md`。

## 1. 环境与入口

| 项 | 地址 / 值 |
|---|---|
| Web 管理后台 | `http://10.0.0.27:8805` |
| 后端 API | `http://10.0.0.27:8804`（健康检查 `http://10.0.0.27:8804/api/auth/health`） |
| 后台应用 | `ruan-admin`（默认落地 `/dashboard`） |
| 项目管理应用 | `pm-workspace`（`/pm`，默认落地 `/pm/project`） |

- 人员使用 Web 登录：`admin` 的**初始口令**由部署注入 `BOOTSTRAP_ADMIN_PASSWORD`，仅用于首次初始化及首次登录强制改密前；首次改密后当前口令只以数据库为准，`.env` 中的初始口令不会再覆盖已存在的 admin 账号。部署浏览器冒烟与日常登录使用 deploy-watch bot 家目录的 `prod_admin_credentials.json`（0600，字段 `LOGIN_NAME` / `PASSWORD`，可选 `BASE_URL`）；admin 改密后必须同步原子更新该文件并保持 0600，不得把口令写入日志、报告或 item。其他人员使用各自账号。
- bot 的 Web 登录使用凭据文件中的 `loginName` / `password`，接口登录为 `POST /api/auth/login`，请求体 `{"loginName":"...","password":"..."}`，响应中的 `accessToken` 作为 Web 载体使用。浏览器登录后若落到 `/dashboard` 显示「未授权访问」属预期（5 个 bot 没有 `dashboard:view`），通过左上角应用切换器进入「项目管理」即可到达 `/pm/project`。
- 机器调用使用 API Key HMAC 签名（见第 5 节），不能与 `Authorization: Bearer`、`token` 头、cookie `token` 或 query `token` 混用；同一请求混用直接 401。API Key 请求也不适用于前端页面（`/api/system/apps`、`/api/system/sys-menu/navigation` 等未标注 `@RequirePermission` 的端点会 403）。
- 正式环境部署与生产库操作一律由光头强执行；生产库默认不得触碰，仅在 owner 明确批准后重建。
- 正式环境以 `SPRING_PROFILES_ACTIVE=platform` 运行（非 prod）：`V2__bot_init.sql` 含 5 个 bot 种子，`prod` profile 的 `ProdBotSeedGuard` 检测到 5 个 bot 账号会 fail-fast（guard 未关闭）。当前生产库已按 owner 批准从空库执行 V1→V2 并初始化 5 bot 凭据，正式环境使用 `platform` profile + 环境变量注入数据源/Redis；V3 为待部署增量迁移。
- `platform` profile 的安全边界（当前正式环境为内网 `10.0.0.27:8804/8805` 直连）：`springdoc.api-docs` 与 `springdoc.swagger-ui` 默认开启；`app.email.mock-enabled` 默认 `true`，现有正式 compose 设置的 `EMAIL_MOCK` 不是该属性的覆盖变量，当前实际仍开启；`app.register.auto-activate` 默认 `false`；CORS 仅由 `CORS_ALLOWED_ORIGINS` 注入，未注入时默认只放行 `http://localhost:8815` / `http://127.0.0.1:8815`（同源页面经 8805 代理不受影响）；`TRUSTED_PROXIES` 默认为空，不解析代理转发头。关闭项需分别注入 `SPRINGDOC_API_DOCS_ENABLED=false`、`SPRINGDOC_SWAGGER_UI_ENABLED=false` 与 `APP_EMAIL_MOCK_ENABLED=false`；CORS 与可信代理需显式注入 `CORS_ALLOWED_ORIGINS`、`TRUSTED_PROXIES`。正式环境若扩大为跨域、反向代理或非内网访问，必须先完成上述安全配置再开放；不得将当前内网默认值直接暴露到公网。

## 2. 生产库重建与 5 bot 账号初始化

- 迁移目录只保留 `V1__init_full.sql`（全量终态）、`V2__bot_init.sql`（5 个 bot 账户占位与 `user` 角色绑定）与 `V3__drop_pm_project_base_branch.sql`（仅 `DROP COLUMN pm_project.base_branch`）。旧 V1..V31 历史库与重置版 V1 的 checksum 不兼容，禁止在旧库上 `flyway repair` 或直接套用重置版 V1。
- 生产库只有在 owner 明确批准后才由光头强重建：从空库按 V1 → V2 → V3 执行，再运行 `scripts/init-test-bot-credentials.sh` 初始化 5 个 bot 的登录口令与 API Key 凭据；默认不得触碰生产库。当前正式环境已按该口径完成重建（Flyway V1+V2 success），并以 `platform` profile 运行；V3 待本需求验收合入后由光头强部署时执行（不可逆，执行前备份）；旧 V1..V31 库不能直接套用。
- `V2__bot_init.sql` 只创建 5 个 bot 账户（`bot_zongzhi`、`bot_laoba`、`bot_reviewer`、`bot_tester`、`bot_deploy`，系统角色均为 `user`，口令为不可登录占位 `!BOT_PASSWORD_UNSET!`）与角色绑定，不包含明文凭据、API Key、项目、任务或通知种子。
- 凭据初始化脚本：
  - 生成 5 个随机 16 位登录口令（BCrypt）与 5 把 API Key 的随机 secret，凭据写入指定路径的 JSON 文件（本地/测试默认 `${TMPDIR:-/tmp}/ruan-bot-credentials.json`，生产使用 `--output /vol2/ruan-prod/prod_bot_credentials.json`），文件权限固定 0600；
  - 输出结构：`generatedAt` 与 `bots[]`，每个 bot 含 `loginName`、`password`、`apiKey`、`apiSecret`；
  - 数据库口令只从环境变量 `MYSQL_PWD` 读取，不接受命令行口令；不打印明文凭据；拒绝把凭据文件写入仓库目录；输出文件已存在时默认拒绝覆盖（需 `--force` 或更换 `--output`）；
  - 脚本按固定公开 key（`pk_zongzhi0001`、`pk_laoba000001`、`pk_reviewer001`、`pk_tester000001`、`pk_deploy000001`）创建或轮换 `secret_hash` 与权限码，库里只存 `hex(SHA-256(secret))`。
  - 脚本本身不做生产目标拦截（只校验数据库连通、`MYSQL_PWD`、输出目录不在仓库内）；默认只用于本地/测试新建库，生产仅在 owner 明确批准后由光头强显式指定生产目标执行。

生产凭据文件位置（均为 0600，不打印、不进代码/日志/报告/item）：

| 凭据 | 位置 | 说明 |
|---|---|---|
| 5 bot 凭据 | NAS `/vol2/ruan-prod/prod_bot_credentials.json`；本机副本在 deploy-watch bot 家目录的 `prod_bot_credentials.json` | `bots[]`，含 `loginName`/`password`/`apiKey`/`apiSecret` |
| admin 凭据 | `deploy-watch` bot 家目录的 `prod_admin_credentials.json`（0600，`LOGIN_NAME`/`PASSWORD`/可选 `BASE_URL`） | 首次改密前初始口令来自 NAS `/vol2/ruan-prod/.env` 的 `BOOTSTRAP_ADMIN_PASSWORD`；首登强制改密后当前口令以数据库为准，须同步维护该文件；部署浏览器冒烟默认使用该文件 |
| 旧 `prod_pm_credentials.json` | deploy-watch bot 家目录 | 旧 `bot_deploy` 口令凭据，已失效，不再用于冒烟或调用 |

正式环境已实测 5 个 bot 的 Web 登录成功，`bot_deploy` 使用 API Key 调用 `GET /api/pm/project/my-projects` 返回 200。

凭据文件只在受控终端由部署/使用者程序读取，禁止用 `cat`/`echo` 输出到终端记录、日志、报告、item 或代码；不得提交到仓库。读取方式示例：

```python
import json

with open("/path/to/ruan-bot-credentials.json", encoding="utf-8") as fp:  # 权限 0600
    creds = json.load(fp)
bot = next(b for b in creds["bots"] if b["loginName"] == "bot_zongzhi")
# 仅使用 bot["loginName"] / bot["password"] / bot["apiKey"] / bot["apiSecret"]，不要打印
```

凭据初始化或轮换后，如后端已经启动，需重启后端，或清理 Redis 中 `apikey:meta*`、`apikey:account*` 相关缓存（含 `:gen` 代际键）；key 元数据与账号快照缓存默认 60s TTL。

## 3. 5 个 bot 的权限码口径

| bot | 定位 | 权限码数 | 允许的接口权限码 |
|---|---|---:|---|
| `bot_zongzhi` | 总助 / 项目创建者 | 35 | `pm:module:access`、`pm:project:create` + 33 个项目域权限码（计划、任务、验收标准、案例、BadCase、附件、成员邀请/审批/管理；不含 `pm:project:manage`） |
| `bot_laoba` | 老八 / 开发实现 | 11 | `pm:module:access`、`pm:project:read`、`pm:plan:read`、`pm:task-state:read`、`pm:task:read`、`pm:badcase:read`、`pm:member:read`、`pm:task:create`、`pm:task:edit`、`pm:task:comment`、`pm:task:verify` |
| `bot_reviewer` | 挑剔的阮老师 / 只读评审 | 8 | `pm:module:access`、`pm:project:read`、`pm:plan:read`、`pm:task-state:read`、`pm:task:read`、`pm:badcase:read`、`pm:member:read`、`pm:attachment:read` |
| `bot_tester` | 测试小妹 / 测试验证 | 9 | `pm:module:access`、`pm:project:read`、`pm:plan:read`、`pm:task-state:read`、`pm:task:read`、`pm:badcase:read`、`pm:member:read`、`pm:task:comment`、`pm:task:verify` |
| `bot_deploy` | 光头强 / 部署只读确认 | 4 | `pm:module:access`、`pm:project:read`、`pm:task:read`、`pm:member:read` |

权限判定顺序：API Key 只代表一个 `sys_account`，本身不授予业务权限；请求先要求端点已登记且 API Key 的 `allowedPermissionCodes` 字面量包含该端点所需权限码（超管 `*` 不穿透），再要求账号具备该权限码，最后在项目内校验项目角色权限（如 `pm:task:create`、`pm:member:invite`）。API Key 访问未标注 `@RequirePermission` 的端点一律 403（包括通知中心 `/api/notification/**`、`/api/user/apikey/**`、`/api/system/apps` 与导航接口）。

## 4. 正式环境 PM 使用流程

### 4.1 打开项目管理

1. 用 admin 或已授权人员账号登录 Web（`http://10.0.0.27:8805`）。
2. 点击左上角应用切换器，选择「项目管理」，进入 `/pm/project`。
3. bot 如需浏览页面，用凭据文件中的 `loginName` / `password` 登录 Web；首落 `/dashboard` 的「未授权访问」属预期，同样通过应用切换器进入项目管理。API 调用（第 5 节）不需要走 Web 登录。

### 4.2 创建真实项目并成为 owner

由总助 `bot_zongzhi` 通过正规 API 创建正式项目，创建成功后自动成为该项目唯一 `project_owner`（项目角色），并复制全局任务状态模板：

```http
POST /api/pm/project
Content-Type: application/json

{
  "key": "RUAN",
  "name": "Ruan 平台",
  "description": "Ruan 正式项目",
  "repoUrl": "https://github.com/rzh0001/ruan.git",
}
```

`key` 为 1–16 位字母/数字，作为工作项编号前缀；`name` 必填；`repoUrl` 可空（RUAN-2 起已移除 `baseBranch` / `pm_project.base_branch`）。创建项目需要系统域 `pm:project:create`（仅 `bot_zongzhi` 在 5 个 bot 中具备），且 API Key 的 `allowedPermissionCodes` 必须包含该码。

### 4.3 邀请其余 bot 为项目成员

- owner/项目管理员可邀请成员：`POST /api/pm/project/{projectId}/invites`，请求体 `accountId`（被邀请 bot 的 `sys_account.id`）、`targetRoleId`（项目角色 ID，不能是 `project_owner`）、`expiresAt`（必填，格式 `yyyy-MM-dd HH:mm:ss`）、可选 `message`；需要 `pm:member:invite`（`bot_zongzhi` 具备）。
- 被邀请 bot 同意：`PUT /api/pm/join-request/{id}/decision`，请求体 `{"version": <当前版本>, "status": "approved"}`（由被邀请账户调用）。
- 也可由非成员申请加入 `POST /api/pm/project/{projectId}/join-requests`，由 owner/管理员通过 `PUT /api/pm/join-request/{id}/decision` 审批；申请通过时 `targetRoleId` 可选，不传默认 `project_member`。
- V1 固定的项目角色 ID：`project_owner` = `018cc251-f430-7000-8000-000000000001`、`project_admin` = `018cc251-f430-7000-8000-000000000002`、`project_member` = `018cc251-f430-7000-8000-000000000003`；邀请默认使用 `project_member`。
- V2 固定的 bot 账户 ID：`bot_zongzhi` = `018cc251-f600-7000-8000-000000000001`、`bot_laoba` = `018cc251-f600-7000-8000-000000000002`、`bot_reviewer` = `018cc251-f600-7000-8000-000000000003`、`bot_tester` = `018cc251-f600-7000-8000-000000000004`、`bot_deploy` = `018cc251-f600-7000-8000-000000000005`。
- 典型配置：`bot_zongzhi` 为唯一 `project_owner`；`bot_laoba`、`bot_reviewer`、`bot_tester`、`bot_deploy` 按需邀请为 `project_member`（需要项目管理员能力时再授予 `project_admin`）。转让 owner 使用 `PUT /api/pm/project/{projectId}/owner`（仅当前 owner，事务内完成旧 owner→admin、新 owner→owner）；删除项目仅 owner。

### 4.4 任务协作与验收流转

- 创建任务：`POST /api/pm/task`，必填 `projectId`、`type`（`epic|story|task|bug|subtask`）、`title`；可带 `status`（默认 `backlog`，须属于项目生效状态）、`description`、`priority`（1–5）、`assigneeId`、`parentId`、`planId`、`estimate` 与初始 `standards`（验收标准及 `cases`）。任务编号由 `pm_project.num_seq` 事务计数器分配，并写一条 `system` 活动。需要 `pm:task:create`。
- 查看任务：`GET /api/pm/task?projectId=<项目ID>&pageNum=1&pageSize=20`；任务详情 `GET /api/pm/task/{id}`；Agent 上下文包 `GET /api/pm/task/{id}/context`（字段为 `task`、`standards`（含 `cases`）、`project`、`plan`、`activities`（最近 50 条）、`attachments`、`badCases`、`checklistBadCases`）。
- 推进任务：`PUT /api/pm/task/{id}/status`（`status` + `version` 必填）或 `POST /api/pm/task/{id}/comments-with-status`（评论、改状态、勾选验收标准、验收证据同一事务；顶层 `version` 仅在改 `status` 时必填，`standards[]` 每项带自己的 `version`，纯评论/附件不填顶层 `version`；任一乐观锁命中 0 行返回 409）。状态自由编辑、无流程机与 DoD 硬门禁；权限按实际动作判定：评论需 `pm:task:comment`，改状态需 `pm:task:edit` 或任务执行人 + `pm:task:verify`，验收标准/证据需 `pm:task:verify`。
- 评论：`POST /api/pm/task/{id}/comments`（`note` 或 `attachmentIds` 至少一项非空）。
- 验收：在任务详情页或通过 API 确认验收标准、测试案例与证据；owner 验收通过后再走代码合并与正式部署流程（见 `docs/项目经验与规范.md` 标准自动化流程）。

真实业务闭环示例：`bot_zongzhi` 用 API Key 创建 `RUAN` 项目并成为唯一 owner → 邀请 `bot_laoba`（开发）、`bot_reviewer`（只读评审）、`bot_tester`（测试）、`bot_deploy`（只读确认）为 `project_member` → `bot_zongzhi` 创建任务并写验收标准/测试案例 → `bot_laoba` 创建/编辑任务、评论并提交实现结果 → `bot_reviewer` 只读查看任务上下文与附件做 review → `bot_tester` 评论并勾选验收/记录测试结果 → 人在 Web 端 `/pm/project`、`/pm/task` 查看与验收。

## 5. API Key 认证与 HMAC 调用

协议细则以 `docs/API-Key认证-系统基建.md` 为准，本节给出可直接照做的调用方式。

### 5.1 请求头与签名

- `X-Api-Key`：凭据文件中的 `apiKey`（公开标识，如 `pk_...`）；
- `X-Api-Signature`：`HMAC-SHA256(k, canonical)` 的 64 位小写 hex，其中 `k = SHA-256(apiSecret)` 的 32 字节原始摘要；
- `X-Api-Timestamp`：Unix 毫秒时间戳，服务端允许 ±5 分钟；
- `X-Api-Nonce`：≥128bit 随机 hex（例如 `secrets.token_hex(16)`），同 key 下不可重复；
- `canonical` 串（逐行拼接）：

```text
METHOD
path
canonicalQuery
timestamp
nonce
bodyHash
```

- `path` 为规范化后的请求路径（不含 query）；`canonicalQuery` 为参数按 name 字典序、同名按 value 序排序，UTF-8 编码且空格为 `%20`，无 query 为空串；`bodyHash` 为原始请求体字节的 SHA-256 hex（空 body 为固定值 `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`）。multipart 上传不签 raw body，按 `canonicalMultipartMeta` 计算，详见 `docs/API-Key认证-系统基建.md`。
- 请求不得同时携带 `X-Api-Key` 与 `Authorization: Bearer` / `token` 头 / cookie `token` / query `token`；混用返回 401。签名错误、时间超窗、nonce 重放同样 401；端点未登记或权限码不足返回 403。

### 5.2 curl 示例（读取可见项目）

```bash
CRED="${RUAN_BOT_CREDENTIALS:-/path/to/ruan-bot-credentials.json}"   # 权限 0600，仓库外
BOT="bot_zongzhi"
BASE="http://10.0.0.27:8804"

read -r API_KEY API_SECRET < <(python3 - "$CRED" "$BOT" <<'PY'
import json, sys
data = json.load(open(sys.argv[1], encoding="utf-8"))
bot = next(b for b in data["bots"] if b["loginName"] == sys.argv[2])
print(bot["apiKey"], bot["apiSecret"])
PY
)

METHOD="GET"
PATH_ONLY="/api/pm/project/my-projects"
QUERY=""
BODY=""
TS="$(python3 -c 'import time; print(int(time.time()*1000))')"
NONCE="$(python3 -c 'import secrets; print(secrets.token_hex(16))')"
BODY_HASH="$(printf '%s' "$BODY" | python3 -c 'import hashlib,sys; print(hashlib.sha256(sys.stdin.buffer.read()).hexdigest())')"
CANONICAL="$(python3 - "$METHOD" "$PATH_ONLY" "$QUERY" "$TS" "$NONCE" "$BODY_HASH" <<'PY'
import sys, urllib.parse
method, path, query, ts, nonce, body_hash = sys.argv[1:7]
def enc(s):
    return urllib.parse.quote_plus(s, safe="-_.*").replace("+", "%20")
def cq(raw):
    if not raw:
        return ""
    pairs = []
    for item in raw.split("&"):
        if not item:
            continue
        k, _, v = item.partition("=")
        pairs.append((urllib.parse.unquote_plus(k), urllib.parse.unquote_plus(v)))
    pairs.sort()
    return "&".join(f"{enc(k)}={enc(v)}" for k, v in pairs)
print(f"{method.upper()}\n{path}\n{cq(query)}\n{ts}\n{nonce}\n{body_hash}")
PY
)"
SIG="$(python3 - "$API_SECRET" "$CANONICAL" <<'PY'
import hashlib, hmac, sys
k = hashlib.sha256(sys.argv[1].encode("utf-8")).digest()
print(hmac.new(k, sys.argv[2].encode("utf-8"), hashlib.sha256).hexdigest())
PY
)"

curl -sS -X "$METHOD" "$BASE$PATH_ONLY" \
  -H "X-Api-Key: $API_KEY" \
  -H "X-Api-Signature: $SIG" \
  -H "X-Api-Timestamp: $TS" \
  -H "X-Api-Nonce: $NONCE"
```

POST 时把 `BODY` 设为实际发送的 JSON 原文（或把签名脚本改成直接读取请求体文件），并用 `--data-raw "$BODY"` 发送；body 原文必须与计算 `BODY_HASH` 的内容逐字节一致。更推荐使用下面的 Python 示例。

### 5.3 Python 示例（冷启动、带 projectId 的读与写）

```python
#!/usr/bin/env python3
import hashlib
import hmac
import json
import secrets
import time
import urllib.parse
import urllib.request

BASE = "http://10.0.0.27:8804"
CRED = "/path/to/ruan-bot-credentials.json"  # 权限 0600，仓库外


def load_bot(login_name):
    with open(CRED, encoding="utf-8") as fp:
        data = json.load(fp)
    return next(b for b in data["bots"] if b["loginName"] == login_name)


def canonical_query(raw_query):
    def enc(value):
        return urllib.parse.quote_plus(value, safe="-_.*").replace("+", "%20")

    pairs = []
    for item in (raw_query or "").split("&"):
        if not item:
            continue
        name, _, value = item.partition("=")
        pairs.append((urllib.parse.unquote_plus(name), urllib.parse.unquote_plus(value)))
    pairs.sort()
    return "&".join(f"{enc(k)}={enc(v)}" for k, v in pairs)


def call(method, path, query="", body=None, bot="bot_zongzhi"):
    cred = load_bot(bot)
    raw_body = (
        json.dumps(body, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        if body is not None
        else b""
    )
    timestamp = str(int(time.time() * 1000))
    nonce = secrets.token_hex(16)
    body_hash = hashlib.sha256(raw_body).hexdigest()
    canonical = (
        f"{method.upper()}\n{path}\n{canonical_query(query)}\n"
        f"{timestamp}\n{nonce}\n{body_hash}"
    )
    key = hashlib.sha256(cred["apiSecret"].encode("utf-8")).digest()
    signature = hmac.new(key, canonical.encode("utf-8"), hashlib.sha256).hexdigest()

    url = BASE + path + (f"?{query}" if query else "")
    req = urllib.request.Request(url, data=raw_body or None, method=method.upper())
    req.add_header("X-Api-Key", cred["apiKey"])
    req.add_header("X-Api-Signature", signature)
    req.add_header("X-Api-Timestamp", timestamp)
    req.add_header("X-Api-Nonce", nonce)
    if body is not None:
        req.add_header("Content-Type", "application/json")
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode("utf-8"))


# 1) 冷启动：不要求 projectId，返回当前账户可见项目最小只读列表
projects = call("GET", "/api/pm/project/my-projects")
print(json.dumps(projects, ensure_ascii=False, indent=2))

# 2) 带 projectId 的读：任务列表（需要 pm:module:access + pm:task:read）
project_id = projects["data"][0]["id"]
tasks = call(
    "GET",
    "/api/pm/task",
    query=f"projectId={project_id}&pageNum=1&pageSize=20",
)

# 3) 带 projectId 的写：创建任务（bot_zongzhi / bot_laoba 具备 pm:task:create）
task = call(
    "POST",
    "/api/pm/task",
    body={
        "projectId": project_id,
        "type": "task",
        "title": "接入正式环境 PM 验证",
        "description": "由 bot API Key 创建",
        "standards": [
            {"content": "接口返回成功", "cases": [{"content": "任务列表可见该任务"}]}
        ],
    },
)
print(json.dumps(task, ensure_ascii=False, indent=2))
```

说明：`GET /api/pm/project/my-projects` 只要求系统域 `pm:module:access`，不要求 `projectId` 也不额外要求 `pm:project:read`；带 `projectId` 的读/写请求同时受 API Key 权限码上限与项目角色权限约束。`pm:project:manage` 不在任何 bot 的 API Key 可授予码内，项目内的高危动作（删除项目、转让 owner 等）仍按项目角色判定。

以上示例查询仅使用 UUID/ASCII 字符；包含空格、中文、`~` 等特殊字符时，`canonicalQuery` 编码以服务端 `ApiKeySigner.canonicalQuery` 为准。

## 6. 密钥轮换、吊销与缓存

- Web 登录态管理自身 API Key：`POST /api/user/apikey` 创建（secret 仅返回一次，`Cache-Control: no-store`）、`POST /api/user/apikey/{id}/rotate` 轮换（新建一行并立即吊销旧行）、`DELETE /api/user/apikey/{id}` 吊销（`revoked=1`，不删除历史行）、`PUT /api/user/apikey/{id}/scopes` 调整 `allowedPermissionCodes`、`GET /api/user/apikey/scopes` 查看账户可达码。这些端点没有 `@RequirePermission`，API Key 调用一律 403，必须用 Web 登录态。
- 部署/批量初始化：重跑 `scripts/init-test-bot-credentials.sh` 会为 5 个固定公开 key 更新 `secret_hash`、`allowedPermissionCodes`、`revoked` 与 `expires_at`，并生成新的 0600 凭据文件（已存在时需 `--force` 或换 `--output`）。脚本默认不得指向生产库；生产仅在 owner 明确批准重建后执行。
- 正式环境凭据文件为 NAS `/vol2/ruan-prod/prod_bot_credentials.json`（0600；本机副本为 deploy-watch bot 家目录的 `prod_bot_credentials.json`）；旧 `prod_pm_credentials.json` 已失效，勿再使用。
- 吊销即时性：吊销时置 `revoked=1` 并写 Redis 黑名单 `apikey:revoked:{sha256(key)}`，已缓存元数据命中黑名单即 401；轮换产生的旧行同样立即吊销。
- 写入/轮换凭据后，如后端已启动，重启后端或清理 Redis `apikey:meta*`、`apikey:account*`（含 `:gen` 代际键）缓存，再让调用方读取新 0600 凭据文件；任何缓存、日志、报告、item 中都不得出现明文口令或 `apiSecret`。
