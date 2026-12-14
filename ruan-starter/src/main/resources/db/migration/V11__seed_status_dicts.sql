-- ============================================================================
-- V11: 补齐状态类数据字典
-- ----------------------------------------------------------------------------
-- 说明：
--   1. 代码里多处的 DictLabel / useDictData 引用了以下字典编码，但字典库中缺失，
--      导致列表/详情的码值无法映射为标签（fallback 显示原始数字）：
--        - sys_account_status    账户状态（1正常 / -1冻结）
--        - sys_account_data_scope 数据权限范围（1全部 / 2本部门及下级 / 3本部门 / 4仅本人 / 5自定义）
--        - sys_menu_menu_type    菜单类型（1目录 / 2菜单 / 3按钮）
--        - ENABLE_STATUS         通用启用状态（1启用 / 0停用）
--        - sys_role_status       角色状态（1正常 / 0停用）
--   2. 取值与后端实体注释、DataScopeConstants、前端 StatusBadge 保持一致；
--   3. INSERT IGNORE 幂等：已存在的字典项不会被覆盖或重复插入；
--   4. 不修改 V1~V10 任何文件，避免 Flyway checksum mismatch。
-- ============================================================================

-- ---------- 字典目录 ----------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (UUID_TO_BIN(UUID()), '账户状态',     'sys_account_status',      '账户数据状态'),
       (UUID_TO_BIN(UUID()), '数据权限范围', 'sys_account_data_scope',  '账户/角色的数据权限范围'),
       (UUID_TO_BIN(UUID()), '菜单类型',     'sys_menu_menu_type',      '菜单节点类型'),
       (UUID_TO_BIN(UUID()), '启用状态',     'ENABLE_STATUS',           '通用启用/停用状态'),
       (UUID_TO_BIN(UUID()), '角色状态',     'sys_role_status',         '角色状态');

-- ---------- 账户状态 ----------
INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'sys_account_status', '正常', '1',  1, '#52c41a', '账户正常'),
       (UUID_TO_BIN(UUID()), 'sys_account_status', '冻结', '-1', 2, '#ff4d4f', '账户冻结');

-- ---------- 数据权限范围（与 DataScopeConstants 一致）----------
INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'sys_account_data_scope', '全部数据',       '1', 1, '#1677ff', '超级管理员'),
       (UUID_TO_BIN(UUID()), 'sys_account_data_scope', '本部门及下级',   '2', 2, '#52c41a', '部门主管'),
       (UUID_TO_BIN(UUID()), 'sys_account_data_scope', '仅本部门',       '3', 3, '#faad14', '部门员工'),
       (UUID_TO_BIN(UUID()), 'sys_account_data_scope', '仅本人',         '4', 4, '#722ed1', '普通员工'),
       (UUID_TO_BIN(UUID()), 'sys_account_data_scope', '自定义',         '5', 5, '#8c8c8c', '特殊分配');

-- ---------- 菜单类型 ----------
INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'sys_menu_menu_type', '目录', '1', 1, '#1677ff', '目录'),
       (UUID_TO_BIN(UUID()), 'sys_menu_menu_type', '菜单', '2', 2, '#52c41a', '菜单'),
       (UUID_TO_BIN(UUID()), 'sys_menu_menu_type', '按钮', '3', 3, '#faad14', '按钮');

-- ---------- 通用启用状态 ----------
INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'ENABLE_STATUS', '启用', '1', 1, '#52c41a', '启用'),
       (UUID_TO_BIN(UUID()), 'ENABLE_STATUS', '停用', '0', 2, '#ff4d4f', '停用');

-- ---------- 角色状态 ----------
INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'sys_role_status', '正常', '1', 1, '#52c41a', '正常'),
       (UUID_TO_BIN(UUID()), 'sys_role_status', '停用', '0', 2, '#ff4d4f', '停用');
