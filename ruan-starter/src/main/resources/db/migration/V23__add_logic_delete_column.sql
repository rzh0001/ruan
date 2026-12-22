-- ============================================================================
-- V23: 全局逻辑删除 — 全部 @Table 实体表追加 deleted + delete_time 两列
-- ----------------------------------------------------------------------------
-- 说明：
--   1. 按《数据库设计规范》全局删除策略（双字段方案，对齐芋道 ruoyi-vue-pro）：
--      BaseEntity 统一带两列，全部 24 张 @Table 实体表均追加：
--        deleted     TINYINT(1) NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除'
--        delete_time BIGINT     NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'
--      deleted 是唯一的逻辑删除列（@Column(isLogicDelete=true)）；delete_time 是普通列，
--      不参与逻辑删除判断，只用于唯一键 (业务key, delete_time) 的差分。
--      其中 20 张业务/关联表参与逻辑删除；4 张日志表
--      （sys_login_log / sys_operation_log / job_log / sys_password_history）
--      同样带两列但 deleted 恒为 0、delete_time 恒为 0，不提供删除功能（只增不改不删）。
--      sys_file_upload_log 无实体（未接入），不在此列；QRTZ_* 调度表框架托管，
--      不改造；dev_* 已由 V2 废弃。
--   2. 幂等写法：先查 information_schema.COLUMNS，列不存在才 ALTER，
--      沿用 V21/V22 的 information_schema + PREPARE 约定，重复执行安全。
--      每张表的 deleted / delete_time 各自独立判断，两列都已在时全部走 SELECT 1。
--   3. 仅追加列，不改任何数据；不改 V1~V22 任何已发布迁移。
--   4. 与 V24 的配套关系：V24 为本迁移中带业务唯一键的表把唯一键改为
--      (业务key..., delete_time)（去掉旧的唯一约束）；在 delete_time 列存在之前 V24 无法执行，
--      两者必须按 V23 → V24 顺序执行（Flyway 保证）。
-- ============================================================================

-- 账户（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_account ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_account ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 角色（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_role ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_role ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 菜单（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_menu'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_menu ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_menu'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_menu ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 权限（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_permission'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_permission ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_permission'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_permission ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 部门（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dept'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_dept ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dept'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_dept ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 职位（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_position ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_position'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_position ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 字典（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_dict ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_dict ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 字典数据（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict_data'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_dict_data ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_dict_data'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_dict_data ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 系统配置（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_config'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_config ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_config'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_config ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 定时任务（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_info'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE job_info ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_info'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE job_info ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 文件存储配置（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_file_config'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_file_config ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_file_config'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_file_config ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 文件记录（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_file'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_file ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_file'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_file ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 用户文件文件夹（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_file_folder'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_file_folder ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_file_folder'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_file_folder ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 用户文件关联/我的文件（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_user_file'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_user_file ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_user_file'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_user_file ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 用户文件分享（业务主表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_user_file_share'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_user_file_share ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_user_file_share'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_user_file_share ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 账户角色关联表（关联表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_role'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_account_role ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_role'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_account_role ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 角色菜单关联表（关联表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_menu'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_role_menu ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_menu'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_role_menu ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 角色权限关联表（关联表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_permission'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_role_permission ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role_permission'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_role_permission ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 账户部门关联表（关联表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_account_dept ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_account_dept'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_account_dept ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 数据权限授权表（关联/授权表）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_data_permission'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_data_permission ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_data_permission'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_data_permission ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 登录日志（日志表：deleted 恒为 0，不提供删除功能）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_login_log ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_login_log'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_login_log ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 操作审计日志（日志表：deleted 恒为 0，不提供删除功能）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_operation_log ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_operation_log ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 定时任务执行日志（日志表：deleted 恒为 0，不提供删除功能）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_log'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE job_log ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'job_log'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE job_log ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

-- 账户密码历史（日志表：deleted 恒为 0，不提供删除功能）
SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_password_history'
              AND COLUMN_NAME = 'deleted'),
    'SELECT 1',
    'ALTER TABLE sys_password_history ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''删除标记：0=正常，1=已删除'' AFTER version'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;

SET @ruan_v23_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_password_history'
              AND COLUMN_NAME = 'delete_time'),
    'SELECT 1',
    'ALTER TABLE sys_password_history ADD COLUMN delete_time BIGINT NOT NULL DEFAULT 0 COMMENT ''删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'' AFTER deleted'
);
PREPARE ruan_v23_stmt FROM @ruan_v23_sql;
EXECUTE ruan_v23_stmt;
DEALLOCATE PREPARE ruan_v23_stmt;
