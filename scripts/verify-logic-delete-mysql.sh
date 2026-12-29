#!/usr/bin/env bash
# ============================================================================
# 逻辑删除（双字段 deleted + delete_time）真实 MySQL 迁移验证脚本（可重复执行）
# ----------------------------------------------------------------------------
# 说明（为什么不进 JUnit）：
#   - 这是对真实 MySQL 8 的迁移全链路验证（V1 全量初始化 + V2 bot 种子 + V3 删除 pm_project.base_branch + 唯一键场景 + V2 幂等重跑）。
#   - 仓库按 owner 决定「先不加 Testcontainers」，因此本验证以可重复脚本形式固化：
#     每次运行由 Docker 起一个临时 mysql:8.0 容器（独立端口/库），跑完即删，
#     不动任何现有容器或 dev 库（默认 3307，避开 dev 的 3306）。
#   - 覆盖：V1+V2+V3 三个迁移执行、deleted/delete_time 列 38 张、20 个 *_dt 唯一索引 +
#     sys_notification.uk_noti_idempotency（共 21 个以 delete_time 结尾的唯一键；sys_api_key 仅 key 单列唯一）、
#     FK CASCADE 保留、删后重建同名（单列 + 复合）、重复 active 报 1062、V2 幂等重跑、
#     毫秒时间戳表达式为 13 位整数、
#     P2 逻辑删后按 user_id / file_id / 主键查询均查不到（deleted=0 自动过滤）、
#     终态不含已退役的 sys:apikey:manage（sys_permission / sys_role_permission 均无残留；权限码总数 139）、
#     单条主键路径带限定列条件（sys_api_key.account_id = UNHEX(REPLACE('uuid','-',''))）在真 MySQL 可执行
#     且 UPDATE/DELETE 只命中本账户行（越权条件命中 0 行）、
#     「API 密钥」一级菜单（sys_menu 归属 ruan-admin + admin/user 两条 sys_role_menu 授权）、
#     sys_app 2 条元数据种子与 sys_menu.app_id 归属（20 条 ruan-admin + 4 条 pm-workspace）、
#     V2 仅 5 个 bot 账户与 user 角色绑定（不含凭据、API Key、项目/任务/通知种子）。
#
# 用法：  bash scripts/verify-logic-delete-mysql.sh
# 依赖：  docker（本地已有 mysql:8.0 镜像即可；无外网要求）
# 退出码：0 全部通过；非 0 失败（会打印失败项并清理容器）
# ============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MIGRATION_DIR="$ROOT/ruan-starter/src/main/resources/db/migration"

IMAGE="${IMAGE:-mysql:8.0}"
PORT="${PORT:-3307}"
DB="${DB:-ruan_verify_dl}"
ROOT_PWD="${ROOT_PWD:-verify_root_pwd}"
CONTAINER="${CONTAINER:-ruan-migr-verify-$$}"
MYSQL=(docker exec -i "$CONTAINER" mysql --default-character-set=utf8mb4 -uroot "-p${ROOT_PWD}" --skip-column-names)

PASS=0
FAIL=0

pass() { PASS=$((PASS + 1)); echo "  [PASS] $1"; }
fail() { FAIL=$((FAIL + 1)); echo "  [FAIL] $1" >&2; }

assert_eq() { # actual expected msg
    if [ "$1" = "$2" ]; then pass "$3 (=$2)"; else fail "$3: expected [$2] got [$1]"; fi
}

assert_contains() { # haystack needle msg
    case "$1" in
        *"$2"*) pass "$3" ;;
        *) fail "$3: expected to contain [$2], got [$1]" ;;
    esac
}

cleanup() {
    docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

echo "== 1. 启动临时 MySQL 容器 ($IMAGE, 端口 $PORT, 库 $DB, 容器 $CONTAINER) =="
if ! docker image inspect "$IMAGE" >/dev/null 2>&1; then
    echo "本地无镜像 $IMAGE，尝试拉取…" >&2
    docker pull "$IMAGE" >&2
fi
cleanup
docker run -d --name "$CONTAINER" -p "${PORT}:3306" \
    -e "MYSQL_ROOT_PASSWORD=${ROOT_PWD}" -e "MYSQL_DATABASE=${DB}" "$IMAGE" >/dev/null

echo "  等待 mysqld 就绪（轮询真实认证查询，避免临时初始化阶段误判）…"
# 不要用 `mysqladmin ping`：mysql:8.0 官方镜像初始化时先起一个 skip-grant-tables 的临时实例，
# 此时 ping 会返回成功，但 root 密码尚未生效、正式实例未监听，紧接的查询会报 1045/2002。
# 改为轮询真实认证查询：`SELECT 1` 能成功（root 密码生效、正式实例可连）后才 break。
READY=0
for _ in $(seq 1 120); do
    if docker exec -i "$CONTAINER" mysql --default-character-set=utf8mb4 -uroot "-p${ROOT_PWD}" \
            --skip-column-names -e "SELECT 1" >/dev/null 2>&1; then
        READY=1; break
    fi
    sleep 1
done
if [ "$READY" != "1" ]; then
    echo "MySQL 未就绪（等待 120s 后仍无法认证查询）" >&2; exit 1
fi
MYSQL_VER=$("${MYSQL[@]}" -e "SELECT VERSION();" 2>/dev/null | head -1)
echo "  MySQL 版本: $MYSQL_VER"
case "$MYSQL_VER" in
    8.*) pass "MySQL 8.x" ;;
    *) fail "需要 MySQL 8.x，实际 $MYSQL_VER" ;;
esac

echo "== 2. 顺序执行 V1→V2→V3 全部迁移 =="
# 2.1 先只执行 V1（全量初始化），随后顺序执行 V2（bot 种子，幂等）与 V3（DROP COLUMN base_branch）。
V1_FILE="$MIGRATION_DIR/V1__init_full.sql"
V1_OUT=$("${MYSQL[@]}" "$DB" < "$V1_FILE" 2>&1 | grep -v 'Using a password' | grep -i 'ERROR' || true)
if [ -z "$V1_OUT" ]; then pass "V1 建表无 ERROR"; else fail "V1 执行失败: $V1_OUT"; fi

MIG_FAIL=''
for f in $(ls "$MIGRATION_DIR"/V*.sql | sort -V); do
    name="$(basename "$f")"
    if [ "$name" = "V1__init_full.sql" ]; then
        continue
    fi
    out=$("${MYSQL[@]}" "$DB" < "$f" 2>&1 | grep -v 'Using a password' | grep -i 'ERROR' || true)
    if [ -n "$out" ]; then
        echo "  [FAIL] $name: $out" >&2
        MIG_FAIL=1
        break
    fi
done
if [ -z "$MIG_FAIL" ]; then pass "V2+V3 全部迁移无 ERROR"; else fail "迁移执行失败"; fi
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='pm_project' AND COLUMN_NAME='base_branch';" 2>/dev/null | head -1)" "0" "V3 后 pm_project.base_branch 列已删除"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_account WHERE login_name IN ('bot_zongzhi','bot_laoba','bot_reviewer','bot_tester','bot_deploy') AND deleted=0 AND password='!BOT_PASSWORD_UNSET!';" 2>/dev/null | head -1)" "5" "V1+V2+V3 后种子 5 个不可登录占位 bot 账户"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_account_role sar JOIN sys_account a ON a.id=sar.account_id WHERE a.login_name IN ('bot_zongzhi','bot_laoba','bot_reviewer','bot_tester','bot_deploy') AND sar.role_id=0x018CC251F4017C588B8D7F32383C0581 AND sar.deleted=0;" 2>/dev/null | head -1)" "5" "V1+V2+V3 后 5 个 bot 均绑定 user 角色"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT (SELECT COUNT(*) FROM sys_api_key)+(SELECT COUNT(*) FROM pm_project)+(SELECT COUNT(*) FROM pm_task)+(SELECT COUNT(*) FROM sys_notification);" 2>/dev/null | head -1)" "0" "V2 不种子 API Key/项目/任务/通知"

# 2.2 P2：sys_user_file 插入 → 逻辑删（deleted=1 + delete_time）→ 按 user_id / file_id / 主键均查不到
SEED_USER=$(echo "$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)")
SEED_FILE=$(echo "$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)")
SEED_UF=$(echo "$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)")
"${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_user_file (id, user_id, file_id, folder_id, file_name, is_favorite, deleted_at, created, version, deleted, delete_time)
VALUES (UNHEX('$SEED_UF'), UNHEX('$SEED_USER'), UNHEX('$SEED_FILE'), NULL, 'p2-active.txt', 0, NULL, NOW(), 0, 0, 0);" 2>/dev/null
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_user_file WHERE deleted = 0 AND id = UNHEX('$SEED_UF');" 2>/dev/null | head -1)" "1" "P2 插入 active 行可见"
"${MYSQL[@]}" "$DB" -e "
UPDATE sys_user_file SET deleted = 1, delete_time = ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)
 WHERE id = UNHEX('$SEED_UF') AND deleted = 0;" 2>/dev/null
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_user_file WHERE id = UNHEX('$SEED_UF') AND deleted = 1;" 2>/dev/null | head -1)" "1" "P2 逻辑删后行仍存在（deleted=1）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_user_file WHERE deleted = 0 AND user_id = UNHEX('$SEED_USER');" 2>/dev/null | head -1)" "0" "P2 按 user_id 分页查询（deleted=0）查不到已逻辑删行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_user_file WHERE deleted = 0 AND file_id = UNHEX('$SEED_FILE');" 2>/dev/null | head -1)" "0" "P2 按 file_id 查询（deleted=0）查不到已逻辑删行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_user_file WHERE deleted = 0 AND id = UNHEX('$SEED_UF');" 2>/dev/null | head -1)" "0" "P2 getById（deleted=0）查不到已逻辑删行"

echo "== 3. 结构核对（information_schema） =="
Q="SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='$DB' AND COLUMN_NAME="
assert_eq "$("${MYSQL[@]}" -e "${Q}'deleted';" 2>/dev/null)" "38" "deleted 列数（V1 终态：39 张业务/系统表除 sys_file_upload_log 外的 38 张，QRTZ 11 张不计）"
assert_eq "$("${MYSQL[@]}" -e "${Q}'delete_time';" 2>/dev/null)" "38" "delete_time 列数（同 deleted）"
assert_eq "$("${MYSQL[@]}" -e "${Q}'is_del';" 2>/dev/null)" "0" "is_del 列数(应为 0)"
assert_eq "$("${MYSQL[@]}" -e "SELECT COUNT(DISTINCT CONCAT(TABLE_NAME,'.',INDEX_NAME)) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='$DB' AND INDEX_NAME LIKE '%\\_dt' AND NON_UNIQUE=0;" 2>/dev/null)" "20" "以 _dt 结尾的唯一索引数（20）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='$DB' AND INDEX_NAME='uk_noti_idempotency' AND COLUMN_NAME='delete_time' AND SEQ_IN_INDEX=3 AND NON_UNIQUE=0;" 2>/dev/null)" "1" "sys_notification.uk_noti_idempotency 以 delete_time 为末列（第 21 个 delete_time 唯一键）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(COUNT(*),',',SUM(COLUMN_NAME='delete_time')) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='$DB' AND TABLE_NAME='sys_api_key' AND INDEX_NAME='uk_sys_api_key_key' AND NON_UNIQUE=0;" 2>/dev/null)" "1,0" "sys_api_key 唯一键仅 key 单列（不含 delete_time）"
assert_eq "$("${MYSQL[@]}" -e "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='$DB' AND INDEX_NAME IN ('uni_login_name','role_code','uk_menu_code','uk_permission_code','uk_dept_code','uk_dict_code','uk_dict_code_value','uk_config_key','uk_position_code','uk_share_code','uk_account_role','uk_role_menu','uk_role_permission','uk_account_dept');" 2>/dev/null)" "0" "旧唯一索引已全部删除"
assert_eq "$("${MYSQL[@]}" -e "SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA='$DB' AND DELETE_RULE='CASCADE' AND TABLE_NAME IN ('sys_account_role','sys_role_menu','sys_role_permission','sys_account_dept');" 2>/dev/null)" "7" "4 张 FK 关联表 CASCADE 外键数(fk_sar_*×2 + fk_srm_*×2 + fk_srp_*×2 + fk_ad_account×1)"
assert_eq "$("${MYSQL[@]}" -e "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='$DB' AND COLUMN_NAME='deleted' AND TABLE_NAME IN ('sys_login_log','sys_operation_log','job_log','sys_password_history');" 2>/dev/null)" "4" "4 张日志表有 deleted 列"
assert_eq "$("${MYSQL[@]}" -e "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='$DB' AND COLUMN_NAME='deleted' AND TABLE_NAME IN ('sys_file_upload_log') OR (TABLE_SCHEMA='$DB' AND COLUMN_NAME='deleted' AND TABLE_NAME LIKE 'QRTZ%');" 2>/dev/null)" "0" "无实体/框架表无 deleted 列"

echo "== 4. 毫秒时间戳表达式 =="
MS=$("${MYSQL[@]}" "$DB" -e "SELECT ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000);" 2>/dev/null | head -1)
case "$MS" in
    [0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]) pass "毫秒表达式返回 13 位整数 ($MS)" ;;
    *) fail "毫秒表达式应返回 13 位整数，实际 [$MS]" ;;
esac

echo "== 5. 唯一键场景：sys_account.login_name（单列） =="
# 5.1 重复 active 插入 admin -> 1062，且键名为 uni_login_name_dt
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, created, version, deleted, delete_time)
VALUES (UNHEX(REPLACE(UUID(),'-','')), 'admin', 'x', 0, 'n', '', '', '', 1, 1, '', NOW(), 0, 0, 0);" 2>&1 | grep -v 'Using a password' || true)
assert_contains "$OUT" "1062" "重复 active admin 报 1062"
assert_contains "$OUT" "uni_login_name_dt" "冲突键为 sys_account.uni_login_name_dt"

# 5.2 双字段逻辑删 admin（与 DeleteTimeLogicDeleteProcessor 相同的 SET 表达式） -> 重插 admin 成功
"${MYSQL[@]}" "$DB" -e "
UPDATE sys_account SET deleted = 1, delete_time = ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)
 WHERE login_name = 'admin' AND deleted = 0;" 2>/dev/null
DEL_TS=$("${MYSQL[@]}" "$DB" -e "SELECT delete_time FROM sys_account WHERE login_name='admin' AND deleted=1 LIMIT 1;" 2>/dev/null | head -1)
case "$DEL_TS" in
    ''|0) fail "逻辑删后 delete_time 应为非 0 时间戳，实际 [$DEL_TS]" ;;
    *) pass "逻辑删后 deleted=1 且 delete_time 非 0 ($DEL_TS)" ;;
esac
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, created, version, deleted, delete_time)
VALUES (UNHEX(REPLACE(UUID(),'-','')), 'admin', 'y', 0, 'n2', '', '', '', 1, 1, '', NOW(), 0, 0, 0);" 2>&1 | grep -v 'Using a password' || true)
if [ -z "$OUT" ]; then pass "逻辑删后重插同名 admin 成功"; else fail "逻辑删后重插 admin 失败: $OUT"; fi
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_account WHERE login_name='admin' AND deleted=0;" 2>/dev/null | head -1)" "1" "admin active 行数=1（删1建1）"

# 5.3 再删再插也成功（3 行：2 删 1 active；不同 delete_time 不撞唯一键）
"${MYSQL[@]}" "$DB" -e "
UPDATE sys_account SET deleted = 1, delete_time = ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)
 WHERE login_name = 'admin' AND deleted = 0;" 2>/dev/null
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, created, version, deleted, delete_time)
VALUES (UNHEX(REPLACE(UUID(),'-','')), 'admin', 'z', 0, 'n3', '', '', '', 1, 1, '', NOW(), 0, 0, 0);" 2>&1 | grep -v 'Using a password' || true)
if [ -z "$OUT" ]; then pass "再删再插 admin 成功"; else fail "再删再插 admin 失败: $OUT"; fi
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_account WHERE login_name='admin';" 2>/dev/null | head -1)" "3" "admin 共 3 行（2 删 1 active）"

# 5.4 反证：只把 deleted=1 而不写 delete_time（仍 0）→ 新 active 同名仍撞 1062（证明必须同写 delete_time）
"${MYSQL[@]}" "$DB" -e "
UPDATE sys_account SET deleted = 1 WHERE login_name='admin' AND deleted = 0;" 2>/dev/null
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, created, version, deleted, delete_time)
VALUES (UNHEX(REPLACE(UUID(),'-','')), 'admin', 'w', 0, 'n4', '', '', '', 1, 1, '', NOW(), 0, 0, 0);" 2>&1 | grep -v 'Using a password' || true)
assert_contains "$OUT" "1062" "反证：deleted=1 但 delete_time=0 仍阻塞同名重建（必须同写时间戳）"

echo "== 6. 复合唯一键：sys_dict_data(dict_code, dict_value) =="
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, deleted, delete_time)
VALUES (UNHEX(REPLACE(UUID(),'-','')), 'job_exec_status', 'dup', '0', 0, 0, 0);" 2>&1 | grep -v 'Using a password' || true)
assert_contains "$OUT" "1062" "复合 active 重复报 1062"
assert_contains "$OUT" "uk_dict_code_value_dt" "冲突键为 uk_dict_code_value_dt"
"${MYSQL[@]}" "$DB" -e "
UPDATE sys_dict_data SET deleted = 1, delete_time = ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)
 WHERE dict_code='job_exec_status' AND dict_value='0' AND deleted=0;" 2>/dev/null
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, deleted, delete_time)
VALUES (UNHEX(REPLACE(UUID(),'-','')), 'job_exec_status', 'new0', '0', 0, 0, 0);" 2>&1 | grep -v 'Using a password' || true)
if [ -z "$OUT" ]; then pass "复合键逻辑删后重插成功"; else fail "复合键重插失败: $OUT"; fi

echo "== 7. 复合唯一键：sys_account_role(account_id, role_id) =="
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_account_role (id, account_id, role_id, deleted, delete_time)
SELECT UNHEX(REPLACE(UUID(),'-','')), account_id, role_id, 0, 0 FROM sys_account_role WHERE deleted=0 LIMIT 1;" 2>&1 | grep -v 'Using a password' || true)
assert_contains "$OUT" "1062" "关联表复合 active 重复报 1062"
assert_contains "$OUT" "uk_account_role_dt" "冲突键为 uk_account_role_dt"
"${MYSQL[@]}" "$DB" -e "
UPDATE sys_account_role SET deleted = 1, delete_time = ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000) WHERE deleted=0;" 2>/dev/null
OUT=$("${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_account_role (id, account_id, role_id, deleted, delete_time)
SELECT UNHEX(REPLACE(UUID(),'-','')), account_id, role_id, 0, 0 FROM sys_account_role WHERE deleted=1 LIMIT 1;" 2>&1 | grep -v 'Using a password' || true)
if [ -z "$OUT" ]; then pass "关联表复合键逻辑删后重插成功"; else fail "关联表复合键重插失败: $OUT"; fi

echo "== 8. 幂等重跑 V2（固定 UUID + INSERT IGNORE） =="
COUNT_SQL="SELECT CONCAT((SELECT COUNT(*) FROM sys_account),(SELECT COUNT(*) FROM sys_api_key),(SELECT COUNT(*) FROM pm_project),(SELECT COUNT(*) FROM pm_task),(SELECT COUNT(*) FROM sys_notification),(SELECT COUNT(*) FROM sys_app),(SELECT COUNT(*) FROM sys_menu));"
COUNTS_BEFORE=$("${MYSQL[@]}" "$DB" -e "$COUNT_SQL" 2>/dev/null | head -1)
for f in V2__bot_init.sql; do
    out=$("${MYSQL[@]}" "$DB" < "$MIGRATION_DIR/$f" 2>&1 | grep -v 'Using a password' | grep -i 'ERROR' || true)
    if [ -z "$out" ]; then pass "重跑 $f 无 ERROR"; else fail "重跑 $f 失败: $out"; fi
done
assert_eq "$("${MYSQL[@]}" -e "${Q}'deleted';" 2>/dev/null)" "38" "重跑后 deleted 列数不变"
assert_eq "$("${MYSQL[@]}" -e "${Q}'delete_time';" 2>/dev/null)" "38" "重跑后 delete_time 列数不变"
assert_eq "$("${MYSQL[@]}" "$DB" -e "$COUNT_SQL" 2>/dev/null | head -1)" "$COUNTS_BEFORE" "重跑 V2 后账户/API Key/项目/任务/通知/应用/菜单数量不变"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_account WHERE login_name IN ('bot_zongzhi','bot_laoba','bot_reviewer','bot_tester','bot_deploy') AND deleted=0 AND password='!BOT_PASSWORD_UNSET!';" 2>/dev/null | head -1)" "5" "V2 种子 5 个不可登录占位 bot 账户"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_account_role WHERE id IN (0x018CC251F60170008000000000000001,0x018CC251F60170008000000000000002,0x018CC251F60170008000000000000003,0x018CC251F60170008000000000000004,0x018CC251F60170008000000000000005);" 2>/dev/null | head -1)" "5" "重跑 V2 后 5 条 bot 角色绑定固定主键行未新增"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT (SELECT COUNT(*) FROM sys_api_key)+(SELECT COUNT(*) FROM pm_project)+(SELECT COUNT(*) FROM pm_task)+(SELECT COUNT(*) FROM sys_notification);" 2>/dev/null | head -1)" "0" "V2 不种子 API Key/项目/任务/通知"

echo "== 9. API Key 乐观锁条件更新（revoke / updateScopes 语义） =="
# 9.0 生成 SQL 形态（与服务里 UpdateChain 实际生成的 SQL 一致，乐观锁 version 由框架自动 version = version + 1）：
#     UPDATE `sys_api_key` SET revoked = ?, updated = now(), version = version + 1
#       WHERE id = ? AND revoked = ? AND version = ?
#     关键断言：SET 里 version 只出现 1 次（version = version + 1，不是重复/双递增）；WHERE 里
#     revoked 与 version 各只出现 1 次（无重复条件）。
AK_ID=$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)
AK_KEY="pk_smoke$(date +%s)00000000"
"${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_api_key (id, account_id, name, \`key\`, secret_hash, scopes, revoked, created, version, deleted, delete_time)
VALUES (UNHEX('$AK_ID'), UNHEX('$AK_ID'), 'smoke-key', '$AK_KEY', REPEAT('a', 64), '[]', 0, NOW(), 0, 0, 0);" 2>/dev/null
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(revoked,',',version) FROM sys_api_key WHERE id=UNHEX('$AK_ID');" 2>/dev/null | head -1)" "0,0" "seed sys_api_key(revoked=0,version=0)"

# 9.1 revoke 条件更新：WHERE id=? AND revoked=0 AND version=0 → 影响 1 行，version +1 只一次（无双递增）
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET revoked = 1, version = version + 1 WHERE id = UNHEX('$AK_ID') AND revoked = 0 AND version = 0;
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "1" "revoke 条件更新(revoked=0,version=0) 命中 1 行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(revoked,',',version) FROM sys_api_key WHERE id=UNHEX('$AK_ID');" 2>/dev/null | head -1)" "1,1" "revoke 后 revoked=1 且 version=1（version 只 +1 一次，无双递增）"

# 9.2 并发失败方（同一旧 version=0 再执行同一条件更新）→ 命中 0 行（不会产生第二把有效 key 的路径）
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET revoked = 1, version = version + 1 WHERE id = UNHEX('$AK_ID') AND revoked = 0 AND version = 0;
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "0" "并发失败方条件更新(旧 version=0) 命中 0 行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(revoked,',',version) FROM sys_api_key WHERE id=UNHEX('$AK_ID');" 2>/dev/null | head -1)" "1,1" "失败方不改变行（仍 revoked=1,version=1）"

# 9.3 当前读 FOR UPDATE：条件未命中后必须用当前读确认（可执行、返回最新行）；已吊销 → 幂等判定依据
CUR=$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(revoked,',',version) FROM sys_api_key WHERE id=UNHEX('$AK_ID') FOR UPDATE;" 2>/dev/null | head -1)
assert_eq "$CUR" "1,1" "当前读 SELECT ... FOR UPDATE 可执行并返回最新行(revoked=1,version=1)"

# 9.4 updateScopes 条件更新（revoked=0 条件下）：已吊销行命中 0 行 → 409 依据
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET scopes = JSON_ARRAY('orders:read'), version = version + 1 WHERE id = UNHEX('$AK_ID') AND revoked = 0 AND version = 1;
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "0" "updateScopes 条件更新对已吊销行命中 0 行（不写已吊销行）"

# 9.5 新行（revoked=0,version=0）updateScopes 条件更新 → 1 行，version=1；旧 version=0 再更新 → 0 行
AK2=$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)
"${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_api_key (id, account_id, name, \`key\`, secret_hash, scopes, revoked, created, version, deleted, delete_time)
VALUES (UNHEX('$AK2'), UNHEX('$AK2'), 'smoke-key2', CONCAT('pk_smoke2_', SUBSTRING('$AK2', 1, 16)), REPEAT('b', 64), '[]', 0, NOW(), 0, 0, 0);" 2>/dev/null
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET scopes = JSON_ARRAY('orders:read'), version = version + 1 WHERE id = UNHEX('$AK2') AND revoked = 0 AND version = 0;
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "1" "updateScopes 条件更新(revoked=0,version=0) 命中 1 行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(revoked,',',version) FROM sys_api_key WHERE id=UNHEX('$AK2');" 2>/dev/null | head -1)" "0,1" "updateScopes 后 version=1（revoked 仍 0）"
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET scopes = JSON_ARRAY('file:upload'), version = version + 1 WHERE id = UNHEX('$AK2') AND revoked = 0 AND version = 0;
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "0" "并发 updateScopes 用旧 version=0 命中 0 行"

echo "== 10. 终态权限码（无 sys:apikey:manage）+ 单条路径 account_id 限定条件（真库可执行） =="
# 10.1 终态：sys_permission 不再有 sys:apikey:manage，sys_role_permission 也不再有对应行
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_permission WHERE permission_code='sys:apikey:manage';" 2>/dev/null | head -1)" "0" "终态 sys_permission 无 sys:apikey:manage"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_role_permission rp JOIN sys_permission p ON p.id = rp.permission_id WHERE p.permission_code='sys:apikey:manage';" 2>/dev/null | head -1)" "0" "终态 sys_role_permission 无对应授权"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_permission WHERE permission_code IS NOT NULL AND permission_code <> '';" 2>/dev/null | head -1)" "139" "权限码总数 96 基线 + 1 扩展（job:jobLog:logView）+ 6 system:app + 36 PM = 139"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_permission WHERE permission_code LIKE 'system:app:%';" 2>/dev/null | head -1)" "6" "system:app 6 个权限码"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_permission WHERE permission_code LIKE 'pm:%';" 2>/dev/null | head -1)" "36" "PM 36 个权限码"
# 10.2 单条路径的带限定列条件 SQL 在真 MySQL 可执行：WHERE id=? AND sys_api_key.account_id = UNHEX(REPLACE('uuid','-',''))
SR_ACC_A=$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)
SR_ACC_B=$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)
SR_KEY_A=$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)
SR_KEY_B=$("${MYSQL[@]}" "$DB" -e "SELECT HEX(UNHEX(REPLACE(UUID(),'-','')))" 2>/dev/null | head -1)
SR_ACC_A_UUID=$(printf '%s-%s-%s-%s-%s' "${SR_ACC_A:0:8}" "${SR_ACC_A:8:4}" "${SR_ACC_A:12:4}" "${SR_ACC_A:16:4}" "${SR_ACC_A:20:12}")
SR_ACC_B_UUID=$(printf '%s-%s-%s-%s-%s' "${SR_ACC_B:0:8}" "${SR_ACC_B:8:4}" "${SR_ACC_B:12:4}" "${SR_ACC_B:16:4}" "${SR_ACC_B:20:12}")
"${MYSQL[@]}" "$DB" -e "
INSERT INTO sys_api_key (id, account_id, name, \`key\`, secret_hash, scopes, revoked, created, version, deleted, delete_time)
VALUES (UNHEX('$SR_KEY_A'), UNHEX('$SR_ACC_A'), 'sr-key-a', CONCAT('pk_sra_', SUBSTRING('$SR_KEY_A',1,16)), REPEAT('c',64), '[]', 0, NOW(), 0, 0, 0),
       (UNHEX('$SR_KEY_B'), UNHEX('$SR_ACC_B'), 'sr-key-b', CONCAT('pk_srb_', SUBSTRING('$SR_KEY_B',1,16)), REPEAT('d',64), '[]', 0, NOW(), 0, 0, 0);" 2>/dev/null
# UPDATE 形态（单条 updateById 的 prepareAuth 追加）：只命中本账户行，不影响其他账户行
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET name='sr-renamed' WHERE id = UNHEX('$SR_KEY_A') AND sys_api_key.account_id = UNHEX(REPLACE('$SR_ACC_A_UUID','-',''));
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "1" "单条 UPDATE + sys_api_key.account_id 限定：命中本账户行 1 行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT name FROM sys_api_key WHERE id=UNHEX('$SR_KEY_A');" 2>/dev/null | head -1)" "sr-renamed" "单条 UPDATE 后本账户行已改"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT name FROM sys_api_key WHERE id=UNHEX('$SR_KEY_B');" 2>/dev/null | head -1)" "sr-key-b" "其他账户行未被影响"
# 用 A 的 account_id 条件去改 B 的 key：命中 0 行（越权被条件拦住）
AFF=$("${MYSQL[@]}" "$DB" -e "
UPDATE sys_api_key SET name='sr-should-not-change' WHERE id = UNHEX('$SR_KEY_B') AND sys_api_key.account_id = UNHEX(REPLACE('$SR_ACC_A_UUID','-',''));
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "0" "单条 UPDATE 用他人 account_id 条件：命中 0 行（越权不改）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT name FROM sys_api_key WHERE id=UNHEX('$SR_KEY_B');" 2>/dev/null | head -1)" "sr-key-b" "越权 UPDATE 后其他账户行名不变"
# DELETE 形态（单条 deleteById 的 prepareAuth 追加）：只删本账户行
AFF=$("${MYSQL[@]}" "$DB" -e "
DELETE FROM sys_api_key WHERE id = UNHEX('$SR_KEY_A') AND sys_api_key.account_id = UNHEX(REPLACE('$SR_ACC_A_UUID','-',''));
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "1" "单条 DELETE + sys_api_key.account_id 限定：命中本账户行 1 行"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_api_key WHERE id=UNHEX('$SR_KEY_A');" 2>/dev/null | head -1)" "0" "单条 DELETE 后本账户行已删"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_api_key WHERE id=UNHEX('$SR_KEY_B');" 2>/dev/null | head -1)" "1" "单条 DELETE 其他账户行保留"
# 单条 DELETE 用 A 的 account_id 去删 B 的 key：命中 0 行
AFF=$("${MYSQL[@]}" "$DB" -e "
DELETE FROM sys_api_key WHERE id = UNHEX('$SR_KEY_B') AND sys_api_key.account_id = UNHEX(REPLACE('$SR_ACC_A_UUID','-',''));
SELECT ROW_COUNT();" 2>/dev/null | tail -1)
assert_eq "$AFF" "0" "单条 DELETE 用他人 account_id 条件：命中 0 行（越权不删）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_api_key WHERE id=UNHEX('$SR_KEY_B');" 2>/dev/null | head -1)" "1" "越权 DELETE 后其他账户行保留"

echo "== 11. 一级菜单「API 密钥」种子（sys_menu + admin/user 授权） =="
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT CONCAT(menu_name,',',menu_code,',',IFNULL(parent_id,'NULL'),',',menu_type,',',path,',',component,',',icon,',',IFNULL(permission_code,'NULL'),',',sort_order,',',status,',',is_hidden) FROM sys_menu WHERE menu_code='api-key';" 2>/dev/null | head -1)" \
    "API 密钥,api-key,NULL,2,/api-key,/api-key/page,Key,NULL,6,1,0" \
    "一级菜单行字段完整（parent_id NULL、menu_type 2、path /api-key、component /api-key/page、icon Key、permission_code NULL、sort_order 6、status 1、is_hidden 0）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_role_menu rm JOIN sys_menu m ON m.id = rm.menu_id WHERE m.menu_code='api-key';" 2>/dev/null | head -1)" "2" "有两条 sys_role_menu 授权（admin + user）"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_role_menu rm JOIN sys_menu m ON m.id = rm.menu_id JOIN sys_role r ON r.id = rm.role_id WHERE m.menu_code='api-key' AND r.role_code IN ('admin','user');" 2>/dev/null | head -1)" "2" "授权角色包含 admin 与 user"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_role_menu rm JOIN sys_menu m ON m.id = rm.menu_id WHERE m.menu_code='api-key' AND m.permission_code IS NULL;" 2>/dev/null | head -1)" "2" "菜单 permission_code=NULL 且已授权（无权限码门槛）"

echo "== 12. 应用种子与菜单归属（sys_app + sys_menu.app_id） =="
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_app WHERE deleted=0 AND status=1;" 2>/dev/null | head -1)" "2" "sys_app 启用种子 2 条"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT GROUP_CONCAT(CONCAT(app_code,':',base_path,':',default_path,':',sort_order) ORDER BY sort_order SEPARATOR '|') FROM sys_app WHERE deleted=0;" 2>/dev/null)" "ruan-admin:/:/dashboard:10|pm-workspace:/pm:/pm/project:20" "sys_app 两条种子字段"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_menu m JOIN sys_app a ON a.id=m.app_id WHERE a.app_code='ruan-admin' AND m.deleted=0;" 2>/dev/null)" "20" "ruan-admin 归属菜单 20 条"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_menu m JOIN sys_app a ON a.id=m.app_id WHERE a.app_code='pm-workspace' AND m.deleted=0;" 2>/dev/null)" "4" "pm-workspace 归属菜单 4 条"
assert_eq "$("${MYSQL[@]}" "$DB" -e "SELECT COUNT(*) FROM sys_menu WHERE parent_id IS NOT NULL AND deleted=0 AND NOT EXISTS (SELECT 1 FROM sys_menu p WHERE p.id = sys_menu.parent_id AND p.app_id = sys_menu.app_id);" 2>/dev/null)" "0" "不存在跨应用父子菜单"

echo
echo "== 结果: PASS=$PASS FAIL=$FAIL =="
if [ "$FAIL" != "0" ]; then
    exit 1
fi
echo "全部通过（临时容器将由 trap 清理）"
