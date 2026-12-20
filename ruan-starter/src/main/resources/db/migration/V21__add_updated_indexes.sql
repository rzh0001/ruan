-- ============================================================================
-- V21: 分页/列表默认排序索引（updated）
-- ----------------------------------------------------------------------------
-- 说明：
--   BaseServiceImpl 的 pageWithQuery/listWithQuery/exportData 默认 ORDER BY updated DESC，
--   但全库无 updated 索引，排序退化为 filesort（全量排序后取前 N 行）。
--   本迁移为所有走通用分页查询的表补 (updated) 索引，使 ORDER BY updated DESC LIMIT N
--   可按索引倒序扫描并提前终止，消除 filesort。
--   仅新增索引，不改任何表结构/数据；使用 information_schema + PREPARE 幂等写法
--   （MySQL 8 不支持 CREATE INDEX IF NOT EXISTS），重复执行安全。
-- ============================================================================

-- 账户
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'idx_sys_account_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_account_updated ON sys_account (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 角色
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role'
              AND INDEX_NAME = 'idx_sys_role_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_role_updated ON sys_role (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 部门
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dept'
              AND INDEX_NAME = 'idx_sys_dept_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_dept_updated ON sys_dept (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 职位
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND INDEX_NAME = 'idx_sys_position_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_position_updated ON sys_position (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 字典
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict'
              AND INDEX_NAME = 'idx_sys_dict_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_dict_updated ON sys_dict (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 字典数据
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict_data'
              AND INDEX_NAME = 'idx_sys_dict_data_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_dict_data_updated ON sys_dict_data (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 菜单
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_menu'
              AND INDEX_NAME = 'idx_sys_menu_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_menu_updated ON sys_menu (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 配置
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_config'
              AND INDEX_NAME = 'idx_sys_config_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_config_updated ON sys_config (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 权限
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_permission'
              AND INDEX_NAME = 'idx_sys_permission_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_permission_updated ON sys_permission (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 登录日志
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND INDEX_NAME = 'idx_sys_login_log_updated'),
    'SELECT 1',
    'CREATE INDEX idx_sys_login_log_updated ON sys_login_log (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 定时任务
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_info'
              AND INDEX_NAME = 'idx_job_info_updated'),
    'SELECT 1',
    'CREATE INDEX idx_job_info_updated ON job_info (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;

-- 任务日志
SET @ruan_v21_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_log'
              AND INDEX_NAME = 'idx_job_log_updated'),
    'SELECT 1',
    'CREATE INDEX idx_job_log_updated ON job_log (updated)'
);
PREPARE ruan_v21_stmt FROM @ruan_v21_sql;
EXECUTE ruan_v21_stmt;
DEALLOCATE PREPARE ruan_v21_stmt;
