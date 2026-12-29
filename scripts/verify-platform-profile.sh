#!/usr/bin/env bash
# ============================================================================
# platform profile + 空库 V1/V2/V3 + 5 bot 凭据脚本端到端验证（可重复执行）
# ----------------------------------------------------------------------------
# 模拟光头强独立测试 schema 部署口径：
#   1) 临时 mysql:8.0 / redis:7 容器，全新 schema ruan_test_applayout；
#   2) 以非 prod 的 platform profile 启动后端，数据源/Redis 全由环境变量注入，
#      Flyway 自动执行 V1__init_full.sql + V2__bot_init.sql + V3__drop_pm_project_base_branch.sql（无 ProdBotSeedGuard 拦截）；
#   3) 验证 GET /api/system/apps 返回 2 个启用应用（不做权限过滤）；
#   4) 运行 scripts/init-test-bot-credentials.sh（0600 凭据文件、不打印明文），
#      校验 5 账户 bcrypt + 5 API Key secret_hash 生效、业务种子为 0；
#   5) 清理后端进程、临时容器与临时凭据文件。
#
# 用法：bash scripts/verify-platform-profile.sh
# 依赖：docker（本地 mysql:8.0、redis:7 镜像）、已构建的 ruan-starter/target/ruan-starter-1.0-exec.jar、
#       python3（bcrypt 或 htpasswd，供凭据脚本生成 BCrypt）
# 退出码：0 全部通过；非 0 失败（容器与临时文件自动清理）
# ============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JAR="$ROOT/ruan-starter/target/ruan-starter-1.0-exec.jar"
CRED_SCRIPT="$ROOT/scripts/init-test-bot-credentials.sh"

MYSQL_IMAGE="${MYSQL_IMAGE:-mysql:8.0}"
REDIS_IMAGE="${REDIS_IMAGE:-redis:7}"
MYSQL_PORT="${MYSQL_PORT:-13317}"
REDIS_PORT="${REDIS_PORT:-16389}"
APP_PORT="${APP_PORT:-18014}"
DB="${DB:-ruan_test_applayout}"
# 测试口令默认随机生成，仅经环境变量传递；如需固定可显式设置 ROOT_PWD/REDIS_PWD
RANDOM_PWD() { "${PYTHON_BIN:-python3}" -c 'import secrets,string,sys; n=int(sys.argv[1]); print("".join(secrets.choice(string.ascii_letters+string.digits) for _ in range(n)))' "${1:-24}"; }
ROOT_PWD="${ROOT_PWD:-$(RANDOM_PWD)}"
REDIS_PWD="${REDIS_PWD:-$(RANDOM_PWD)}"
# 登录接口限制口令 6~20 位：超管初始口令固定 16 位随机字符
ADMIN_PWD="${ADMIN_PWD:-$(RANDOM_PWD 16)}"
MYSQL_CONTAINER="ruan-platform-verify-mysql-$$"
REDIS_CONTAINER="ruan-platform-verify-redis-$$"
WORK_DIR="$(mktemp -d "${TMPDIR:-/tmp}/ruan-platform-verify.XXXXXX")"
APP_PID=''

PASS=0
FAIL=0
pass() { PASS=$((PASS + 1)); echo "  [PASS] $1"; }
fail() { FAIL=$((FAIL + 1)); echo "  [FAIL] $1" >&2; }
assert_eq() { if [ "$1" = "$2" ]; then pass "$3 (=$2)"; else fail "$3: expected [$2] got [$1]"; fi; }

cleanup() {
    if [ -n "$APP_PID" ]; then kill "$APP_PID" >/dev/null 2>&1 || true; wait "$APP_PID" >/dev/null 2>&1 || true; fi
    docker rm -f "$MYSQL_CONTAINER" "$REDIS_CONTAINER" >/dev/null 2>&1 || true
    rm -rf "$WORK_DIR"
}
trap cleanup EXIT

if [ ! -f "$JAR" ]; then
    echo "缺少可执行 jar：$JAR（先执行 mvn -o package -DskipTests）" >&2
    exit 1
fi

echo "== 1. 启动临时 MySQL / Redis =="
docker run -d --name "$MYSQL_CONTAINER" -p "127.0.0.1:${MYSQL_PORT}:3306" \
    -e "MYSQL_ROOT_PASSWORD=${ROOT_PWD}" -e "MYSQL_DATABASE=${DB}" "$MYSQL_IMAGE" >/dev/null
docker run -d --name "$REDIS_CONTAINER" -p "127.0.0.1:${REDIS_PORT}:6379" \
    "$REDIS_IMAGE" redis-server --requirepass "$REDIS_PWD" >/dev/null

DB_READY=0
for _ in $(seq 1 120); do
    if docker exec -i -e MYSQL_PWD="$ROOT_PWD" "$MYSQL_CONTAINER" mysql -uroot \
            --skip-column-names -e "SELECT 1" >/dev/null 2>&1; then DB_READY=1; break; fi
    sleep 1
done
[ "$DB_READY" = "1" ] || { echo "MySQL 未就绪" >&2; exit 1; }

REDIS_READY=0
for _ in $(seq 1 60); do
    if docker exec -i "$REDIS_CONTAINER" redis-cli -a "$REDIS_PWD" ping 2>/dev/null | grep -q PONG; then
        REDIS_READY=1; break
    fi
    sleep 1
done
[ "$REDIS_READY" = "1" ] || { echo "Redis 未就绪" >&2; exit 1; }
pass "临时 MySQL(${MYSQL_PORT}) / Redis(${REDIS_PORT}) 就绪，空 schema=${DB}"

# 负向用例：启动后端并断言日志出现预期 fail-fast 文案，超时即失败
expect_startup_failure() {
    local label="$1" pattern="$2" log_file="$3"; shift 3
    local pid matched=0
    env "$@" java -jar "$JAR" --server.port=$((APP_PORT + 1)) --spring.quartz.auto-startup=false >"$log_file" 2>&1 &
    pid=$!
    for _ in $(seq 1 60); do
        if grep -Eq "$pattern" "$log_file" 2>/dev/null; then matched=1; break; fi
        if ! kill -0 "$pid" 2>/dev/null; then break; fi
        sleep 1
    done
    kill "$pid" >/dev/null 2>&1 || true
    wait "$pid" >/dev/null 2>&1 || true
    if [ "$matched" = "1" ]; then pass "$label"; else
        echo "$label 未 fail-fast，日志尾部：" >&2; tail -40 "$log_file" >&2; exit 1
    fi
}

echo "== 1.5 负向用例：缺省必填环境变量必须 fail-fast =="
expect_startup_failure "缺少 BOOTSTRAP_ADMIN_PASSWORD 时 PlatformConfigurationGuard fail-fast" \
    "platform profile 缺少必填配置" "$WORK_DIR/neg-admin.log" \
    SPRING_PROFILES_ACTIVE=platform \
    DB_URL="jdbc:mysql://127.0.0.1:${MYSQL_PORT}/${DB}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true" \
    DB_USERNAME=root DB_PASSWORD="$ROOT_PWD" \
    REDIS_HOST=127.0.0.1 REDIS_PORT="$REDIS_PORT" REDIS_PASSWORD="$REDIS_PWD"
expect_startup_failure "缺少 DB_URL 时启动期 fail-fast" \
    "platform profile 缺少必填配置|Failed to configure a DataSource" "$WORK_DIR/neg-db.log" \
    SPRING_PROFILES_ACTIVE=platform \
    DB_USERNAME=root DB_PASSWORD="$ROOT_PWD" \
    REDIS_HOST=127.0.0.1 REDIS_PORT="$REDIS_PORT" REDIS_PASSWORD="$REDIS_PWD" \
    BOOTSTRAP_ADMIN_PASSWORD="$ADMIN_PWD"

echo "== 2. 以 platform profile 启动后端（环境变量注入，非 prod） =="
DB_URL="jdbc:mysql://127.0.0.1:${MYSQL_PORT}/${DB}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true"
LOG_FILE="$WORK_DIR/app.log"
SPRING_PROFILES_ACTIVE=platform \
DB_URL="$DB_URL" \
DB_USERNAME=root \
DB_PASSWORD="$ROOT_PWD" \
REDIS_HOST=127.0.0.1 \
REDIS_PORT="$REDIS_PORT" \
REDIS_PASSWORD="$REDIS_PWD" \
APP_HOST="http://127.0.0.1:${APP_PORT}" \
APP_FRONTEND_URL="http://127.0.0.1:8815" \
BOOTSTRAP_ADMIN_PASSWORD="$ADMIN_PWD" \
java -jar "$JAR" --server.port="${APP_PORT}" --spring.quartz.auto-startup=false >"$LOG_FILE" 2>&1 &
APP_PID=$!

BOOT_OK=0
for _ in $(seq 1 150); do
    if grep -q "Started MainApplication" "$LOG_FILE" 2>/dev/null; then BOOT_OK=1; break; fi
    if ! kill -0 "$APP_PID" 2>/dev/null; then break; fi
    sleep 1
done
if [ "$BOOT_OK" != "1" ]; then
    echo "platform profile 启动失败，日志尾部：" >&2
    tail -60 "$LOG_FILE" >&2
    exit 1
fi
pass "platform profile 启动成功（未触发 ProdBotSeedGuard）"

q() { docker exec -i -e MYSQL_PWD="$ROOT_PWD" "$MYSQL_CONTAINER" mysql --default-character-set=utf8mb4 -uroot --skip-column-names "$DB" -e "$1" 2>/dev/null; }

MIGRATIONS="$(q "SELECT version FROM flyway_schema_history WHERE success=1 ORDER BY installed_rank;")"
assert_eq "$(printf '%s' "$MIGRATIONS" | tr '\n' ',')" "1,2,3" "Flyway 空库执行 V1+V2+V3"
assert_eq "$(q "SELECT COUNT(*) FROM sys_app WHERE status=1 AND deleted=0;")" "2" "启用应用数"
assert_eq "$(q "SELECT COUNT(*) FROM sys_account WHERE login_name LIKE 'bot_%' AND password='!BOT_PASSWORD_UNSET!';")" "5" "V2 5 bot 不可登录占位"
assert_eq "$(q "SELECT COUNT(*) FROM sys_api_key;")" "0" "V2 零 API Key 行"
assert_eq "$(q "SELECT COUNT(*) FROM pm_project;")" "0" "V2 零项目种子"

echo "== 3. 验证 GET /api/system/apps 全量返回（不做权限过滤） =="
HTTP_CODE="$(curl -s -o /dev/null -w '%{http_code}' "http://127.0.0.1:${APP_PORT}/api/system/apps" || true)"
assert_eq "$HTTP_CODE" "401" "未登录 GET /api/system/apps 返回 401"

LOGIN_JSON="$(curl -s -X POST "http://127.0.0.1:${APP_PORT}/api/auth/login" \
    -H 'Content-Type: application/json' \
    -d "{\"loginName\":\"admin\",\"password\":\"${ADMIN_PWD}\"}")"
if printf '%s' "$LOGIN_JSON" | python3 -c '
import json, sys
d = json.load(sys.stdin)
assert d.get("code") == 200, d
assert d["data"]["accessToken"], d
' 2>/dev/null; then
    # 首登强制改密会拦截业务接口，先改密再取 token
    NEW_ADMIN_PWD="$(RANDOM_PWD 16)"
    curl -s -X POST "http://127.0.0.1:${APP_PORT}/api/auth/change-password" \
        -H 'Content-Type: application/json' -H "token: $(printf '%s' "$LOGIN_JSON" | python3 -c 'import json,sys; print(json.load(sys.stdin)["data"]["accessToken"])')" \
        -d "{\"oldPassword\":\"${ADMIN_PWD}\",\"newPassword\":\"${NEW_ADMIN_PWD}\"}" >/dev/null
    ADMIN_PWD="$NEW_ADMIN_PWD"
    LOGIN_JSON="$(curl -s -X POST "http://127.0.0.1:${APP_PORT}/api/auth/login" \
        -H 'Content-Type: application/json' \
        -d "{\"loginName\":\"admin\",\"password\":\"${ADMIN_PWD}\"}")"
fi
TOKEN="$(printf '%s' "$LOGIN_JSON" | python3 -c 'import json,sys; print(json.load(sys.stdin)["data"]["accessToken"])')"
APPS_JSON="$(curl -s "http://127.0.0.1:${APP_PORT}/api/system/apps" -H "token: ${TOKEN}")"
APP_CODES="$(printf '%s' "$APPS_JSON" | python3 -c 'import json,sys; d=json.load(sys.stdin); assert d.get("code")==200,d; print(",".join(a["appCode"] for a in d["data"]))')"
assert_eq "$APP_CODES" "ruan-admin,pm-workspace" "登录态 GET /api/system/apps 返回全部 2 个启用应用"

echo "== 4. 运行凭据初始化脚本（0600、不打印明文） =="
CRED_FILE="$WORK_DIR/credentials.json"
MYSQL_PWD="$ROOT_PWD" MYSQL_DOCKER_CONTAINER="$MYSQL_CONTAINER" bash "$CRED_SCRIPT" \
    --database "$DB" --output "$CRED_FILE" >"$WORK_DIR/cred.out" 2>&1 || {
        echo "凭据脚本执行失败：" >&2; cat "$WORK_DIR/cred.out" >&2; exit 1;
    }
CRED_MODE="$(python3 -c 'import os,sys; print(oct(os.stat(sys.argv[1]).st_mode & 0o777)[2:])' "$CRED_FILE")"
assert_eq "$CRED_MODE" "600" "凭据文件权限 0600"
if grep -qE 'sk_[0-9a-f]{64}|"password":' "$WORK_DIR/cred.out"; then
    fail "凭据脚本日志中疑似打印明文"
else
    pass "凭据脚本输出不包含明文"
fi
assert_eq "$(q "SELECT COUNT(*) FROM sys_account WHERE login_name LIKE 'bot_%' AND password LIKE '\$2%' AND deleted=0;")" "5" "5 bot 已置 BCrypt 口令"
assert_eq "$(q "SELECT COUNT(*) FROM sys_api_key k JOIN sys_account a ON a.id=k.account_id WHERE a.login_name LIKE 'bot_%' AND k.deleted=0 AND k.revoked=0 AND LENGTH(k.secret_hash)=64;")" "5" "5 API Key secret_hash 生效"
assert_eq "$(q "SELECT COUNT(*) FROM pm_task;")" "0" "无测试任务种子"
assert_eq "$(q "SELECT COUNT(*) FROM sys_notification;")" "0" "无通知种子"

echo "== 5. 负向用例：prod profile + V2 bot 种子必须被 ProdBotSeedGuard fail-fast =="
kill "$APP_PID" >/dev/null 2>&1 || true
wait "$APP_PID" >/dev/null 2>&1 || true
APP_PID=''
expect_startup_failure "prod profile 检测到 bot 种子时 ProdBotSeedGuard fail-fast" \
    "生产库检测到测试 bot 种子账号" "$WORK_DIR/neg-prod.log" \
    SPRING_PROFILES_ACTIVE=prod \
    DB_URL="$DB_URL" DB_USERNAME=root DB_PASSWORD="$ROOT_PWD" \
    REDIS_HOST=127.0.0.1 REDIS_PORT="$REDIS_PORT" REDIS_PASSWORD="$REDIS_PWD" \
    MAIL_HOST=localhost MAIL_USERNAME=test MAIL_PASSWORD=test \
    APP_HOST="http://127.0.0.1:${APP_PORT}" \
    APP_FRONTEND_URL="http://127.0.0.1:8815" \
    BOOTSTRAP_ADMIN_PASSWORD="$ADMIN_PWD"

echo ""
echo "platform profile 端到端验证完成：${PASS} PASS / ${FAIL} FAIL"
[ "$FAIL" -eq 0 ]
