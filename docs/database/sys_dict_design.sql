-- 系统字典表设计
-- 支持多级字典结构，使用父子关系实现树形结构

-- 字典表（合并字典类型和字典数据）
CREATE TABLE sys_dict (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典ID',
    dict_name VARCHAR(100) NOT NULL COMMENT '字典名称',
    dict_type VARCHAR(100) NOT NULL COMMENT '字典类型标识',
    description VARCHAR(500) COMMENT '字典描述',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用 1-启用',
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by VARCHAR(64) COMMENT '创建人',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by VARCHAR(64) COMMENT '更新人',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    INDEX idx_dict_type (dict_type),
    INDEX idx_status (status),
    UNIQUE KEY uk_dict_type (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典表';

-- 字典数据表
CREATE TABLE sys_dict_data (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典数据ID',
    dict_type VARCHAR(100) NOT NULL COMMENT '字典类型标识',
    dict_label VARCHAR(100) NOT NULL COMMENT '字典标签（显示值）',
    dict_value VARCHAR(100) NOT NULL COMMENT '字典键值（实际值）',
    parent_id BIGINT DEFAULT 0 COMMENT '父级字典ID：0表示顶级',
    level_path VARCHAR(500) COMMENT '层级路径：如1/2/3',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
    css_class VARCHAR(100) COMMENT 'CSS类名',
    list_class VARCHAR(100) COMMENT '列表样式类名',
    is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认：0-否 1-是',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用 1-启用',
    remark VARCHAR(500) COMMENT '备注',
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by VARCHAR(64) COMMENT '创建人',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by VARCHAR(64) COMMENT '更新人',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    INDEX idx_dict_type (dict_type),
    INDEX idx_parent_id (parent_id),
    INDEX idx_status (status),
    INDEX idx_sort_order (sort_order),
    UNIQUE KEY uk_dict_type_value (dict_type, dict_value)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典数据表';

-- 初始化字典数据
INSERT INTO sys_dict (dict_name, dict_type, description, status) VALUES
('用户性别', 'sys_user_sex', '用户性别列表', 1),
('菜单状态', 'sys_show_hide', '菜单状态列表', 1),
('系统开关', 'sys_normal_disable', '系统开关列表', 1),
('任务状态', 'sys_job_status', '任务状态列表', 1),
('任务分组', 'sys_job_group', '任务分组列表', 1),
('系统是否', 'sys_yes_no', '系统是否列表', 1),
('通知类型', 'sys_notice_type', '通知类型列表', 1),
('通知状态', 'sys_notice_status', '通知状态列表', 1),
('操作类型', 'sys_oper_type', '操作类型列表', 1),
('系统状态', 'sys_common_status', '登录状态列表', 1),
('行政区划', 'sys_region', '中国行政区划', 1);

-- 初始化字典数据
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, sort_order, css_class, list_class, is_default, status) VALUES
-- 用户性别
('sys_user_sex', '男', '1', 0, 1, '', '', 1, 1),
('sys_user_sex', '女', '2', 0, 2, '', '', 0, 1),
('sys_user_sex', '未知', '0', 0, 3, '', '', 0, 1),

-- 菜单状态
('sys_show_hide', '显示', '0', 0, 1, '', 'primary', 1, 1),
('sys_show_hide', '隐藏', '1', 0, 2, '', 'danger', 0, 1),

-- 系统开关
('sys_normal_disable', '正常', '0', 0, 1, '', 'primary', 1, 1),
('sys_normal_disable', '停用', '1', 0, 2, '', 'danger', 0, 1),

-- 系统是否
('sys_yes_no', '是', 'Y', 0, 1, '', 'primary', 1, 1),
('sys_yes_no', '否', 'N', 0, 2, '', 'danger', 0, 1),

-- 通知类型
('sys_notice_type', '通知', '1', 0, 1, '', 'warning', 1, 1),
('sys_notice_type', '公告', '2', 0, 2, '', 'success', 0, 1),

-- 通知状态
('sys_notice_status', '正常', '0', 0, 1, '', 'primary', 1, 1),
('sys_notice_status', '关闭', '1', 0, 2, '', 'danger', 0, 1),

-- 操作类型
('sys_oper_type', '其他', '0', 0, 1, '', 'info', 1, 1),
('sys_oper_type', '新增', '1', 0, 2, '', 'info', 0, 1),
('sys_oper_type', '修改', '2', 0, 3, '', 'info', 0, 1),
('sys_oper_type', '删除', '3', 0, 4, '', 'danger', 0, 1),
('sys_oper_type', '授权', '4', 0, 5, '', 'primary', 0, 1),
('sys_oper_type', '导出', '5', 0, 6, '', 'warning', 0, 1),
('sys_oper_type', '导入', '6', 0, 7, '', 'warning', 0, 1),
('sys_oper_type', '强退', '7', 0, 8, '', 'danger', 0, 1),
('sys_oper_type', '生成代码', '8', 0, 9, '', 'warning', 0, 1),
('sys_oper_type', '清空数据', '9', 0, 10, '', 'danger', 0, 1),

-- 系统状态
('sys_common_status', '成功', '0', 0, 1, '', 'primary', 1, 1),
('sys_common_status', '失败', '1', 0, 2, '', 'danger', 0, 1);

-- 多级字典示例：行政区划
-- 省级
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) VALUES
('sys_region', '北京市', '110000', 0, '110000', 1, 1),
('sys_region', '天津市', '120000', 0, '120000', 2, 1),
('sys_region', '河北省', '130000', 0, '130000', 3, 1),
('sys_region', '山西省', '140000', 0, '140000', 4, 1),
('sys_region', '内蒙古自治区', '150000', 0, '150000', 5, 1),
('sys_region', '辽宁省', '210000', 0, '210000', 6, 1),
('sys_region', '吉林省', '220000', 0, '220000', 7, 1),
('sys_region', '黑龙江省', '230000', 0, '230000', 8, 1),
('sys_region', '上海市', '310000', 0, '310000', 9, 1),
('sys_region', '江苏省', '320000', 0, '320000', 10, 1),
('sys_region', '浙江省', '330000', 0, '330000', 11, 1),
('sys_region', '安徽省', '340000', 0, '340000', 12, 1),
('sys_region', '福建省', '350000', 0, '350000', 13, 1),
('sys_region', '江西省', '360000', 0, '360000', 14, 1),
('sys_region', '山东省', '370000', 0, '370000', 15, 1),
('sys_region', '河南省', '410000', 0, '410000', 16, 1),
('sys_region', '湖北省', '420000', 0, '420000', 17, 1),
('sys_region', '湖南省', '430000', 0, '430000', 18, 1),
('sys_region', '广东省', '440000', 0, '440000', 19, 1),
('sys_region', '广西壮族自治区', '450000', 0, '450000', 20, 1),
('sys_region', '海南省', '460000', 0, '460000', 21, 1),
('sys_region', '重庆市', '500000', 0, '500000', 22, 1),
('sys_region', '四川省', '510000', 0, '510000', 23, 1),
('sys_region', '贵州省', '520000', 0, '520000', 24, 1),
('sys_region', '云南省', '530000', 0, '530000', 25, 1),
('sys_region', '西藏自治区', '540000', 0, '540000', 26, 1),
('sys_region', '陕西省', '610000', 0, '610000', 27, 1),
('sys_region', '甘肃省', '620000', 0, '620000', 28, 1),
('sys_region', '青海省', '630000', 0, '630000', 29, 1),
('sys_region', '宁夏回族自治区', '640000', 0, '640000', 30, 1),
('sys_region', '新疆维吾尔自治区', '650000', 0, '650000', 31, 1);

-- 市级示例（以北京市为例）
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '东城区', '110101', id, CONCAT(level_path, '/110101'), 1, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110000';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '西城区', '110102', id, CONCAT(level_path, '/110102'), 2, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110000';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '朝阳区', '110105', id, CONCAT(level_path, '/110105'), 3, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110000';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '丰台区', '110106', id, CONCAT(level_path, '/110106'), 4, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110000';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '石景山区', '110107', id, CONCAT(level_path, '/110107'), 5, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110000';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '海淀区', '110108', id, CONCAT(level_path, '/110108'), 6, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110000';

-- 区县级示例（以朝阳区为例的街道）
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '建国门街道', '110105001', id, CONCAT(level_path, '/110105001'), 1, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110105';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '朝外街道', '110105002', id, CONCAT(level_path, '/110105002'), 2, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110105';
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, parent_id, level_path, sort_order, status) 
SELECT 'sys_region', '呼家楼街道', '110105003', id, CONCAT(level_path, '/110105003'), 3, 1 FROM sys_dict_data WHERE dict_type = 'sys_region' AND dict_value = '110105';