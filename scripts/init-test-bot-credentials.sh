#!/usr/bin/env bash
# ============================================================================
# 新建库 5 个 bot 凭据初始化（随机口令 + 按需创建/轮换 API Key）
# ----------------------------------------------------------------------------
# 前置：V2__bot_init.sql 已创建 5 个 bot 账户（不可登录占位）与 user 角色绑定。
# 本脚本不假设 sys_api_key 已有行、不假设存在测试项目：
#   - 为 5 个 bot 设置随机 16 位登录口令（BCrypt）；
#   - 按固定公开 key 按需创建或轮换 5 把最小权限 API Key（secret_hash 只落库 sha256）；
#   - 凭据只写入 0600 文件，不打印到终端/日志，不提交仓库。
# 连接参数只接受环境变量/参数（口令只能走 MYSQL_PWD，避免进程参数泄露）；
# 默认仅用于本地临时库或新建测试库；仅在 owner 明确授权重建生产库后由光头强执行，默认不得指向生产库。
# 用法示例：
#   MYSQL_PWD=... bash scripts/init-test-bot-credentials.sh \
#       --host 127.0.0.1 --port 13307 --database ruan_bot_verify \
#       --user root --output /tmp/ruan-bot-credentials.json
# ============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DB_HOST="${BOT_DB_HOST:-127.0.0.1}"
DB_PORT="${BOT_DB_PORT:-3306}"
DB_NAME="${BOT_DB_NAME:-ruan}"
DB_USER="${BOT_DB_USER:-root}"
MYSQL_BIN="${MYSQL_BIN:-mysql}"
OUTPUT="${TMPDIR:-/tmp}/ruan-bot-credentials.json"
FORCE=0

while [ $# -gt 0 ]; do
    case "$1" in
        --host) DB_HOST="$2"; shift 2 ;;
        --port) DB_PORT="$2"; shift 2 ;;
        --database) DB_NAME="$2"; shift 2 ;;
        --user) DB_USER="$2"; shift 2 ;;
        --output) OUTPUT="$2"; shift 2 ;;
        --force) FORCE=1; shift ;;
        -h|--help)
            sed -n '2,17p' "$0"
            exit 0
            ;;
        *)
            echo "未知参数: $1" >&2
            exit 2
            ;;
    esac
done

if [ -z "${MYSQL_PWD:-}" ]; then
    echo "缺少数据库口令：请通过环境变量 MYSQL_PWD 提供（禁止命令行参数）" >&2
    exit 2
fi

# 禁止把凭据文件写进仓库（防误提交）
OUTPUT_ABS="$(cd "$(dirname "$OUTPUT")" 2>/dev/null && pwd)/$(basename "$OUTPUT")" || {
    echo "输出目录不存在: $(dirname "$OUTPUT")" >&2
    exit 2
}
case "$OUTPUT_ABS" in
    "$ROOT"/*)
        echo "拒绝把凭据文件写入仓库目录: $OUTPUT_ABS" >&2
        exit 2
        ;;
esac
if [ -e "$OUTPUT_ABS" ] && [ "$FORCE" != "1" ]; then
    echo "凭据文件已存在: $OUTPUT_ABS（如需覆盖请加 --force）" >&2
    exit 2
fi

run_mysql() {
    if [ -n "${MYSQL_DOCKER_CONTAINER:-}" ]; then
        docker exec -i -e MYSQL_PWD "$MYSQL_DOCKER_CONTAINER" \
            mysql --default-character-set=utf8mb4 -h127.0.0.1 --protocol=TCP \
            -u"$DB_USER" -D "$DB_NAME" --batch --skip-column-names "$@"
    else
        "$MYSQL_BIN" --default-character-set=utf8mb4 -h"$DB_HOST" -P"$DB_PORT" \
            -u"$DB_USER" -D "$DB_NAME" --batch --skip-column-names "$@"
    fi
}

if ! printf 'SELECT 1;\n' | run_mysql >/dev/null 2>&1; then
    echo "无法连接数据库（host=${DB_HOST} port=${DB_PORT} db=${DB_NAME}）。也可通过 MYSQL_DOCKER_CONTAINER 指定临时容器。" >&2
    exit 1
fi

PYTHON_BIN="${PYTHON_BIN:-python3}"
if ! command -v "$PYTHON_BIN" >/dev/null 2>&1; then
    echo "需要 python3 生成随机凭据与 BCrypt 哈希" >&2
    exit 1
fi

# 隐藏口令，避免进入 shell xtrace / 子进程参数
umask 077
SQL_FILE="$(mktemp "${TMPDIR:-/tmp}/ruan-bot-init.XXXXXX.sql")"
TMP_CREDENTIALS="${OUTPUT_ABS}.tmp.$$"
trap 'rm -f "$SQL_FILE" "$TMP_CREDENTIALS"' EXIT

"$PYTHON_BIN" - "$SQL_FILE" "$TMP_CREDENTIALS" <<'PY'
import datetime
import hashlib
import json
import os
import secrets
import shutil
import string
import subprocess
import sys
import time

sql_path, output_path = sys.argv[1], sys.argv[2]

ZONGZHI_CODES = [
    "pm:module:access", "pm:project:create", "pm:project:read", "pm:project:update",
    "pm:plan:read", "pm:plan:create", "pm:plan:update", "pm:plan:delete",
    "pm:task-state:read", "pm:task:read", "pm:task:create", "pm:task:edit",
    "pm:task:delete", "pm:task:comment", "pm:task:verify",
    "pm:standard:read", "pm:standard:create", "pm:standard:update", "pm:standard:delete",
    "pm:case:read", "pm:case:create", "pm:case:update", "pm:case:delete",
    "pm:badcase:read", "pm:badcase:create", "pm:badcase:update", "pm:badcase:delete",
    "pm:attachment:read", "pm:attachment:upload", "pm:attachment:delete",
    "pm:member:read", "pm:member:invite", "pm:member:approve", "pm:member:update", "pm:member:remove",
]
LAOBA_CODES = [
    "pm:module:access", "pm:project:read", "pm:plan:read", "pm:task-state:read",
    "pm:task:read", "pm:badcase:read", "pm:member:read", "pm:task:create",
    "pm:task:edit", "pm:task:comment", "pm:task:verify",
]
REVIEWER_CODES = [
    "pm:module:access", "pm:project:read", "pm:plan:read", "pm:task-state:read",
    "pm:task:read", "pm:badcase:read", "pm:member:read", "pm:attachment:read",
]
TESTER_CODES = [
    "pm:module:access", "pm:project:read", "pm:plan:read", "pm:task-state:read",
    "pm:task:read", "pm:badcase:read", "pm:member:read", "pm:task:comment", "pm:task:verify",
]
DEPLOY_CODES = [
    "pm:module:access", "pm:project:read", "pm:task:read", "pm:member:read",
]

BOTS = [
    ("bot_zongzhi", "pk_zongzhi0001", "orca-bot_zongzhi-test", ZONGZHI_CODES),
    ("bot_laoba", "pk_laoba000001", "orca-bot_laoba-test", LAOBA_CODES),
    ("bot_reviewer", "pk_reviewer001", "orca-bot_reviewer-test", REVIEWER_CODES),
    ("bot_tester", "pk_tester000001", "orca-bot_tester-test", TESTER_CODES),
    ("bot_deploy", "pk_deploy000001", "orca-bot_deploy-test", DEPLOY_CODES),
]


def bcrypt_hash(password: str) -> str:
    try:
        import bcrypt  # type: ignore

        return bcrypt.hashpw(password.encode(), bcrypt.gensalt(rounds=12, prefix=b"2a")).decode()
    except ImportError:
        pass
    htpasswd = shutil.which("htpasswd")
    if not htpasswd:
        raise SystemExit("需要 Python bcrypt 模块或 htpasswd 生成 BCrypt 口令哈希")
    proc = subprocess.run(
        [htpasswd, "-niBC", "12", "bot"],
        input=password + "\n",
        text=True,
        capture_output=True,
        check=True,
    )
    hashed = proc.stdout.strip().split(":", 1)[1]
    # Spring jbcrypt 兼容 $2a$ 前缀
    return "$2a$" + hashed[4:] if hashed.startswith(("$2b$", "$2y$")) else hashed


def random_password(length: int = 16) -> str:
    """登录接口限制 6~20 位；保证大写/小写/数字齐全，使用安全随机源。"""
    alphabet = string.ascii_letters + string.digits
    while True:
        pwd = "".join(secrets.choice(alphabet) for _ in range(length))
        if (any(c.islower() for c in pwd)
                and any(c.isupper() for c in pwd)
                and any(c.isdigit() for c in pwd)):
            return pwd


def uuid7_hex() -> str:
    """生成 32 位十六进制 UUID v7（毫秒时间戳 + 随机位），供新增 API Key 主键使用。"""
    timestamp_ms = int(time.time() * 1000) & ((1 << 48) - 1)
    rand_a = secrets.randbits(12)
    rand_b = secrets.randbits(62)
    value = (timestamp_ms << 80) | (0x7 << 76) | (rand_a << 64) | (0x2 << 62) | rand_b
    return f"{value:032X}"


def sql_json_array(codes: list[str]) -> str:
    return "JSON_ARRAY(" + ",".join("'" + code.replace("'", "''") + "'" for code in codes) + ")"


credentials = {"generatedAt": datetime.datetime.now(datetime.timezone.utc).isoformat(), "bots": []}
statements = [
    "SET NAMES utf8mb4;",
    "SET SESSION sql_mode = CONCAT(@@sql_mode, ',STRICT_TRANS_TABLES,ERROR_FOR_DIVISION_BY_ZERO');",
    "START TRANSACTION;",
]
plaintext_secrets = []
expected_account_clauses = []
expected_key_clauses = []
for login_name, key_id, key_name, allowed_codes in BOTS:
    password = random_password()
    secret = "sk_" + secrets.token_hex(32)
    secret_hash = hashlib.sha256(secret.encode()).hexdigest()
    password_hash = bcrypt_hash(password)
    plaintext_secrets.extend([password, secret])
    codes_sql = sql_json_array(allowed_codes)
    key_id_hex = uuid7_hex()
    expected_account_clauses.append("(login_name = '%s' AND password = '%s')" % (login_name, password_hash))
    expected_key_clauses.append("(k.`key` = '%s' AND k.secret_hash = '%s')" % (key_id, secret_hash))

    statements.append(
        "UPDATE sys_account SET password = '%s', must_change_password = 0, "
        "pwd_update_time = CURRENT_TIMESTAMP, version = version + 1 "
        "WHERE login_name = '%s' AND deleted = 0;" % (password_hash, login_name)
    )
    # 不假设 V2 已预置 sys_api_key：不存在时按需插入，存在时轮换 secret_hash 与权限码。
    statements.append(
        "INSERT IGNORE INTO sys_api_key "
        "(id, account_id, name, `key`, secret_hash, allowed_permission_codes, scopes, "
        "last_used_at, expires_at, revoked, created, created_by, updated, updated_by, version, deleted, delete_time) "
        "SELECT 0x%s, a.id, '%s', '%s', '%s', %s, '[]', NULL, NULL, 0, "
        "CURRENT_TIMESTAMP, a.id, CURRENT_TIMESTAMP, a.id, 0, 0, 0 "
        "FROM sys_account a WHERE a.login_name = '%s' AND a.deleted = 0;"
        % (key_id_hex, key_name, key_id, secret_hash, codes_sql, login_name)
    )
    statements.append(
        "UPDATE sys_api_key k JOIN sys_account a ON a.id = k.account_id "
        "SET k.name = '%s', k.secret_hash = '%s', k.allowed_permission_codes = %s, "
        "k.revoked = 0, k.expires_at = NULL, k.version = k.version + 1, k.updated = CURRENT_TIMESTAMP "
        "WHERE a.login_name = '%s' AND k.`key` = '%s' AND k.deleted = 0;"
        % (key_name, secret_hash, codes_sql, login_name, key_id)
    )
    credentials["bots"].append(
        {
            "loginName": login_name,
            "password": password,
            "apiKey": key_id,
            "apiSecret": secret,
        }
    )

# 事务提交前按本次生成的 bcrypt / secret_hash 精确核对 5 账户与 5 Key：
# 任一不满足则向 NOT NULL 临时表插入 NULL，在严格模式下触发 ERROR 1048 中止事务，
# 连接断开时 MySQL 自动回滚，避免「库内凭据已轮换但 0600 凭据文件未落盘」的失配。
statements.append("SET @ok_accounts = (SELECT COUNT(*) FROM sys_account WHERE deleted = 0 AND (%s));"
                  % " OR ".join(expected_account_clauses))
statements.append("SET @ok_keys = (SELECT COUNT(*) FROM sys_api_key k JOIN sys_account a ON a.id = k.account_id "
                  "WHERE a.deleted = 0 AND k.deleted = 0 AND k.revoked = 0 AND (%s));"
                  % " OR ".join(expected_key_clauses))
statements.append("CREATE TEMPORARY TABLE _ruan_bot_cred_check (ok INT NOT NULL);")
statements.append("INSERT INTO _ruan_bot_cred_check VALUES (IF(@ok_accounts = 5 AND @ok_keys = 5, 1, NULL));")
statements.append("COMMIT;")

with open(sql_path, "w", encoding="utf-8") as fp:
    fp.write("\n".join(statements) + "\n")
os.chmod(sql_path, 0o600)
sql_text = "\n".join(statements)
for value in plaintext_secrets:
    if value in sql_text:
        raise SystemExit("安全检查失败：临时 SQL 中出现明文口令或 secret")

fd = os.open(output_path, os.O_WRONLY | os.O_CREAT | os.O_TRUNC | os.O_NOFOLLOW, 0o600)
with os.fdopen(fd, "w", encoding="utf-8") as fp:
    json.dump(credentials, fp, ensure_ascii=False, indent=2)
    fp.write("\n")
os.chmod(output_path, 0o600)
PY

if [ -L "$TMP_CREDENTIALS" ]; then
    echo "拒绝符号链接凭据文件" >&2
    exit 1
fi

run_mysql < "$SQL_FILE" >/dev/null

ACCOUNT_READY="$(printf '%s\n' "SELECT COUNT(*) FROM sys_account WHERE login_name IN ('bot_zongzhi','bot_laoba','bot_reviewer','bot_tester','bot_deploy') AND deleted = 0 AND password LIKE '\$2%';" | run_mysql)"
KEY_READY="$(printf '%s\n' "SELECT COUNT(*) FROM sys_api_key k JOIN sys_account a ON a.id = k.account_id WHERE a.login_name IN ('bot_zongzhi','bot_laoba','bot_reviewer','bot_tester','bot_deploy') AND a.deleted = 0 AND k.deleted = 0 AND k.revoked = 0 AND k.\`key\` IN ('pk_zongzhi0001','pk_laoba000001','pk_reviewer001','pk_tester000001','pk_deploy000001') AND k.secret_hash <> REPEAT('0', 64);" | run_mysql)"
if [ "$ACCOUNT_READY" != "5" ] || [ "$KEY_READY" != "5" ]; then
    echo "凭据初始化未全部生效（账户=${ACCOUNT_READY:-0}/5，API Key=${KEY_READY:-0}/5）" >&2
    exit 1
fi

mv "$TMP_CREDENTIALS" "$OUTPUT_ABS"

CRED_MODE="$( "$PYTHON_BIN" -c 'import os,sys; print(oct(os.stat(sys.argv[1]).st_mode & 0o777)[2:])' "$OUTPUT_ABS" )"
if [ "$CRED_MODE" != "600" ]; then
    echo "凭据文件权限异常: $CRED_MODE（需要 600）" >&2
    exit 1
fi

echo "已为 5 个 bot 设置随机测试口令并创建/轮换 5 把 API Key，凭据写入: ${OUTPUT_ABS}（权限 0600，内容未打印）"
echo "提示：如数据库已启动过应用，请重启后端或清除 Redis 中 apikey:meta / apikey:account 缓存后再联调。"
