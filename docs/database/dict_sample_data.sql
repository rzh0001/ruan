-- 字典数据示例脚本
-- 用于测试字典功能的示例数据

-- 插入字典主表数据
INSERT INTO sys_dict (dict_name, dict_code, description, created, created_by, updated, updated_by, version) VALUES
('账户类型', 'account_type', '系统账户类型字典', NOW(), 1, NOW(), 1, 0),
('启用禁用', 'enable_disable', '通用启用禁用状态字典', NOW(), 1, NOW(), 1, 0),
('是否', 'yes_no', '通用是否字典', NOW(), 1, NOW(), 1, 0),
('数据权限范围', 'data_scope', '数据权限范围字典', NOW(), 1, NOW(), 1, 0),
('性别', 'gender', '性别字典', NOW(), 1, NOW(), 1, 0),
('菜单类型', 'menu_type', '系统菜单类型字典', NOW(), 1, NOW(), 1, 0),
('角色状态', 'role_status', '角色状态字典', NOW(), 1, NOW(), 1, 0);

-- 插入字典数据表数据

-- 账户类型字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('account_type', '超级管理员', '1', 0, 1, '#ff4d4f', '系统超级管理员', NOW(), 1, NOW(), 1, 0),
('account_type', '管理员', '2', 0, 2, '#1890ff', '普通管理员', NOW(), 1, NOW(), 1, 0),
('account_type', '普通用户', '3', 0, 3, '#52c41a', '普通用户', NOW(), 1, NOW(), 1, 0),
('account_type', '访客', '4', 0, 4, '#d9d9d9', '访客用户', NOW(), 1, NOW(), 1, 0);

-- 启用禁用字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('enable_disable', '启用', '1', 0, 1, '#52c41a', '启用状态', NOW(), 1, NOW(), 1, 0),
('enable_disable', '禁用', '0', 0, 2, '#ff4d4f', '禁用状态', NOW(), 1, NOW(), 1, 0);

-- 是否字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('yes_no', '是', '1', 0, 1, '#52c41a', '是', NOW(), 1, NOW(), 1, 0),
('yes_no', '否', '0', 0, 2, '#d9d9d9', '否', NOW(), 1, NOW(), 1, 0);

-- 数据权限范围字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('data_scope', '全部数据', '1', 0, 1, '#1890ff', '可以查看所有数据', NOW(), 1, NOW(), 1, 0),
('data_scope', '部门数据', '2', 0, 2, '#52c41a', '只能查看本部门数据', NOW(), 1, NOW(), 1, 0),
('data_scope', '个人数据', '3', 0, 3, '#faad14', '只能查看个人数据', NOW(), 1, NOW(), 1, 0),
('data_scope', '自定义数据', '4', 0, 4, '#722ed1', '自定义数据权限范围', NOW(), 1, NOW(), 1, 0);

-- 性别字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('gender', '男', '1', 0, 1, '#1890ff', '男性', NOW(), 1, NOW(), 1, 0),
('gender', '女', '2', 0, 2, '#eb2f96', '女性', NOW(), 1, NOW(), 1, 0),
('gender', '未知', '0', 0, 3, '#d9d9d9', '未知性别', NOW(), 1, NOW(), 1, 0);

-- 菜单类型字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('menu_type', '目录', '1', 0, 1, '#1890ff', '菜单目录', NOW(), 1, NOW(), 1, 0),
('menu_type', '菜单', '2', 0, 2, '#52c41a', '菜单项', NOW(), 1, NOW(), 1, 0),
('menu_type', '按钮', '3', 0, 3, '#faad14', '按钮权限', NOW(), 1, NOW(), 1, 0);

-- 角色状态字典数据
INSERT INTO sys_dict_data (dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark, created, created_by, updated, updated_by, version) VALUES
('role_status', '正常', '1', 0, 1, '#52c41a', '角色正常', NOW(), 1, NOW(), 1, 0),
('role_status', '停用', '0', 0, 2, '#ff4d4f', '角色停用', NOW(), 1, NOW(), 1, 0),
('role_status', '锁定', '2', 0, 3, '#faad14', '角色锁定', NOW(), 1, NOW(), 1, 0);