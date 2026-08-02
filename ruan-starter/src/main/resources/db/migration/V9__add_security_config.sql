-- ============================================================
-- V9: 登录与密码安全配置化
-- ============================================================
-- 目标：把原先硬编码的登录限制 / 密码强度逻辑，全部改为可运行时配置。
--   1. sys_account 增加 pwd_update_time 字段（配合密码过期策略，A7）
--   2. 新建 sys_password_history 密码历史表（配合禁止重复密码策略，A8）
--   3. 向 sys_config 注入安全配置种子数据，并附详细说明
--
-- 【运行后如何配置】
--   所有安全参数都存放在 sys_config 表（对应前端「系统管理-参数配置」），
--   键名为 security.*。修改 config_value 即可立即生效（服务写入后会自动清缓存）。
--
--   清单速查（默认值 / 含义 / 取值范围）：
--   ── 密码强度 [A1-A6] ─────────────────────────────
--   security.password.min.length      8    密码最小长度（>=4）
--   security.password.max.length      32   密码最大长度（<=128，防 Long Hash DoS）
--   security.password.require.upper   true 是否必须含大写字母
--   security.password.require.lower   true 是否必须含小写字母
--   security.password.require.digit   true 是否必须含数字
--   security.password.require.special false 是否必须含特殊字符
--   ── 密码策略 [A7-A8] ──────────────────────────────
--   security.password.expire.days     90   密码有效期天数；0 表示永不过期
--   security.password.history.count   5    禁止使用最近 N 次用过的密码；0 表示不校验历史
--   ── 登录失败锁定 [B1-B4]（替代原 SysAccountConstant 硬编码）──
--   security.login.fail.max.count     5    密码连续错误次数达到该值即触发锁定
--   security.login.fail.lock.minutes  30   锁定持续分钟数
--   security.login.fail.lock.window   15   计数统计的时间窗口（分钟），仅统计窗口内失败
--   security.login.fail.lock.enabled  true 是否启用失败锁定（false 仅记录日志不封禁）
--   ── 注册与登录辅助 [D3] ───────────────────────────
--   security.register.enabled         true 是否开放自助注册
--
-- ============================================================

-- ------------------------------------------------------------
-- 1) sys_account 增加密码最后修改时间字段
--    用途: 登录时结合 security.password.expire.days 判断是否强制改密（A7）
--    存量数据回填：历史账户把密码修改时间视为建号时间，避免上线即提示改密。
-- ------------------------------------------------------------
ALTER TABLE sys_account
    ADD COLUMN pwd_update_time DATETIME NULL COMMENT '密码最后修改时间（用于密码过期策略）' AFTER password;

UPDATE sys_account
SET pwd_update_time = updated
WHERE pwd_update_time IS NULL AND password IS NOT NULL;

-- ------------------------------------------------------------
-- 2) 密码历史表
--    用途：记录每个账户最近使用的密码哈希（BCrypt），用于 A8 禁止短时间重复。
--    每次登录成功 / 注册 / 修改密码都把当前加密密码作为一条历史写入，
--    保留最近 security.password.history.count 条，超出删除最旧。
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_password_history
(
    id          BIGINT AUTO_INCREMENT COMMENT 'ID',
    account_id  BIGINT       NOT NULL COMMENT '账户ID',
    password    VARCHAR(128) NOT NULL COMMENT '历史密码(BCrypt)',
    created      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by   BIGINT                 NULL COMMENT '创建人ID',
    updated      DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by   BIGINT                 NULL COMMENT '更新人ID',
    version      BIGINT                 NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    KEY idx_ph_account_created (account_id, created)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '账户密码历史表';

-- ------------------------------------------------------------
-- 3) 安全配置种子数据
--    INSERT ... ON DUPLICATE KEY UPDATE 保证幂等：
--      首次部署插入默认值；再次执行只更新 config_value（不覆盖名称/备注）。
--    remark 列 = 该配置的「配置说明」，可直接在后台参数配置页看到。
-- ------------------------------------------------------------
INSERT INTO sys_config
    (config_name, config_key, config_value, remark)
VALUES
    -- ＃＃ 密码强度 [A1-A6] ＃＃
    ('密码最小长度',   'security.password.min.length',      '8',   '密码最短字符数，建议 6~12。修改后新密码即按此校验，存量密码不受影响'),
    ('密码最大长度',   'security.password.max.length',      '32',  '密码最长字符数，防止超长输入造成哈希计算开销。建议 32~128'),
    ('必须含大写字母', 'security.password.require.upper',   'true', '1/true 时新密码必须包含 A-Z；0/false 关闭'),
    ('必须含小写字母', 'security.password.require.lower',   'true', '1/true 时新密码必须包含 a-z；0/false 关闭'),
    ('必须含数字',     'security.password.require.digit',   'true', '1/true 时新密码必须包含 0-9；0/false 关闭'),
    ('必须含特殊字符', 'security.password.require.special', 'false','1/true 时新密码必须包含特殊符号(如 !@#$%)；0/false 关闭'),
    -- ＃＃ 密码策略 [A7-A8] ＃＃
    ('密码有效期(天)',  'security.password.expire.days',     '90',  '密码过期天数，0 表示永不过期。到期后登录强制要求改密'),
    ('禁止重复密码次数','security.password.history.count',   '5',   '登录/改密时不能使用最近这个次数的历史密码，0 表示不校验'),
    -- ＃＃ 登录失败锁定 [B1-B4] ＃＃
    ('登录失败锁定次数', 'security.login.fail.max.count',   '5',   '密码错误达到该次数即触发账号锁定（与下方编号配合使用）'),
    ('登录失败锁定分钟', 'security.login.fail.lock.minutes','30',  '锁定持续时长（分钟），到期自动解除'),
    ('失败计数统计窗口', 'security.login.fail.lock.window', '15',  '仅统计最近这个分钟内的失败次数，避免历史累计误锁'),
    ('登录失败锁定开关', 'security.login.fail.lock.enabled','true','1/true 启用失败锁定；0/false 仅记录日志不锁定'),
    -- ＃＃ 注册 [D3] ＃＃
    ('自助注册开关',    'security.register.enabled',        'true','是否开放自助注册接口，0/false 关闭注册仅管理员建号')
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    remark       = VALUES(remark);