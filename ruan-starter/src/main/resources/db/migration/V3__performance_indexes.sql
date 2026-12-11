-- 性能索引：为高频查询路径补齐缺失索引。
-- 依据：审计发现 sys_login_log 仅有主键，登录失败次数统计按 account_id + login_time
-- 窗口扫描；sys_account 的邮箱登录/激活令牌查询均无索引，数据量增长后会退化为全表扫描。

-- 登录失败次数统计 / 登录日志按账户+时间检索
CREATE INDEX idx_login_log_account_time ON sys_login_log (account_id, login_time);

-- 邮箱登录查询（V1 已有 uni_login_name，但 email 无索引）
CREATE INDEX idx_account_email ON sys_account (email);

-- 账户激活令牌查询
CREATE INDEX idx_account_activation_token ON sys_account (activation_token);
