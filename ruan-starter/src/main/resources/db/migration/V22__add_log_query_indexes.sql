-- ============================================================================
-- V22: 日志类大表查询索引（sys_login_log / job_log / sys_operation_log）
-- ----------------------------------------------------------------------------
-- 说明：
--   1. 依据实际查询路径补索引：
--      - sys_login_log：按 login_time 排序/范围过滤；按 status 过滤 + login_time 排序/时间窗口统计
--        （现有仅 V3 的 (account_id, login_time) 与 V21 的 (updated)）；
--      - job_log：/job/log/page、/job/log/list 按 job_name 过滤并按 updated 排序
--        （updated 索引已由 V21 创建），另补 (job_name, created)、(status, created)、(start_time) 以支撑
--        按任务名/状态过滤与时间排序、开始时间范围检索；
--      - sys_operation_log：/api/system/sys-operation-log/page 支持 status 过滤 + operation_time 排序，
--        现有 V8 的三个索引（operation_time、operator_id+operation_time、module+operation_time）都不覆盖 status。
--   2. 仅新增索引，不改表结构/数据；使用 information_schema + PREPARE 幂等写法
--      （MySQL 8 不支持 CREATE INDEX IF NOT EXISTS），重复执行安全。
--   3. 不重复创建 V3/V8/V21 已存在的索引名。
-- ============================================================================

-- 登录日志按登录时间排序/范围检索
SET @ruan_v22_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND INDEX_NAME = 'idx_sys_login_log_login_time'),
    'SELECT 1',
    'CREATE INDEX idx_sys_login_log_login_time ON sys_login_log (login_time)'
);
PREPARE ruan_v22_stmt FROM @ruan_v22_sql;
EXECUTE ruan_v22_stmt;
DEALLOCATE PREPARE ruan_v22_stmt;

-- 登录日志按状态过滤 + 登录时间排序/窗口统计
SET @ruan_v22_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND INDEX_NAME = 'idx_sys_login_log_status_login_time'),
    'SELECT 1',
    'CREATE INDEX idx_sys_login_log_status_login_time ON sys_login_log (status, login_time)'
);
PREPARE ruan_v22_stmt FROM @ruan_v22_sql;
EXECUTE ruan_v22_stmt;
DEALLOCATE PREPARE ruan_v22_stmt;

-- 任务日志按任务名过滤 + 创建时间排序
SET @ruan_v22_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_log'
              AND INDEX_NAME = 'idx_job_log_job_name_created'),
    'SELECT 1',
    'CREATE INDEX idx_job_log_job_name_created ON job_log (job_name, created)'
);
PREPARE ruan_v22_stmt FROM @ruan_v22_sql;
EXECUTE ruan_v22_stmt;
DEALLOCATE PREPARE ruan_v22_stmt;

-- 任务日志按执行状态过滤 + 创建时间排序
SET @ruan_v22_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_log'
              AND INDEX_NAME = 'idx_job_log_status_created'),
    'SELECT 1',
    'CREATE INDEX idx_job_log_status_created ON job_log (status, created)'
);
PREPARE ruan_v22_stmt FROM @ruan_v22_sql;
EXECUTE ruan_v22_stmt;
DEALLOCATE PREPARE ruan_v22_stmt;

-- 任务日志按执行开始时间范围检索
SET @ruan_v22_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_log'
              AND INDEX_NAME = 'idx_job_log_start_time'),
    'SELECT 1',
    'CREATE INDEX idx_job_log_start_time ON job_log (start_time)'
);
PREPARE ruan_v22_stmt FROM @ruan_v22_sql;
EXECUTE ruan_v22_stmt;
DEALLOCATE PREPARE ruan_v22_stmt;

-- 操作审计按执行状态过滤 + 操作时间排序
SET @ruan_v22_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND INDEX_NAME = 'idx_operation_log_status_time'),
    'SELECT 1',
    'CREATE INDEX idx_operation_log_status_time ON sys_operation_log (status, operation_time)'
);
PREPARE ruan_v22_stmt FROM @ruan_v22_sql;
EXECUTE ruan_v22_stmt;
DEALLOCATE PREPARE ruan_v22_stmt;
