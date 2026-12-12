-- ============================================================================
-- V8: 操作审计日志
-- ----------------------------------------------------------------------------
-- 说明：
--   1. 主键沿用项目统一的 UUID_BINARY 规范：BINARY(16) + MyBatis-Flex uuidV7 生成器，
--      与 sys_login_log 等 V1~V7 表保持一致；
--   2. 公共字段沿用 BaseEntity 的 created / created_by / updated / updated_by / version，
--      与现有表一致（工程中没有 created_at 这一命名）；
--   3. 索引按审计日志最常见的查询路径设计：时间倒序、操作人 + 时间、模块 + 时间；
--   4. 建表与建索引均可重复执行（幂等），不会因手工执行过一次而导致部署失败；
--   5. 不修改 V1~V7 的任何文件，避免 checksum mismatch。
-- ============================================================================

CREATE TABLE IF NOT EXISTS sys_operation_log (
    id              BINARY(16)      NOT NULL                COMMENT '主键(UUID v7)',
    module          VARCHAR(64)     NOT NULL                COMMENT '业务模块',
    action          VARCHAR(64)     NOT NULL                COMMENT '操作动作',
    description     VARCHAR(255)    NULL                    COMMENT '操作描述',
    operator_id     BINARY(16)      NULL                    COMMENT '操作人ID（未登录为空）',
    operator_name   VARCHAR(64)     NOT NULL DEFAULT '匿名' COMMENT '操作人名称',
    request_method  VARCHAR(16)     NULL                    COMMENT '请求方法（GET/POST/...）',
    request_url     VARCHAR(512)    NULL                    COMMENT '请求URL（含查询串）',
    ip              VARCHAR(64)     NULL                    COMMENT '客户端IP',
    params          TEXT            NULL                    COMMENT '请求参数（敏感字段已脱敏）',
    cost_ms         BIGINT          NOT NULL DEFAULT 0      COMMENT '执行耗时（毫秒）',
    status          INT             NOT NULL DEFAULT 1      COMMENT '执行状态：1成功 0失败',
    error_info      VARCHAR(1000)   NULL                    COMMENT '异常简要信息',
    operation_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作发生时间',
    created         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BINARY(16)      NULL                    COMMENT '创建人ID',
    updated         DATETIME        NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    updated_by      BINARY(16)      NULL                    COMMENT '修改人ID',
    version         BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '操作审计日志表';

-- MySQL 8 不支持 CREATE INDEX IF NOT EXISTS，沿用 V7 的 information_schema + PREPARE 幂等写法。

SET @ruan_v8_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND INDEX_NAME = 'idx_operation_log_time'),
    'SELECT 1',
    'CREATE INDEX idx_operation_log_time ON sys_operation_log (operation_time)'
);
PREPARE ruan_v8_stmt FROM @ruan_v8_sql;
EXECUTE ruan_v8_stmt;
DEALLOCATE PREPARE ruan_v8_stmt;

SET @ruan_v8_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND INDEX_NAME = 'idx_operation_log_operator'),
    'SELECT 1',
    'CREATE INDEX idx_operation_log_operator ON sys_operation_log (operator_id, operation_time)'
);
PREPARE ruan_v8_stmt FROM @ruan_v8_sql;
EXECUTE ruan_v8_stmt;
DEALLOCATE PREPARE ruan_v8_stmt;

SET @ruan_v8_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND INDEX_NAME = 'idx_operation_log_module'),
    'SELECT 1',
    'CREATE INDEX idx_operation_log_module ON sys_operation_log (module, operation_time)'
);
PREPARE ruan_v8_stmt FROM @ruan_v8_sql;
EXECUTE ruan_v8_stmt;
DEALLOCATE PREPARE ruan_v8_stmt;
