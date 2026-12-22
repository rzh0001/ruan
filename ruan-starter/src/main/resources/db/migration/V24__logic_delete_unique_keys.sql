-- ============================================================================
-- V24: 全局逻辑删除 — 业务唯一键改为 (业务key..., delete_time)
-- ----------------------------------------------------------------------------
-- 背景：V23 为全部 @Table 实体表追加 deleted + delete_time（双字段方案）后，
--       原业务唯一键（如 uni_login_name、uk_account_role 等）会把已逻辑删除的行
--       一并计入唯一约束，导致「删除后重新创建同名/重新授权同一角色」撞唯一键。
--       本迁移把 14 张有业务唯一键的表的唯一键改为 (业务key..., delete_time)：
--       * 正常行 delete_time = 0 → (业务key, 0) 仍唯一；
--       * 删除行由自定义 DeleteTimeLogicDeleteProcessor 写 delete_time = 毫秒时间戳
--         → (业务key, 时间戳) 与新正常行 (业务key, 0) 不冲突 → 删后重建同名/重新授权成功。
--       * 不再使用生成列（生成列方案已废弃）；delete_time 是普通列，0 是普通值（非 NULL）。
-- 范围：V23 的 24 张表中带业务唯一键的 14 张（其余 10 张无唯一键，含 4 张日志表，无需改造）。
-- 兼容：
--   1. 原唯一索引/约束被 DROP INDEX 移除，语义由新唯一索引（旧名 + _dt 后缀，把 delete_time
--      追加为最后一列）承接，正常行唯一性不变（(业务key, 0) 唯一），已删行不再阻塞重建。
--   2. 原唯一索引被移除后，其依赖的查询/外键索引一并补建（防止索引缺失）：
--      - 普通查询索引：sys_account.login_name、sys_config.config_key、
--        sys_user_file_share.share_code、sys_dict_data(dict_code, dict_value)；
--      - 外键依赖索引（InnoDB 要求外键列存在以该列开头的最左前缀索引）：
--        sys_account_role(account_id)、sys_role_menu(role_id)、
--        sys_role_permission(role_id)、sys_account_dept(account_id) ——
--        原 uk_* 的最左前缀即 account_id/role_id，必须在 DROP INDEX 之前补建，
--        否则 DROP 会因外键约束报错（1035）。其中 idx_ad_account 已由 V6/V7
--        幂等补建，此处仍以 information_schema 判断后执行，重复执行安全。
--   3. 幂等：每个补充索引/唯一键改造都用 information_schema 判断后
--      PREPARE 执行，重复执行安全（沿用 V21/V22 约定）。
--   4. 不改 V1~V23 任何已发布迁移；依赖 V23 的 delete_time 列先执行。
-- 回滚（人工，仅紧急时）：
--   * 先 DROP 新唯一索引、恢复原唯一索引（如 ALTER TABLE sys_account
--     DROP INDEX uni_login_name_dt, ADD UNIQUE INDEX uni_login_name (login_name)），
--     并删除新增的普通索引。
-- ============================================================================

-- ============================================================================
-- 0. 外键依赖索引：在 DROP 原 uk_* 前补建（保障 InnoDB 外键有可用索引）
-- ============================================================================

-- sys_account_role.account_id（原 uk_account_role 最左前缀）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_role'
              AND INDEX_NAME = 'idx_sar_account_id'),
    'SELECT 1',
    'CREATE INDEX idx_sar_account_id ON sys_account_role (account_id)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_role_menu.role_id（原 uk_role_menu 最左前缀）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_menu'
              AND INDEX_NAME = 'idx_srm_role_id'),
    'SELECT 1',
    'CREATE INDEX idx_srm_role_id ON sys_role_menu (role_id)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_role_permission.role_id（原 uk_role_permission 最左前缀）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_permission'
              AND INDEX_NAME = 'idx_srp_role_id'),
    'SELECT 1',
    'CREATE INDEX idx_srp_role_id ON sys_role_permission (role_id)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_account_dept.account_id（原 uk_account_dept 最左前缀；V4 曾因 uk 覆盖而省略）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND INDEX_NAME = 'idx_ad_account'),
    'SELECT 1',
    'CREATE INDEX idx_ad_account ON sys_account_dept (account_id)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- ============================================================================
-- 1. 普通查询索引：原唯一索引移除后需保留按原业务键查询的索引
-- ============================================================================

-- sys_account(login_name)（登录名查询，原仅 uni_login_name 覆盖）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'idx_account_login_name'),
    'SELECT 1',
    'CREATE INDEX idx_account_login_name ON sys_account (login_name)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_config(config_key)（配置键查询，原仅 uk_config_key 覆盖）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_config'
              AND INDEX_NAME = 'idx_config_key'),
    'SELECT 1',
    'CREATE INDEX idx_config_key ON sys_config (config_key)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_user_file_share(share_code)（分享码查询，原仅 uk_share_code 覆盖）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_user_file_share'
              AND INDEX_NAME = 'idx_share_code'),
    'SELECT 1',
    'CREATE INDEX idx_share_code ON sys_user_file_share (share_code)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_dict_data(dict_code, dict_value)（按字典码+键值查询/存在性判断）
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict_data'
              AND INDEX_NAME = 'idx_dict_code_dict_value'),
    'SELECT 1',
    'CREATE INDEX idx_dict_code_dict_value ON sys_dict_data (dict_code, dict_value)'
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- ============================================================================
-- 2. 唯一键改造：DROP 旧唯一索引 + ADD UNIQUE INDEX (业务key..., delete_time)
--    新索引名 = 旧索引名 + _dt。
--    幂等三分支（避免「旧索引被人工删掉但新索引不存在」时静默跳过、表无唯一约束）：
--      a) 旧唯一索引存在           → ALTER TABLE ... DROP INDEX <old>, ADD UNIQUE INDEX <new> (...)
--      b) 旧不存在、新唯一索引存在  → SELECT 1（已完成，跳过）
--      c) 旧、新都不存在           → ALTER TABLE ... ADD UNIQUE INDEX <new> (...)（只补新索引）
--    以旧索引存在为第一条件；旧不存在时用中间 IF 判断新索引是否已存在。
--    单条 ALTER 原子（MySQL 8 InnoDB 原子 DDL）。
-- ============================================================================

-- sys_account：uni_login_name(login_name) -> uni_login_name_dt(login_name, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND INDEX_NAME = 'uni_login_name'),
    'ALTER TABLE sys_account DROP INDEX uni_login_name, ADD UNIQUE INDEX uni_login_name_dt (login_name, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_account'
                  AND INDEX_NAME = 'uni_login_name_dt'),
        'SELECT 1',
        'ALTER TABLE sys_account ADD UNIQUE INDEX uni_login_name_dt (login_name, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_role：role_code(role_code) -> role_code_dt(role_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role'
              AND INDEX_NAME = 'role_code'),
    'ALTER TABLE sys_role DROP INDEX role_code, ADD UNIQUE INDEX role_code_dt (role_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_role'
                  AND INDEX_NAME = 'role_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_role ADD UNIQUE INDEX role_code_dt (role_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_menu：uk_menu_code(menu_code) -> uk_menu_code_dt(menu_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_menu'
              AND INDEX_NAME = 'uk_menu_code'),
    'ALTER TABLE sys_menu DROP INDEX uk_menu_code, ADD UNIQUE INDEX uk_menu_code_dt (menu_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_menu'
                  AND INDEX_NAME = 'uk_menu_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_menu ADD UNIQUE INDEX uk_menu_code_dt (menu_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_permission：uk_permission_code(permission_code) -> uk_permission_code_dt(permission_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_permission'
              AND INDEX_NAME = 'uk_permission_code'),
    'ALTER TABLE sys_permission DROP INDEX uk_permission_code, ADD UNIQUE INDEX uk_permission_code_dt (permission_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_permission'
                  AND INDEX_NAME = 'uk_permission_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_permission ADD UNIQUE INDEX uk_permission_code_dt (permission_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_dept：uk_dept_code(dept_code) -> uk_dept_code_dt(dept_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dept'
              AND INDEX_NAME = 'uk_dept_code'),
    'ALTER TABLE sys_dept DROP INDEX uk_dept_code, ADD UNIQUE INDEX uk_dept_code_dt (dept_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_dept'
                  AND INDEX_NAME = 'uk_dept_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_dept ADD UNIQUE INDEX uk_dept_code_dt (dept_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_position：uk_position_code(position_code) -> uk_position_code_dt(position_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND INDEX_NAME = 'uk_position_code'),
    'ALTER TABLE sys_position DROP INDEX uk_position_code, ADD UNIQUE INDEX uk_position_code_dt (position_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_position'
                  AND INDEX_NAME = 'uk_position_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_position ADD UNIQUE INDEX uk_position_code_dt (position_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_dict：uk_dict_code(dict_code) -> uk_dict_code_dt(dict_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict'
              AND INDEX_NAME = 'uk_dict_code'),
    'ALTER TABLE sys_dict DROP INDEX uk_dict_code, ADD UNIQUE INDEX uk_dict_code_dt (dict_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_dict'
                  AND INDEX_NAME = 'uk_dict_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_dict ADD UNIQUE INDEX uk_dict_code_dt (dict_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_dict_data：uk_dict_code_value(dict_code, dict_value) -> uk_dict_code_value_dt(dict_code, dict_value, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict_data'
              AND INDEX_NAME = 'uk_dict_code_value'),
    'ALTER TABLE sys_dict_data DROP INDEX uk_dict_code_value, ADD UNIQUE INDEX uk_dict_code_value_dt (dict_code, dict_value, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_dict_data'
                  AND INDEX_NAME = 'uk_dict_code_value_dt'),
        'SELECT 1',
        'ALTER TABLE sys_dict_data ADD UNIQUE INDEX uk_dict_code_value_dt (dict_code, dict_value, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_config：uk_config_key(config_key) -> uk_config_key_dt(config_key, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_config'
              AND INDEX_NAME = 'uk_config_key'),
    'ALTER TABLE sys_config DROP INDEX uk_config_key, ADD UNIQUE INDEX uk_config_key_dt (config_key, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_config'
                  AND INDEX_NAME = 'uk_config_key_dt'),
        'SELECT 1',
        'ALTER TABLE sys_config ADD UNIQUE INDEX uk_config_key_dt (config_key, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_user_file_share：uk_share_code(share_code) -> uk_share_code_dt(share_code, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_user_file_share'
              AND INDEX_NAME = 'uk_share_code'),
    'ALTER TABLE sys_user_file_share DROP INDEX uk_share_code, ADD UNIQUE INDEX uk_share_code_dt (share_code, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_user_file_share'
                  AND INDEX_NAME = 'uk_share_code_dt'),
        'SELECT 1',
        'ALTER TABLE sys_user_file_share ADD UNIQUE INDEX uk_share_code_dt (share_code, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_account_role：uk_account_role(account_id, role_id) -> uk_account_role_dt(account_id, role_id, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_role'
              AND INDEX_NAME = 'uk_account_role'),
    'ALTER TABLE sys_account_role DROP INDEX uk_account_role, ADD UNIQUE INDEX uk_account_role_dt (account_id, role_id, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_account_role'
                  AND INDEX_NAME = 'uk_account_role_dt'),
        'SELECT 1',
        'ALTER TABLE sys_account_role ADD UNIQUE INDEX uk_account_role_dt (account_id, role_id, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_role_menu：uk_role_menu(role_id, menu_id) -> uk_role_menu_dt(role_id, menu_id, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_menu'
              AND INDEX_NAME = 'uk_role_menu'),
    'ALTER TABLE sys_role_menu DROP INDEX uk_role_menu, ADD UNIQUE INDEX uk_role_menu_dt (role_id, menu_id, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_role_menu'
                  AND INDEX_NAME = 'uk_role_menu_dt'),
        'SELECT 1',
        'ALTER TABLE sys_role_menu ADD UNIQUE INDEX uk_role_menu_dt (role_id, menu_id, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_role_permission：uk_role_permission(role_id, permission_id) -> uk_role_permission_dt(role_id, permission_id, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_permission'
              AND INDEX_NAME = 'uk_role_permission'),
    'ALTER TABLE sys_role_permission DROP INDEX uk_role_permission, ADD UNIQUE INDEX uk_role_permission_dt (role_id, permission_id, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_role_permission'
                  AND INDEX_NAME = 'uk_role_permission_dt'),
        'SELECT 1',
        'ALTER TABLE sys_role_permission ADD UNIQUE INDEX uk_role_permission_dt (role_id, permission_id, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;

-- sys_account_dept：uk_account_dept(account_id, dept_id) -> uk_account_dept_dt(account_id, dept_id, delete_time)
SET @ruan_v24_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND INDEX_NAME = 'uk_account_dept'),
    'ALTER TABLE sys_account_dept DROP INDEX uk_account_dept, ADD UNIQUE INDEX uk_account_dept_dt (account_id, dept_id, delete_time)',
    IF(
        EXISTS (SELECT 1 FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'sys_account_dept'
                  AND INDEX_NAME = 'uk_account_dept_dt'),
        'SELECT 1',
        'ALTER TABLE sys_account_dept ADD UNIQUE INDEX uk_account_dept_dt (account_id, dept_id, delete_time)'
    )
);
PREPARE ruan_v24_stmt FROM @ruan_v24_sql;
EXECUTE ruan_v24_stmt;
DEALLOCATE PREPARE ruan_v24_stmt;
