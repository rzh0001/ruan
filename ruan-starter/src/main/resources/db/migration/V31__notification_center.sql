-- ============================================================================
-- V31: 通知中心平台底座 — sys_notification 站内通知表
-- ----------------------------------------------------------------------------
-- 说明：
--   1. 单人单条站内通知，UUID v7 主键（BINARY(16)），统一审计列与 deleted/delete_time；
--   2. 幂等键 uk_noti_idempotency (recipient_id, event_key, delete_time)：event_key 非空，
--      调用方负责提供事件幂等键（不指定时由平台生成唯一键）；
--   3. 普通索引 idx_noti_recipient_created (recipient_id, read_status, created DESC, delete_time)
--      支撑「我的通知分页 + 未读计数」查询；不建任何权限码/菜单种子。
--   4. 幂等：CREATE TABLE IF NOT EXISTS + information_schema.STATISTICS 预检查建索引。
-- ============================================================================

CREATE TABLE IF NOT EXISTS sys_notification
(
    id           BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    recipient_id BINARY(16)   NOT NULL COMMENT '接收账户ID：sys_account.id',
    channel      VARCHAR(16)  NOT NULL DEFAULT 'in_app' COMMENT '通知通道：in_app=站内通知',
    category     VARCHAR(32)  NOT NULL COMMENT '业务分类：system/pm/file/job/security或调用方自定义分类',
    event_type   VARCHAR(64)  NOT NULL COMMENT '业务事件码：约定<category>.<entity>.<action>',
    title        VARCHAR(128) NOT NULL COMMENT '通知标题（纯文本，禁止敏感信息）',
    content      VARCHAR(512) NOT NULL DEFAULT '' COMMENT '通知摘要（纯文本，禁止敏感信息）',
    target_type  VARCHAR(32)  NULL COMMENT '跳转对象类型：由调用方定义（如project/task/file）',
    target_id    BINARY(16)   NULL COMMENT '跳转对象ID',
    target_url   VARCHAR(256) NULL COMMENT '站内相对跳转路径：由调用方生成',
    actor_id     BINARY(16)   NULL COMMENT '触发人账户ID：系统事件为NULL',
    payload_json JSON         NULL COMMENT '最小结构化上下文JSON：禁止存secret/口令/敏感原文',
    event_key    VARCHAR(128) NOT NULL COMMENT '幂等键：按recipient_id+event_key+delete_time去重',
    read_status  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '阅读状态：0=未读，1=已读',
    read_at      DATETIME     NULL COMMENT '阅读时间',
    created      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by   BINARY(16)   NULL COMMENT '创建人ID',
    updated      DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by   BINARY(16)   NULL COMMENT '更新人ID',
    version      BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time  BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_noti_idempotency (recipient_id, event_key, delete_time),
    KEY idx_noti_recipient_created (recipient_id, read_status, created DESC, delete_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '站内通知主表（单人单条）';

SET @ruan_v31_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_notification'
              AND INDEX_NAME = 'uk_noti_idempotency'),
    'SELECT 1',
    'CREATE UNIQUE INDEX uk_noti_idempotency ON sys_notification (recipient_id, event_key, delete_time)'
);
PREPARE ruan_v31_stmt FROM @ruan_v31_sql;
EXECUTE ruan_v31_stmt;
DEALLOCATE PREPARE ruan_v31_stmt;

SET @ruan_v31_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_notification'
              AND INDEX_NAME = 'idx_noti_recipient_created'),
    'SELECT 1',
    'CREATE INDEX idx_noti_recipient_created ON sys_notification (recipient_id, read_status, created DESC, delete_time)'
);
PREPARE ruan_v31_stmt FROM @ruan_v31_sql;
EXECUTE ruan_v31_stmt;
DEALLOCATE PREPARE ruan_v31_stmt;
