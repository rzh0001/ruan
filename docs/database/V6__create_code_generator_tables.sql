-- V6__create_dev_code_generator_tables.sql
-- 创建开发工具代码生成器相关数据表

-- 1. 表配置表
CREATE TABLE dev_table_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    table_name VARCHAR(100) NOT NULL COMMENT '表名',
    table_comment VARCHAR(500) COMMENT '表注释',
    module_name VARCHAR(50) NOT NULL COMMENT '模块名称',
    package_name VARCHAR(200) NOT NULL COMMENT '包名',
    class_name VARCHAR(100) NOT NULL COMMENT '类名',
    function_name VARCHAR(100) NOT NULL COMMENT '功能名称',
    author VARCHAR(50) COMMENT '作者',
    
    -- 生成选项
    gen_entity TINYINT DEFAULT 1 COMMENT '是否生成实体类：0-否 1-是',
    gen_controller TINYINT DEFAULT 1 COMMENT '是否生成控制器：0-否 1-是',
    gen_service TINYINT DEFAULT 1 COMMENT '是否生成服务层：0-否 1-是',
    gen_mapper TINYINT DEFAULT 1 COMMENT '是否生成Mapper：0-否 1-是',
    gen_dto TINYINT DEFAULT 1 COMMENT '是否生成DTO：0-否 1-是',
    gen_vo TINYINT DEFAULT 1 COMMENT '是否生成VO：0-否 1-是',
    gen_frontend TINYINT DEFAULT 1 COMMENT '是否生成前端代码：0-否 1-是',
    
    -- 路径配置
    backend_path VARCHAR(500) COMMENT '后端代码路径',
    frontend_path VARCHAR(500) COMMENT '前端代码路径',
    
    -- 树形结构配置
    is_tree_structure TINYINT DEFAULT 0 COMMENT '是否树形结构：0-否 1-是',
    parent_id_field VARCHAR(100) COMMENT '父ID字段名',
    tree_name_field VARCHAR(100) COMMENT '树节点名称字段',
    tree_code_field VARCHAR(100) COMMENT '树节点编码字段',
    tree_sort_field VARCHAR(100) COMMENT '树节点排序字段',
    tree_level_field VARCHAR(100) COMMENT '树层级字段',
    tree_path_field VARCHAR(100) COMMENT '树路径字段',
    
    -- 配置状态
    config_status TINYINT DEFAULT 0 COMMENT '配置状态：0-草稿 1-已完成',
    
    -- 审计字段
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人ID',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    
    -- 索引
    UNIQUE KEY uk_table_name (table_name),
    INDEX idx_module_name (module_name),
    INDEX idx_config_status (config_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='开发工具表配置表';

-- 2. 字段配置表
CREATE TABLE dev_column_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_id BIGINT NOT NULL COMMENT '配置ID',
    
    -- 数据库字段信息
    column_name VARCHAR(100) NOT NULL COMMENT '数据库字段名',
    column_type VARCHAR(100) NOT NULL COMMENT '数据库字段类型',
    column_length INT COMMENT '字段长度',
    is_nullable TINYINT NOT NULL COMMENT '是否可为空：0-否 1-是',
    column_default VARCHAR(500) COMMENT '默认值',
    column_comment VARCHAR(500) COMMENT '字段注释',
    is_primary_key TINYINT DEFAULT 0 COMMENT '是否主键：0-否 1-是',
    
    -- Java字段信息
    java_field_name VARCHAR(100) NOT NULL COMMENT 'Java字段名',
    java_type VARCHAR(100) NOT NULL COMMENT 'Java类型',
    
    -- 显示配置
    field_label VARCHAR(100) NOT NULL COMMENT '字段显示名称',
    field_description VARCHAR(500) COMMENT '字段描述',
    sort_order INT DEFAULT 0 COMMENT '排序',
    
    -- 表单配置
    form_type VARCHAR(50) DEFAULT 'input' COMMENT '表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox',
    is_required TINYINT DEFAULT 0 COMMENT '是否必填：0-否 1-是',
    is_readonly TINYINT DEFAULT 0 COMMENT '是否只读：0-否 1-是',
    placeholder VARCHAR(200) COMMENT '占位符',
    
    -- 验证规则
    min_length INT COMMENT '最小长度',
    max_length INT COMMENT '最大长度',
    min_value DECIMAL(10,2) COMMENT '最小值',
    max_value DECIMAL(10,2) COMMENT '最大值',
    regex_pattern VARCHAR(500) COMMENT '正则表达式',
    validation_message VARCHAR(200) COMMENT '验证失败消息',
    
    -- 查询配置
    is_query_field TINYINT DEFAULT 0 COMMENT '是否查询字段：0-否 1-是',
    query_type VARCHAR(50) DEFAULT 'eq' COMMENT '查询类型：eq,ne,like,gt,ge,lt,le,in,between',
    
    -- 列表显示配置
    is_list_show TINYINT DEFAULT 1 COMMENT '是否在列表显示：0-否 1-是',
    list_width INT COMMENT '列表列宽度',
    is_sortable TINYINT DEFAULT 0 COMMENT '是否可排序：0-否 1-是',
    
    -- 数据字典配置
    dict_code VARCHAR(100) COMMENT '数据字典编码',
    
    -- 自定义选择框配置
    custom_options TEXT COMMENT '自定义选项JSON',
    options_api_url VARCHAR(500) COMMENT '选项数据API地址',
    option_label_field VARCHAR(100) COMMENT '选项标签字段',
    option_value_field VARCHAR(100) COMMENT '选项值字段',
    
    -- 审计字段
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人ID',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    
    -- 索引
    INDEX idx_config_id (config_id),
    INDEX idx_column_name (column_name),
    INDEX idx_sort_order (sort_order),
    
    -- 外键约束
    CONSTRAINT fk_dev_column_config_id FOREIGN KEY (config_id) REFERENCES dev_table_config(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='开发工具字段配置表';

-- 添加开发工具权限数据
INSERT INTO sys_permission (permission_name, permission_code, permission_type, parent_id, sort_order, status, created, created_by) VALUES
('开发工具', 'dev', 'menu', 0, 200, 1, NOW(), 1),
('代码生成器', 'dev:generator', 'menu', (SELECT id FROM sys_permission WHERE permission_code = 'dev'), 1, 1, NOW(), 1),
('表结构查看', 'dev:generator:table:view', 'button', (SELECT id FROM sys_permission WHERE permission_code = 'dev:generator'), 1, 1, NOW(), 1),
('配置管理', 'dev:generator:config:manage', 'button', (SELECT id FROM sys_permission WHERE permission_code = 'dev:generator'), 2, 1, NOW(), 1),
('代码生成', 'dev:generator:code:generate', 'button', (SELECT id FROM sys_permission WHERE permission_code = 'dev:generator'), 3, 1, NOW(), 1);

-- 为超级管理员角色添加开发工具权限
INSERT INTO sys_role_permission (role_id, permission_id, created, created_by)
SELECT 1, id, NOW(), 1 FROM sys_permission WHERE permission_code LIKE 'dev%';