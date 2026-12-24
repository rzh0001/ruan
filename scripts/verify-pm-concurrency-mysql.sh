#!/usr/bin/env bash
# ============================================================================
# PM 模块真库/真事务并发 409 行为级冒烟（可重复执行，不动 dev 库 3306/6379）
# ----------------------------------------------------------------------------
# 说明（为什么不进默认 mvn clean test）：
#   - 默认门禁不连外部数据库；本验证用 Docker 起临时 mysql:8.0(3307)+redis:7(6380)，
#     在空库上由 Spring Boot Flyway 真实执行 V1→V28、真实 MyBatis-Flex + 事务管理器 +
#     Redis/@Idempotent 基础设施，调用真实 Service/Controller 断言并发 409 四项与真库写路径。
#   - 对应 JUnit：ruan-starter/src/test/java/com/ruanzh/PmConcurrencyMysqlSmokeTest.java
#     （@EnabledIfSystemProperty(named="pm.smoke.mysql", matches="true")，默认门禁跳过）。
#
# 用法：  bash scripts/verify-pm-concurrency-mysql.sh
# 依赖：  docker（本地已有 mysql:8.0 / redis:7 镜像）、mvn、/tmp/ruan-m2 本地仓库
# 退出码：0 全部通过；非 0 失败（trap 自动清理本次起的临时容器）
# ============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MYSQL_IMAGE="${MYSQL_IMAGE:-mysql:8.0}"
REDIS_IMAGE="${REDIS_IMAGE:-redis:7}"
MYSQL_PORT="${MYSQL_PORT:-3307}"
REDIS_PORT="${REDIS_PORT:-6380}"
DB="${DB:-ruan_verify_pm}"
ROOT_PWD="${ROOT_PWD:-verify_root_pwd}"
REDIS_PWD="${REDIS_PWD:-verify_redis}"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-ruan-pm-smoke-mysql-$$}"
REDIS_CONTAINER="${REDIS_CONTAINER:-ruan-pm-smoke-redis-$$}"

cleanup() {
    docker rm -f "$MYSQL_CONTAINER" "$REDIS_CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

echo "== 1. 启动临时 MySQL(${MYSQL_PORT}) + Redis(${REDIS_PORT}) 容器 =="
for img in "$MYSQL_IMAGE" "$REDIS_IMAGE"; do
    if ! docker image inspect "$img" >/dev/null 2>&1; then
        echo "本地无镜像 $img，尝试拉取…" >&2
        docker pull "$img" >&2
    fi
done
cleanup
docker run -d --name "$MYSQL_CONTAINER" -p "${MYSQL_PORT}:3306" \
    -e "MYSQL_ROOT_PASSWORD=${ROOT_PWD}" -e "MYSQL_DATABASE=${DB}" "$MYSQL_IMAGE" >/dev/null
docker run -d --name "$REDIS_CONTAINER" -p "${REDIS_PORT}:6379" \
    "$REDIS_IMAGE" redis-server --requirepass "$REDIS_PWD" >/dev/null

echo "  等待 MySQL 真实认证查询就绪（避开 mysql:8.0 初始化期 skip-grant-tables 误判）…"
READY=0
for _ in $(seq 1 120); do
    if docker exec -i "$MYSQL_CONTAINER" mysql --default-character-set=utf8mb4 -uroot "-p${ROOT_PWD}" \
            --skip-column-names -e "SELECT 1" >/dev/null 2>&1; then
        READY=1; break
    fi
    sleep 1
done
if [ "$READY" != "1" ]; then
    echo "MySQL 未就绪（等待 120s 后仍无法认证查询）" >&2; exit 1
fi

echo "  等待 Redis 认证就绪…"
READY=0
for _ in $(seq 1 60); do
    if docker exec -i "$REDIS_CONTAINER" redis-cli -a "$REDIS_PWD" PING 2>/dev/null | grep -q PONG; then
        READY=1; break
    fi
    sleep 1
done
if [ "$READY" != "1" ]; then
    echo "Redis 未就绪（等待 60s 后仍无法认证）" >&2; exit 1
fi

echo "== 2. 运行真实 Spring 上下文并发 409 冒烟（Flyway V1→V28 在空库自动执行） =="
cd "$ROOT"
mvn -B -o -Dmaven.repo.local=/tmp/ruan-m2 \
    -Dpm.smoke.mysql=true \
    -Dtest=PmConcurrencyMysqlSmokeTest \
    -Dsurefire.failIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false \
    test 2>&1 | tee /tmp/pm-concurrency-mysql-smoke.log | grep -E '\[SMOKE\]|Tests run:|BUILD|Flyway|ERROR\]' || true
test "${PIPESTATUS[0]}" -eq 0

echo "== 3. 核对 Flyway 迁移版本 1..28 全部成功 =="
MIGRATED=$(docker exec -i "$MYSQL_CONTAINER" mysql --default-character-set=utf8mb4 -uroot "-p${ROOT_PWD}" \
    --skip-column-names "$DB" -e "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1 AND CAST(version AS UNSIGNED) BETWEEN 1 AND 28;" 2>/dev/null | head -1)
echo "  Flyway 成功版本数: ${MIGRATED}/28"
if [ "$MIGRATED" != "28" ]; then
    echo "Flyway 版本数不符（期望 28）" >&2; exit 1
fi
echo "== 冒烟通过 =="
