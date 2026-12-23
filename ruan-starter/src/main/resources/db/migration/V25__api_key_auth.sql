-- ============================================================================
-- V25: API Key 认证基建 — sys_api_key 建表 + sys_operation_log 审计三列 + 索引
-- ----------------------------------------------------------------------------
-- 说明：
--   1. sys_api_key（全局认证基建表，不属于任何业务模块）：
--      - 一把 key 绑定一个 sys_account.id 与一组 scope（技术白名单，JSON 数组，默认 []）；
--      - key（公开标识 pk_...）可进日志/审计，secret（sk_...）仅创建时展示一次，库里只存
--        secret_hash = hex(SHA-256(secret))（64 位小写 hex，不存明文）；
--      - revoked=1 表示业务吊销（与逻辑删除 deleted 分工：不物理删除、不逻辑删除行，退役只靠
--        revoked=1 / expires_at，保留历史审计归属）；
--      - key 字符串永不复用：uk_sys_api_key_key 为 UNIQUE KEY (`key`)（不含 delete_time，
--        行不删除，唯一键无需差分）。
--   2. sys_operation_log 审计三列（均 NULL 可空，历史数据保持 NULL，不改任何数据）：
--      - auth_type  VARCHAR(16) 认证方式（web / apikey，单一来源见 API-Key认证-系统基建 §5）；
--      - api_key    VARCHAR(32) API Key 公开标识（web 请求为 NULL）；
--      - trace_id   VARCHAR(64) 链路追踪号（MDC traceId）；
--      对 api_key、trace_id 建普通索引；同时给 sys_api_key 建 (account_id)、(`key`) 索引。
--   3. 幂等写法：建表用 CREATE TABLE IF NOT EXISTS；加列先查 information_schema.COLUMNS
--      （不存在才 ALTER）；建索引先查 information_schema.STATISTICS（不存在才 CREATE INDEX）；
--      均走 PREPARE 执行，沿用 V21/V22 约定，重复执行安全（MySQL 8 不支持
--      CREATE INDEX IF NOT EXISTS / ADD COLUMN IF NOT EXISTS）。
--   4. 仅新增对象，不改 V1~V24 任何已发布迁移、不改任何数据。
-- ============================================================================

-- ============================================================================
-- 1. sys_api_key 表（API Key 认证基建）
-- ============================================================================
CREATE TABLE IF NOT EXISTS sys_api_key
(
    id          BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    account_id  BINARY(16)   NOT NULL COMMENT '绑定的sys_account.id',
    name        VARCHAR(100) NOT NULL COMMENT 'Key名称/用途',
    `key`       VARCHAR(32)  NOT NULL COMMENT '公开标识，如pk_8f3a1b2c；格式 pk_[0-9a-z]{8,28}',
    secret_hash VARCHAR(64)  NOT NULL COMMENT 'hex(SHA-256(secret))，64位小写hex，不存明文',
    scopes      JSON         NOT NULL COMMENT '技术白名单：允许的接口code数组，默认[]；不授予业务权限',
    last_used_at DATETIME    NULL COMMENT '最后使用时间（节流更新，>60s才写库）',
    expires_at  DATETIME     NULL COMMENT '过期时间，NULL=永不过期',
    revoked     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否吊销：0=正常，1=已吊销（业务状态，与deleted分工）',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_api_key_key (`key`),
    KEY idx_sys_api_key_account (account_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'API Key(key+secret认证)';

-- 账户维度的 Key 列表查询索引（重复执行幂等）
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_api_key'
              AND INDEX_NAME = 'idx_sys_api_key_account'),
    'SELECT 1',
    'CREATE INDEX idx_sys_api_key_account ON sys_api_key (account_id)'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- 公开标识唯一索引（key 字符串永不复用；重复执行幂等）
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_api_key'
              AND INDEX_NAME = 'uk_sys_api_key_key'),
    'SELECT 1',
    'CREATE UNIQUE INDEX uk_sys_api_key_key ON sys_api_key (`key`)'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- ============================================================================
-- 2. sys_operation_log 审计三列：auth_type / api_key / trace_id
-- ============================================================================

-- 认证方式（web / apikey）
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND COLUMN_NAME = 'auth_type'),
    'SELECT 1',
    'ALTER TABLE sys_operation_log ADD COLUMN auth_type VARCHAR(16) NULL COMMENT ''认证方式：web=普通会话，apikey=API Key'' AFTER ip'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- API Key 公开标识（web 请求为 NULL）
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND COLUMN_NAME = 'api_key'),
    'SELECT 1',
    'ALTER TABLE sys_operation_log ADD COLUMN api_key VARCHAR(32) NULL COMMENT ''API Key公开标识（web请求为NULL）'' AFTER auth_type'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- 链路追踪号（MDC traceId）
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND COLUMN_NAME = 'trace_id'),
    'SELECT 1',
    'ALTER TABLE sys_operation_log ADD COLUMN trace_id VARCHAR(64) NULL COMMENT ''链路追踪号（MDC traceId）'' AFTER api_key'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- ============================================================================
-- 3. 审计三列索引：api_key、trace_id 普通索引
-- ============================================================================

-- 按 API Key 公开标识检索审计记录
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND INDEX_NAME = 'idx_operation_log_api_key'),
    'SELECT 1',
    'CREATE INDEX idx_operation_log_api_key ON sys_operation_log (api_key)'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- 按链路追踪号检索审计记录
SET @ruan_v25_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_operation_log'
              AND INDEX_NAME = 'idx_operation_log_trace_id'),
    'SELECT 1',
    'CREATE INDEX idx_operation_log_trace_id ON sys_operation_log (trace_id)'
);
PREPARE ruan_v25_stmt FROM @ruan_v25_sql;
EXECUTE ruan_v25_stmt;
DEALLOCATE PREPARE ruan_v25_stmt;

-- ============================================================================
-- 4. API Key 管理权限码种子：sys:apikey:manage（系统管理员；仅授予 admin 角色）
--    - 三段式扩展码（资源 apikey，动作 manage，属 §5「权限码 sys:apikey:manage（系统管理员）」）；
--    - 仅种子并授予超管角色 admin（018cc251-f400-71d7-834f-5e1cc912b79f），普通用户不授予；
--    - INSERT IGNORE + 固定 UUID v7 幂等，不修改 V5/V16 等已发布迁移。
-- ============================================================================

INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (
  UUID_TO_BIN('0192a000-0000-7000-8000-000000000001'),
  'API Key-管理', 'sys:apikey:manage', 3, 'API Key 生命周期管理接口权限（系统管理员）', 97, 1
);

INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN('0192a000-0000-7000-8000-000000000002'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), p.id
FROM sys_permission p
WHERE p.permission_code = 'sys:apikey:manage';
