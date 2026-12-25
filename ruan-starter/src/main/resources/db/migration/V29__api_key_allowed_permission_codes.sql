-- ============================================================================
-- V29: API Key 权限码上限改造 —— 新增 allowed_permission_codes，废弃旧 scopes
-- ----------------------------------------------------------------------------
-- 依据：API-Key-scope-改造设计议题.md v1.0 §3.2 / §3.3
-- 范围：
--   1) sys_api_key 新增 allowed_permission_codes JSON NOT NULL DEFAULT ('[]')，
--      存放「账户实际可达且 API Key 允许的三段式接口权限码」；空集 [] 表示不允许任何接口
--      （fail-closed，与旧空 scope 语义一致）；创建/修改写入校验 ⊆ 账户实际可达码，
--      超管同样校验，禁止 "*" 与旧 5 组粗码；
--   2) 旧 scopes JSON NOT NULL 保留列（不改 V25 已发布迁移），仅把注释标为废弃并写 []：
--      不复用、不解析、不参与任何判定；
--   3) 不做粗码→权限码数据映射：存量测试 key 由运维按授权吊销重签。
-- 幂等：加列与改列注释先查 information_schema.COLUMNS 再 PREPARE/EXECUTE，重复执行安全。
-- ============================================================================

-- 1. 新增 allowed_permission_codes（MySQL 8 JSON 默认值需用括号表达式）
SET @ruan_v29_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_api_key'
              AND COLUMN_NAME = 'allowed_permission_codes'),
    'SELECT 1',
    'ALTER TABLE sys_api_key ADD COLUMN allowed_permission_codes JSON NOT NULL DEFAULT (''[]'') COMMENT ''API Key 允许的三段式接口权限码'' AFTER secret_hash'
);
PREPARE ruan_v29_stmt FROM @ruan_v29_sql;
EXECUTE ruan_v29_stmt;
DEALLOCATE PREPARE ruan_v29_stmt;

-- 2. 旧 scopes 列注释标废弃，默认值改 []（不读取、不解析、不参与判定）
SET @ruan_v29_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_api_key'
              AND COLUMN_NAME = 'scopes'
              AND COLUMN_COMMENT NOT LIKE '%已废弃%'),
    'ALTER TABLE sys_api_key MODIFY COLUMN scopes JSON NOT NULL DEFAULT (''[]'') COMMENT ''【已废弃】旧技术白名单 scope，恒写[]，不复用/不解析/不参与判定''',
    'SELECT 1'
);
PREPARE ruan_v29_stmt FROM @ruan_v29_sql;
EXECUTE ruan_v29_stmt;
DEALLOCATE PREPARE ruan_v29_stmt;
