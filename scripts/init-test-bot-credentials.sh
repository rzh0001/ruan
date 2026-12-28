#!/usr/bin/env bash
# ============================================================================
# 本地/测试库 5 个 bot 凭据初始化（生成随机口令与 API Key secret）
# ----------------------------------------------------------------------------
# 连接参数只接受环境变量/参数（口令只能走 MYSQL_PWD，避免进程参数泄露）；
# 随机口令与 API Key secret 只写入 0600 凭据文件，不打印到终端/日志。
# 仅用于本地临时库或新建测试库，禁止指向生产库。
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
trap 'rm -f "$SQL_FILE"' EXIT

"$PYTHON_BIN" - "$SQL_FILE" "$OUTPUT_ABS" <<'PY'
import datetime
import hashlib
import json
import os
import secrets
import shutil
import subprocess
import sys

sql_path, output_path = sys.argv[1], sys.argv[2]

BOTS = [
    ("bot_zongzhi", "pk_zongzhi0001"),
    ("bot_laoba", "pk_laoba000001"),
    ("bot_reviewer", "pk_reviewer001"),
    ("bot_tester", "pk_tester000001"),
    ("bot_deploy", "pk_deploy000001"),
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


credentials = {"generatedAt": datetime.datetime.now(datetime.timezone.utc).isoformat(), "bots": []}
statements = ["SET NAMES utf8mb4;"]
for login_name, key_id in BOTS:
    # 登录接口 @Size(min=6,max=20)，token_urlsafe(12) 固定生成 16 字符
    password = secrets.token_urlsafe(12)
    secret = "sk_" + secrets.token_hex(32)
    secret_hash = hashlib.sha256(secret.encode()).hexdigest()
    password_hash = bcrypt_hash(password)
    statements.append(
        "UPDATE sys_account SET password = '%s', must_change_password = 0, "
        "pwd_update_time = CURRENT_TIMESTAMP, version = version + 1 "
        "WHERE login_name = '%s' AND deleted = 0;" % (password_hash, login_name)
    )
    statements.append(
        "UPDATE sys_api_key k JOIN sys_account a ON a.id = k.account_id "
        "SET k.secret_hash = '%s', k.revoked = 0, k.expires_at = NULL, k.version = k.version + 1 "
        "WHERE a.login_name = '%s' AND k.`key` = '%s' AND k.deleted = 0;" % (secret_hash, login_name, key_id)
    )
    credentials["bots"].append(
        {
            "loginName": login_name,
            "password": password,
            "apiKey": key_id,
            "apiSecret": secret,
        }
    )

with open(sql_path, "w", encoding="utf-8") as fp:
    fp.write("\n".join(statements) + "\n")
os.chmod(sql_path, 0o600)

fd = os.open(output_path, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
with os.fdopen(fd, "w", encoding="utf-8") as fp:
    json.dump(credentials, fp, ensure_ascii=False, indent=2)
    fp.write("\n")
os.chmod(output_path, 0o600)
PY

run_mysql < "$SQL_FILE" >/dev/null

ACCOUNT_READY="$(printf '%s\n' "SELECT COUNT(*) FROM sys_account WHERE login_name IN ('bot_zongzhi','bot_laoba','bot_reviewer','bot_tester','bot_deploy') AND deleted = 0 AND password LIKE '\$2%';" | run_mysql)"
KEY_READY="$(printf '%s\n' "SELECT COUNT(*) FROM sys_api_key WHERE \`key\` IN ('pk_zongzhi0001','pk_laoba000001','pk_reviewer001','pk_tester000001','pk_deploy000001') AND deleted = 0 AND revoked = 0 AND secret_hash <> REPEAT('0', 64);" | run_mysql)"
if [ "$ACCOUNT_READY" != "5" ] || [ "$KEY_READY" != "5" ]; then
    echo "凭据初始化未全部生效（账户=${ACCOUNT_READY:-0}/5，API Key=${KEY_READY:-0}/5）" >&2
    exit 1
fi

echo "已为 5 个 bot 生成随机测试凭据并写入: ${OUTPUT_ABS}（权限 0600，内容未打印）"
echo "提示：如数据库已启动过应用，请重启后端或清除 Redis 中 apikey:meta / apikey:account 缓存后再联调。"
