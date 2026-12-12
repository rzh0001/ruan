-- ============================================================================
-- V6: 权限 / 多部门数据模型加固（幂等修复迁移）
--
-- ⚠️ 已应用过草稿 V4 的环境：须先执行 `flyway repair` 刷新 V4 的 checksum，
--    否则 Flyway 会在 V4 处因 checksum mismatch 直接失败。新库按
--    V1 → V2 → V3 → V4 → V5 → V6 → V7 顺序正常执行，无需 repair。
--    注意：`flyway repair` 只刷新校验和，不会让已经 success 的草稿 V5 / V6 重跑；
--    这类环境不要指望"repair 后重跑 V6"——要么删除 flyway_schema_history 中 V5/V6 记录
--    让 Flyway 重新执行，要么（推荐）直接靠 V7__permission_reconcile.sql 幂等收敛。
--
-- 幂等策略：MySQL 8 不支持 CREATE INDEX IF NOT EXISTS / ADD COLUMN IF NOT EXISTS，
--           故统一用 information_schema + PREPARE/EXECUTE 动态 SQL 做存在性判断，
--           可安全重复执行，也可在已手工修复过的库上执行。
--
-- 修复内容：
--   1) sys_account_dept.data_scope：非 2~5（含旧默认值 1=ALL 复制来的值）与 NULL
--      一律收紧为 NULL，走「继承角色/职位」，避免存量 DEFAULT 1 造成的权限放大；
--   2) 补齐 idx_ad_account / idx_ad_dept / idx_position_dept 及 V3 三索引（若不存在）；
--   3) sys_position 缺 dept_id / data_scope 列时补列。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 收紧数据范围：只保留显式配置的 2~5 档，其余（含旧 DEFAULT 1 的 ALL）落成 NULL。
--    NULL → NULL 是空操作，但显式写出以表明「NULL 表示继承」的契约语义。
-- ----------------------------------------------------------------------------
UPDATE sys_account_dept
   SET data_scope = NULL
 WHERE data_scope IS NULL
    OR data_scope NOT BETWEEN 2 AND 5;

-- ----------------------------------------------------------------------------
-- 2) sys_position 补列（旧 V4 可能未加 dept_id / data_scope）
-- ----------------------------------------------------------------------------
SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND COLUMN_NAME = 'dept_id'),
    'SELECT 1',
    'ALTER TABLE sys_position ADD COLUMN dept_id BINARY(16) NULL COMMENT ''职位归属部门ID'' AFTER position_level'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND COLUMN_NAME = 'data_scope'),
    'SELECT 1',
    'ALTER TABLE sys_position ADD COLUMN data_scope TINYINT NULL COMMENT ''职位携带的数据权限范围：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=不指定'' AFTER dept_id'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

-- ----------------------------------------------------------------------------
-- 3) 补齐账户-部门关联表索引（uk_account_dept 的最左前缀虽覆盖 account_id，
--    但旧 V4 曾显式建 idx_ad_account；为让新旧环境收敛，这里幂等补建）
-- ----------------------------------------------------------------------------
SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND INDEX_NAME = 'idx_ad_account'),
    'SELECT 1',
    'CREATE INDEX idx_ad_account ON sys_account_dept (account_id)'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND INDEX_NAME = 'idx_ad_dept'),
    'SELECT 1',
    'CREATE INDEX idx_ad_dept ON sys_account_dept (dept_id)'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND INDEX_NAME = 'idx_position_dept'),
    'SELECT 1',
    'CREATE INDEX idx_position_dept ON sys_position (dept_id)'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

-- ----------------------------------------------------------------------------
-- 4) 补齐 V3__performance_indexes.sql 的三个索引（旧环境可能漏跑 V3）
-- ----------------------------------------------------------------------------
SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND INDEX_NAME = 'idx_login_log_account_time'),
    'SELECT 1',
    'CREATE INDEX idx_login_log_account_time ON sys_login_log (account_id, login_time)'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'idx_account_email'),
    'SELECT 1',
    'CREATE INDEX idx_account_email ON sys_account (email)'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;

SET @ruan_v6_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'idx_account_activation_token'),
    'SELECT 1',
    'CREATE INDEX idx_account_activation_token ON sys_account (activation_token)'
);
PREPARE ruan_v6_stmt FROM @ruan_v6_sql;
EXECUTE ruan_v6_stmt;
DEALLOCATE PREPARE ruan_v6_stmt;
