-- ============================================================================
-- V12: 补齐账户状态字典的「未激活」项
-- ----------------------------------------------------------------------------
-- 说明：
--   SysAccountConstant.STATUS_INACTIVATE = 0（AuthServiceImpl 拒绝 0 状态登录），
--   但 V11 的 sys_account_status 字典仅有 1正常 / -1冻结，0 无法映射为标签。
--   本迁移以 INSERT IGNORE 幂等补齐该项，不修改任何已应用的 V1~V11 文件。
-- ============================================================================
INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'sys_account_status', '未激活', '0', 3, '#faad14', '账户未激活（与 STATUS_INACTIVATE=0 对齐）');
