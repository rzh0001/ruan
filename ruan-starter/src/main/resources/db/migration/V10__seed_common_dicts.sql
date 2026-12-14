-- 补齐账户类型与是否字典，供详情/表单的 DictLabel 正确映射码值
INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (UUID_TO_BIN(UUID()), '账户类型', 'sys_account_account_type', '系统账户类型');

INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'sys_account_account_type', '管理员',   '1', 1, '#1677ff', '系统管理员'),
       (UUID_TO_BIN(UUID()), 'sys_account_account_type', '普通用户', '2', 2, '#52c41a', '普通用户'),
       (UUID_TO_BIN(UUID()), 'sys_account_account_type', '部门管理员', '3', 3, '#faad14', '部门管理员'),
       (UUID_TO_BIN(UUID()), 'sys_account_account_type', '审计员',   '4', 4, '#722ed1', '审计员'),
       (UUID_TO_BIN(UUID()), 'sys_account_account_type', '访客',     '5', 5, '#8c8c8c', '访客');

INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (UUID_TO_BIN(UUID()), '是否', 'YES_NO', '通用是否字典');

INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'YES_NO', '是', '1', 1, '#52c41a', '是'),
       (UUID_TO_BIN(UUID()), 'YES_NO', '否', '0', 2, '#ff4d4f', '否');
