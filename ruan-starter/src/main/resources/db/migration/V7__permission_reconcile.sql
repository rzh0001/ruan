-- ============================================================================
-- V7: 权限码 / 权限加固幂等收敛（reconcile）
--
-- 目的：修复「草稿 V5/V6 已经 success 的环境只做 flyway repair 也无法补码」的问题。
--   repair 只刷新 checksum，不会让已经 success 的草稿 V5 / V6 重新执行：草稿 V5 若少码
--   会永久缺权限码，草稿 V6 的加固逻辑也不会再跑。V7 不依赖任何 Java 测试夹具，
--   96 个权限码在本文件中写死，且整段 SQL 幂等、可重复执行：
--     * 已应用【最终版 V5/V6】的库执行本脚本 = 全量 no-op；
--     * 只应用过【草稿 V5/V6】的库执行本脚本 = 补齐缺失的权限码种子、
--       admin/user 授权，并重复 V6 的幂等加固 DDL/DML。
--
-- 幂等策略：
--   * 种子/授权：permission_code 与 (role_id, permission_id) 均有 UNIQUE 约束，
--     配合 INSERT IGNORE，重复执行不会产生重复行；id 每次用 UUID_TO_BIN(UUID()) 生成，
--     不会撞主键。
--   * DDL：MySQL 8 不支持 CREATE INDEX IF NOT EXISTS / ADD COLUMN IF NOT EXISTS，
--     统一用 information_schema + PREPARE/EXECUTE 动态 SQL 做存在性判断，可安全重复执行。
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) 补齐 sys_permission 的 96 个三段式权限码种子（写死，不依赖测试夹具）。
--    直接复用 V5 的种子段；permission_code 的 UNIQUE 约束 + INSERT IGNORE 保证幂等。
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN(UUID()), '账户-创建', 'system:account:create', 3, '账户-创建接口权限', 1, 1),
       (UUID_TO_BIN(UUID()), '账户-更新', 'system:account:update', 3, '账户-更新接口权限', 2, 1),
       (UUID_TO_BIN(UUID()), '账户-删除', 'system:account:delete', 3, '账户-删除接口权限', 3, 1),
       (UUID_TO_BIN(UUID()), '账户-查看', 'system:account:view', 3, '账户-查看接口权限', 4, 1),
       (UUID_TO_BIN(UUID()), '账户-导出', 'system:account:export', 3, '账户-导出接口权限', 5, 1),
       (UUID_TO_BIN(UUID()), '账户-统计', 'system:account:count', 3, '账户-统计接口权限', 6, 1),
       (UUID_TO_BIN(UUID()), '角色-创建', 'system:role:create', 3, '角色-创建接口权限', 7, 1),
       (UUID_TO_BIN(UUID()), '角色-更新', 'system:role:update', 3, '角色-更新接口权限', 8, 1),
       (UUID_TO_BIN(UUID()), '角色-删除', 'system:role:delete', 3, '角色-删除接口权限', 9, 1),
       (UUID_TO_BIN(UUID()), '角色-查看', 'system:role:view', 3, '角色-查看接口权限', 10, 1),
       (UUID_TO_BIN(UUID()), '角色-导出', 'system:role:export', 3, '角色-导出接口权限', 11, 1),
       (UUID_TO_BIN(UUID()), '角色-统计', 'system:role:count', 3, '角色-统计接口权限', 12, 1),
       (UUID_TO_BIN(UUID()), '部门-创建', 'system:dept:create', 3, '部门-创建接口权限', 13, 1),
       (UUID_TO_BIN(UUID()), '部门-更新', 'system:dept:update', 3, '部门-更新接口权限', 14, 1),
       (UUID_TO_BIN(UUID()), '部门-删除', 'system:dept:delete', 3, '部门-删除接口权限', 15, 1),
       (UUID_TO_BIN(UUID()), '部门-查看', 'system:dept:view', 3, '部门-查看接口权限', 16, 1),
       (UUID_TO_BIN(UUID()), '部门-导出', 'system:dept:export', 3, '部门-导出接口权限', 17, 1),
       (UUID_TO_BIN(UUID()), '部门-统计', 'system:dept:count', 3, '部门-统计接口权限', 18, 1),
       (UUID_TO_BIN(UUID()), '菜单-创建', 'system:menu:create', 3, '菜单-创建接口权限', 19, 1),
       (UUID_TO_BIN(UUID()), '菜单-更新', 'system:menu:update', 3, '菜单-更新接口权限', 20, 1),
       (UUID_TO_BIN(UUID()), '菜单-删除', 'system:menu:delete', 3, '菜单-删除接口权限', 21, 1),
       (UUID_TO_BIN(UUID()), '菜单-查看', 'system:menu:view', 3, '菜单-查看接口权限', 22, 1),
       (UUID_TO_BIN(UUID()), '菜单-导出', 'system:menu:export', 3, '菜单-导出接口权限', 23, 1),
       (UUID_TO_BIN(UUID()), '菜单-统计', 'system:menu:count', 3, '菜单-统计接口权限', 24, 1),
       (UUID_TO_BIN(UUID()), '字典-创建', 'system:dict:create', 3, '字典-创建接口权限', 25, 1),
       (UUID_TO_BIN(UUID()), '字典-更新', 'system:dict:update', 3, '字典-更新接口权限', 26, 1),
       (UUID_TO_BIN(UUID()), '字典-删除', 'system:dict:delete', 3, '字典-删除接口权限', 27, 1),
       (UUID_TO_BIN(UUID()), '字典-查看', 'system:dict:view', 3, '字典-查看接口权限', 28, 1),
       (UUID_TO_BIN(UUID()), '字典-导出', 'system:dict:export', 3, '字典-导出接口权限', 29, 1),
       (UUID_TO_BIN(UUID()), '字典-统计', 'system:dict:count', 3, '字典-统计接口权限', 30, 1),
       (UUID_TO_BIN(UUID()), '字典数据-创建', 'system:dictData:create', 3, '字典数据-创建接口权限', 31, 1),
       (UUID_TO_BIN(UUID()), '字典数据-更新', 'system:dictData:update', 3, '字典数据-更新接口权限', 32, 1),
       (UUID_TO_BIN(UUID()), '字典数据-删除', 'system:dictData:delete', 3, '字典数据-删除接口权限', 33, 1),
       (UUID_TO_BIN(UUID()), '字典数据-查看', 'system:dictData:view', 3, '字典数据-查看接口权限', 34, 1),
       (UUID_TO_BIN(UUID()), '字典数据-导出', 'system:dictData:export', 3, '字典数据-导出接口权限', 35, 1),
       (UUID_TO_BIN(UUID()), '字典数据-统计', 'system:dictData:count', 3, '字典数据-统计接口权限', 36, 1),
       (UUID_TO_BIN(UUID()), '系统配置-创建', 'system:config:create', 3, '系统配置-创建接口权限', 37, 1),
       (UUID_TO_BIN(UUID()), '系统配置-更新', 'system:config:update', 3, '系统配置-更新接口权限', 38, 1),
       (UUID_TO_BIN(UUID()), '系统配置-删除', 'system:config:delete', 3, '系统配置-删除接口权限', 39, 1),
       (UUID_TO_BIN(UUID()), '系统配置-查看', 'system:config:view', 3, '系统配置-查看接口权限', 40, 1),
       (UUID_TO_BIN(UUID()), '系统配置-导出', 'system:config:export', 3, '系统配置-导出接口权限', 41, 1),
       (UUID_TO_BIN(UUID()), '系统配置-统计', 'system:config:count', 3, '系统配置-统计接口权限', 42, 1),
       (UUID_TO_BIN(UUID()), '职位-创建', 'system:position:create', 3, '职位-创建接口权限', 43, 1),
       (UUID_TO_BIN(UUID()), '职位-更新', 'system:position:update', 3, '职位-更新接口权限', 44, 1),
       (UUID_TO_BIN(UUID()), '职位-删除', 'system:position:delete', 3, '职位-删除接口权限', 45, 1),
       (UUID_TO_BIN(UUID()), '职位-查看', 'system:position:view', 3, '职位-查看接口权限', 46, 1),
       (UUID_TO_BIN(UUID()), '职位-导出', 'system:position:export', 3, '职位-导出接口权限', 47, 1),
       (UUID_TO_BIN(UUID()), '职位-统计', 'system:position:count', 3, '职位-统计接口权限', 48, 1),
       (UUID_TO_BIN(UUID()), '权限-创建', 'system:permission:create', 3, '权限-创建接口权限', 49, 1),
       (UUID_TO_BIN(UUID()), '权限-更新', 'system:permission:update', 3, '权限-更新接口权限', 50, 1),
       (UUID_TO_BIN(UUID()), '权限-删除', 'system:permission:delete', 3, '权限-删除接口权限', 51, 1),
       (UUID_TO_BIN(UUID()), '权限-查看', 'system:permission:view', 3, '权限-查看接口权限', 52, 1),
       (UUID_TO_BIN(UUID()), '权限-导出', 'system:permission:export', 3, '权限-导出接口权限', 53, 1),
       (UUID_TO_BIN(UUID()), '权限-统计', 'system:permission:count', 3, '权限-统计接口权限', 54, 1),
       (UUID_TO_BIN(UUID()), '登录日志-创建', 'system:loginLog:create', 3, '登录日志-创建接口权限', 55, 1),
       (UUID_TO_BIN(UUID()), '登录日志-更新', 'system:loginLog:update', 3, '登录日志-更新接口权限', 56, 1),
       (UUID_TO_BIN(UUID()), '登录日志-删除', 'system:loginLog:delete', 3, '登录日志-删除接口权限', 57, 1),
       (UUID_TO_BIN(UUID()), '登录日志-查看', 'system:loginLog:view', 3, '登录日志-查看接口权限', 58, 1),
       (UUID_TO_BIN(UUID()), '登录日志-导出', 'system:loginLog:export', 3, '登录日志-导出接口权限', 59, 1),
       (UUID_TO_BIN(UUID()), '登录日志-统计', 'system:loginLog:count', 3, '登录日志-统计接口权限', 60, 1),
       (UUID_TO_BIN(UUID()), '角色权限关联-创建', 'system:rolePermission:create', 3, '角色权限关联-创建接口权限', 61, 1),
       (UUID_TO_BIN(UUID()), '角色权限关联-更新', 'system:rolePermission:update', 3, '角色权限关联-更新接口权限', 62, 1),
       (UUID_TO_BIN(UUID()), '角色权限关联-删除', 'system:rolePermission:delete', 3, '角色权限关联-删除接口权限', 63, 1),
       (UUID_TO_BIN(UUID()), '角色权限关联-查看', 'system:rolePermission:view', 3, '角色权限关联-查看接口权限', 64, 1),
       (UUID_TO_BIN(UUID()), '角色菜单关联-创建', 'system:roleMenu:create', 3, '角色菜单关联-创建接口权限', 65, 1),
       (UUID_TO_BIN(UUID()), '角色菜单关联-更新', 'system:roleMenu:update', 3, '角色菜单关联-更新接口权限', 66, 1),
       (UUID_TO_BIN(UUID()), '角色菜单关联-删除', 'system:roleMenu:delete', 3, '角色菜单关联-删除接口权限', 67, 1),
       (UUID_TO_BIN(UUID()), '角色菜单关联-查看', 'system:roleMenu:view', 3, '角色菜单关联-查看接口权限', 68, 1),
       (UUID_TO_BIN(UUID()), '账户角色关联-创建', 'system:accountRole:create', 3, '账户角色关联-创建接口权限', 69, 1),
       (UUID_TO_BIN(UUID()), '账户角色关联-更新', 'system:accountRole:update', 3, '账户角色关联-更新接口权限', 70, 1),
       (UUID_TO_BIN(UUID()), '账户角色关联-删除', 'system:accountRole:delete', 3, '账户角色关联-删除接口权限', 71, 1),
       (UUID_TO_BIN(UUID()), '账户角色关联-查看', 'system:accountRole:view', 3, '账户角色关联-查看接口权限', 72, 1),
       (UUID_TO_BIN(UUID()), '数据权限-创建', 'system:dataPermission:create', 3, '数据权限-创建接口权限', 73, 1),
       (UUID_TO_BIN(UUID()), '数据权限-更新', 'system:dataPermission:update', 3, '数据权限-更新接口权限', 74, 1),
       (UUID_TO_BIN(UUID()), '数据权限-删除', 'system:dataPermission:delete', 3, '数据权限-删除接口权限', 75, 1),
       (UUID_TO_BIN(UUID()), '数据权限-查看', 'system:dataPermission:view', 3, '数据权限-查看接口权限', 76, 1),
       (UUID_TO_BIN(UUID()), '任务信息-创建', 'job:jobInfo:create', 3, '任务信息-创建接口权限', 77, 1),
       (UUID_TO_BIN(UUID()), '任务信息-更新', 'job:jobInfo:update', 3, '任务信息-更新接口权限', 78, 1),
       (UUID_TO_BIN(UUID()), '任务信息-删除', 'job:jobInfo:delete', 3, '任务信息-删除接口权限', 79, 1),
       (UUID_TO_BIN(UUID()), '任务信息-查看', 'job:jobInfo:view', 3, '任务信息-查看接口权限', 80, 1),
       (UUID_TO_BIN(UUID()), '任务信息-导出', 'job:jobInfo:export', 3, '任务信息-导出接口权限', 81, 1),
       (UUID_TO_BIN(UUID()), '任务信息-统计', 'job:jobInfo:count', 3, '任务信息-统计接口权限', 82, 1),
       (UUID_TO_BIN(UUID()), '任务日志-创建', 'job:jobLog:create', 3, '任务日志-创建接口权限', 83, 1),
       (UUID_TO_BIN(UUID()), '任务日志-更新', 'job:jobLog:update', 3, '任务日志-更新接口权限', 84, 1),
       (UUID_TO_BIN(UUID()), '任务日志-删除', 'job:jobLog:delete', 3, '任务日志-删除接口权限', 85, 1),
       (UUID_TO_BIN(UUID()), '任务日志-查看', 'job:jobLog:view', 3, '任务日志-查看接口权限', 86, 1),
       (UUID_TO_BIN(UUID()), '任务日志-导出', 'job:jobLog:export', 3, '任务日志-导出接口权限', 87, 1),
       (UUID_TO_BIN(UUID()), '任务日志-统计', 'job:jobLog:count', 3, '任务日志-统计接口权限', 88, 1),
       (UUID_TO_BIN(UUID()), '我的文件-创建', 'file:my:create', 3, '我的文件-创建接口权限', 89, 1),
       (UUID_TO_BIN(UUID()), '我的文件-更新', 'file:my:update', 3, '我的文件-更新接口权限', 90, 1),
       (UUID_TO_BIN(UUID()), '我的文件-删除', 'file:my:delete', 3, '我的文件-删除接口权限', 91, 1),
       (UUID_TO_BIN(UUID()), '我的文件-查看', 'file:my:view', 3, '我的文件-查看接口权限', 92, 1),
       (UUID_TO_BIN(UUID()), '文件配置-创建', 'file:config:create', 3, '文件配置-创建接口权限', 93, 1),
       (UUID_TO_BIN(UUID()), '文件配置-更新', 'file:config:update', 3, '文件配置-更新接口权限', 94, 1),
       (UUID_TO_BIN(UUID()), '文件配置-删除', 'file:config:delete', 3, '文件配置-删除接口权限', 95, 1),
       (UUID_TO_BIN(UUID()), '文件配置-查看', 'file:config:view', 3, '文件配置-查看接口权限', 96, 1);

-- ----------------------------------------------------------------------------
-- 2) 补齐 admin 角色（role id = 018cc251-f400-71d7-834f-5e1cc912b79f）的全部 96 个授权。
--    写法同 V5：INSERT IGNORE + SELECT permission_id WHERE permission_code IN (...)，
--    依赖 uk_role_permission(role_id, permission_id) + INSERT IGNORE 保证幂等。
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), p.id
FROM sys_permission p
WHERE p.permission_code IN (
    'system:account:create',
    'system:account:update',
    'system:account:delete',
    'system:account:view',
    'system:account:export',
    'system:account:count',
    'system:role:create',
    'system:role:update',
    'system:role:delete',
    'system:role:view',
    'system:role:export',
    'system:role:count',
    'system:dept:create',
    'system:dept:update',
    'system:dept:delete',
    'system:dept:view',
    'system:dept:export',
    'system:dept:count',
    'system:menu:create',
    'system:menu:update',
    'system:menu:delete',
    'system:menu:view',
    'system:menu:export',
    'system:menu:count',
    'system:dict:create',
    'system:dict:update',
    'system:dict:delete',
    'system:dict:view',
    'system:dict:export',
    'system:dict:count',
    'system:dictData:create',
    'system:dictData:update',
    'system:dictData:delete',
    'system:dictData:view',
    'system:dictData:export',
    'system:dictData:count',
    'system:config:create',
    'system:config:update',
    'system:config:delete',
    'system:config:view',
    'system:config:export',
    'system:config:count',
    'system:position:create',
    'system:position:update',
    'system:position:delete',
    'system:position:view',
    'system:position:export',
    'system:position:count',
    'system:permission:create',
    'system:permission:update',
    'system:permission:delete',
    'system:permission:view',
    'system:permission:export',
    'system:permission:count',
    'system:loginLog:create',
    'system:loginLog:update',
    'system:loginLog:delete',
    'system:loginLog:view',
    'system:loginLog:export',
    'system:loginLog:count',
    'system:rolePermission:create',
    'system:rolePermission:update',
    'system:rolePermission:delete',
    'system:rolePermission:view',
    'system:roleMenu:create',
    'system:roleMenu:update',
    'system:roleMenu:delete',
    'system:roleMenu:view',
    'system:accountRole:create',
    'system:accountRole:update',
    'system:accountRole:delete',
    'system:accountRole:view',
    'system:dataPermission:create',
    'system:dataPermission:update',
    'system:dataPermission:delete',
    'system:dataPermission:view',
    'job:jobInfo:create',
    'job:jobInfo:update',
    'job:jobInfo:delete',
    'job:jobInfo:view',
    'job:jobInfo:export',
    'job:jobInfo:count',
    'job:jobLog:create',
    'job:jobLog:update',
    'job:jobLog:delete',
    'job:jobLog:view',
    'job:jobLog:export',
    'job:jobLog:count',
    'file:my:create',
    'file:my:update',
    'file:my:delete',
    'file:my:view',
    'file:config:create',
    'file:config:update',
    'file:config:delete',
    'file:config:view'
);

-- ----------------------------------------------------------------------------
-- 3) 补齐 user 角色（role id = 018cc251-f401-7c58-8b8d-7f32383c0581）的 18 个 :view 只读授权。
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), p.id
FROM sys_permission p
WHERE p.permission_code IN (
    'system:account:view',
    'system:role:view',
    'system:dept:view',
    'system:menu:view',
    'system:dict:view',
    'system:dictData:view',
    'system:config:view',
    'system:position:view',
    'system:permission:view',
    'system:loginLog:view',
    'system:rolePermission:view',
    'system:roleMenu:view',
    'system:accountRole:view',
    'system:dataPermission:view',
    'job:jobInfo:view',
    'job:jobLog:view',
    'file:my:view',
    'file:config:view'
);

-- ----------------------------------------------------------------------------
-- 4) 重复 V6 的幂等加固 DDL / DML（在已应用最终 V6 的库上全部为 no-op）。
-- ----------------------------------------------------------------------------

-- 4.1 收紧数据范围：只保留显式配置的 2~5 档，其余（含旧 DEFAULT 1 的 ALL）落成 NULL。
UPDATE sys_account_dept
   SET data_scope = NULL
 WHERE data_scope IS NULL
    OR data_scope NOT BETWEEN 2 AND 5;

-- 4.2 sys_position 补列（旧 V4 可能未加 dept_id / data_scope）。
SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND COLUMN_NAME = 'dept_id'),
    'SELECT 1',
    'ALTER TABLE sys_position ADD COLUMN dept_id BINARY(16) NULL COMMENT ''职位归属部门ID'' AFTER position_level'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND COLUMN_NAME = 'data_scope'),
    'SELECT 1',
    'ALTER TABLE sys_position ADD COLUMN data_scope TINYINT NULL COMMENT ''职位携带的数据权限范围：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=不指定'' AFTER dept_id'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

-- 4.3 补齐账户-部门关联表索引 idx_ad_account / idx_ad_dept / idx_position_dept（缺则建）。
SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND INDEX_NAME = 'idx_ad_account'),
    'SELECT 1',
    'CREATE INDEX idx_ad_account ON sys_account_dept (account_id)'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND INDEX_NAME = 'idx_ad_dept'),
    'SELECT 1',
    'CREATE INDEX idx_ad_dept ON sys_account_dept (dept_id)'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND INDEX_NAME = 'idx_position_dept'),
    'SELECT 1',
    'CREATE INDEX idx_position_dept ON sys_position (dept_id)'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

-- 4.4 补齐 V3__performance_indexes.sql 的三个索引（旧环境可能漏跑 V3）。
SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND INDEX_NAME = 'idx_login_log_account_time'),
    'SELECT 1',
    'CREATE INDEX idx_login_log_account_time ON sys_login_log (account_id, login_time)'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'idx_account_email'),
    'SELECT 1',
    'CREATE INDEX idx_account_email ON sys_account (email)'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;

SET @ruan_v7_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'idx_account_activation_token'),
    'SELECT 1',
    'CREATE INDEX idx_account_activation_token ON sys_account (activation_token)'
);
PREPARE ruan_v7_stmt FROM @ruan_v7_sql;
EXECUTE ruan_v7_stmt;
DEALLOCATE PREPARE ruan_v7_stmt;
