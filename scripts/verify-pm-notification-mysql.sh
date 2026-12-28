#!/usr/bin/env bash
# ============================================================================
# PM 任务通知真库冒烟（不动 dev 3306/6379、不动生产库）
# 起临时 Docker MySQL(13307) + Redis(16381)，由 Spring Boot Flyway 执行 V1..V2，
# 运行 PmNotificationMysqlSmokeTest 后自动删除临时容器与数据；口令随机生成且不打印。
# ============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MYSQL_CONTAINER="ruan-pm-noti-smoke-mysql-$$"
REDIS_CONTAINER="ruan-pm-noti-smoke-redis-$$"
MYSQL_PORT="${PM_NOTI_MYSQL_PORT:-13307}"
REDIS_PORT="${PM_NOTI_REDIS_PORT:-16381}"
DB="ruan_pm_noti_verify"

random_hex() {
    if command -v openssl >/dev/null 2>&1; then
        openssl rand -hex 16
    else
        python3 -c 'import secrets; print(secrets.token_hex(16))'
    fi
}
db_cred_hex="${PM_NOTI_TEMP_MYSQL_CRED:-$(random_hex)}"
cache_cred_hex="${PM_NOTI_TEMP_REDIS_CRED:-$(random_hex)}"
export PM_NOTI_SMOKE_DB_PASSWORD="$db_cred_hex"
export PM_NOTI_SMOKE_REDIS_PASSWORD="$cache_cred_hex"

cleanup() {
    docker rm -f "$MYSQL_CONTAINER" "$REDIS_CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

docker run -d --name "$MYSQL_CONTAINER" -p "127.0.0.1:${MYSQL_PORT}:3306" \
    -e "MYSQL_ROOT_PASSWORD=${db_cred_hex}" -e "MYSQL_DATABASE=${DB}" mysql:8.0 >/dev/null
docker run -d --name "$REDIS_CONTAINER" -p "127.0.0.1:${REDIS_PORT}:6379" \
    redis:7 redis-server --requirepass "$cache_cred_hex" >/dev/null

ready=0
for _ in $(seq 1 120); do
    if docker exec -i -e "MYSQL_PWD=${db_cred_hex}" "$MYSQL_CONTAINER" mysql --default-character-set=utf8mb4 \
            -h127.0.0.1 --protocol=TCP -uroot -D "$DB" --skip-column-names -e "SELECT 1" >/dev/null 2>&1; then
        ready=1
        break
    fi
    sleep 1
done
if [ "$ready" != "1" ]; then
    echo "MySQL 未就绪（等待 120s 后仍无法以口令认证查询）" >&2
    exit 1
fi
for _ in $(seq 1 60); do
    if docker exec -i -e "REDISCLI_AUTH=${cache_cred_hex}" "$REDIS_CONTAINER" redis-cli PING 2>/dev/null | grep -q PONG; then
        break
    fi
    sleep 1
done

cd "$ROOT"
mvn -B -o -pl ruan-starter -am -Dpm.noti.smoke.mysql=true \
    -Dtest=PmNotificationMysqlSmokeTest -Dsurefire.failIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false \
    -DfailIfNoTests=false -Djacoco.skip=true test

MIGRATED=$(docker exec -i -e "MYSQL_PWD=${db_cred_hex}" "$MYSQL_CONTAINER" mysql --default-character-set=utf8mb4 \
    -uroot --skip-column-names "$DB" \
    -e "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1 AND version IN ('1','2');" 2>/dev/null | head -1)
if [ "$MIGRATED" != "2" ]; then
    echo "Flyway V1+V2 未全部成功执行（期望 2，实际 ${MIGRATED:-0}）" >&2
    exit 1
fi
echo "PM 通知真库冒烟通过（Flyway V1+V2 已执行，sys_notification 落库/接收人/排除/幂等/无重复 已验证）"
