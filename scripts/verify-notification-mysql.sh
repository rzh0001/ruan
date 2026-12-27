#!/usr/bin/env bash
# ============================================================================
# 通知中心真库冒烟（不动 dev 3306/6379、不动生产库）
# 起临时 Docker MySQL(13306) + Redis(16379)，由 Spring Boot Flyway 执行 V1..V31，
# 运行 NotificationMysqlSmokeTest 后自动删除临时容器。
# ============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MYSQL_CONTAINER="ruan-noti-smoke-mysql-$$"
REDIS_CONTAINER="ruan-noti-smoke-redis-$$"
MYSQL_PORT="${NOTI_MYSQL_PORT:-13306}"
REDIS_PORT="${NOTI_REDIS_PORT:-16379}"
DB="ruan_noti_verify"

# 每次运行随机生成临时容器口令（不打印、不落盘；可用环境变量覆盖）
random_hex() {
    if command -v openssl >/dev/null 2>&1; then
        openssl rand -hex 16
    else
        python3 -c 'import secrets; print(secrets.token_hex(16))'
    fi
}
db_cred_hex="${NOTI_TEMP_MYSQL_CRED:-$(random_hex)}"
cache_cred_hex="${NOTI_TEMP_REDIS_CRED:-$(random_hex)}"
export NOTI_SMOKE_DB_PASSWORD="$db_cred_hex"
export NOTI_SMOKE_REDIS_PASSWORD="$cache_cred_hex"

cleanup() {
    docker rm -f "$MYSQL_CONTAINER" "$REDIS_CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

docker run -d --name "$MYSQL_CONTAINER" -p "127.0.0.1:${MYSQL_PORT}:3306" \
    -e "MYSQL_ROOT_PASSWORD=${db_cred_hex}" -e "MYSQL_DATABASE=${DB}" mysql:8.0 >/dev/null
docker run -d --name "$REDIS_CONTAINER" -p "127.0.0.1:${REDIS_PORT}:6379" \
    redis:7 redis-server --requirepass "$cache_cred_hex" >/dev/null

for _ in $(seq 1 60); do
    if docker exec -i -e "MYSQL_PWD=${db_cred_hex}" "$MYSQL_CONTAINER" mysql -uroot --skip-column-names -e "SELECT 1" >/dev/null 2>&1; then
        break
    fi
    sleep 1
done
for _ in $(seq 1 30); do
    if docker exec -i -e "REDISCLI_AUTH=${cache_cred_hex}" "$REDIS_CONTAINER" redis-cli PING 2>/dev/null | grep -q PONG; then
        break
    fi
    sleep 1
done

cd "$ROOT"
mvn -B -o -pl ruan-starter -am -Dnoti.smoke.mysql=true \
    -Dtest=NotificationMysqlSmokeTest -Dsurefire.failIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false \
    -DfailIfNoTests=false -Djacoco.skip=true test
