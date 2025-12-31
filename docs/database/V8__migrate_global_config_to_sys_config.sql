-- V8__migrate_global_config_to_sys_config.sql
-- 删除全局配置表，将配置项迁移到系统配置表

-- 1. 删除全局配置表（如果存在）
DROP TABLE IF EXISTS dev_global_config;

-- 2. 在系统配置表中添加代码生成器的配置项
INSERT INTO sys_config (module, `group`, code, value, remark, created, created_by, updated, updated_by) VALUES
-- 基础配置组
('dev', 'code-generator', 'author', 'ruanzh', '默认作者名称', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'package_name', 'com.ruanzh', '默认包名', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'module_name', 'system', '默认模块名', NOW(), 1, NOW(), 1),

-- 路径配置组
('dev', 'code-generator', 'backend_path', 'src/main/java', '后端代码生成路径', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'frontend_path', 'src/modules', '前端代码生成路径', NOW(), 1, NOW(), 1),

-- 模板配置组
('dev', 'code-generator', 'entity_template', 'default', '实体类模板类型', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'controller_template', 'restful', '控制器模板类型', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'service_template', 'standard', '服务层模板类型', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'mapper_template', 'mybatis-flex', 'Mapper模板类型', NOW(), 1, NOW(), 1),

-- 功能开关组
('dev', 'code-generator', 'enable_swagger', 'true', '是否启用Swagger文档注解', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'enable_validation', 'true', '是否启用参数验证注解', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'enable_cache', 'false', '是否启用缓存支持', NOW(), 1, NOW(), 1),

-- 代码生成选项
('dev', 'code-generator', 'generate_entity', 'true', '是否生成实体类', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_dto', 'true', '是否生成DTO类', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_vo', 'true', '是否生成VO类', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_controller', 'true', '是否生成控制器', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_service', 'true', '是否生成服务层', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_mapper', 'true', '是否生成Mapper', NOW(), 1, NOW(), 1),

-- 前端生成选项
('dev', 'code-generator', 'generate_frontend_page', 'true', '是否生成前端页面', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_frontend_api', 'true', '是否生成前端API', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'generate_frontend_types', 'true', '是否生成前端类型定义', NOW(), 1, NOW(), 1),

-- 数据库配置
('dev', 'code-generator', 'db_table_prefix', '', '数据库表前缀（生成时移除）', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'ignore_table_prefix', 'true', '是否忽略表前缀', NOW(), 1, NOW(), 1),

-- 命名规范配置
('dev', 'code-generator', 'entity_suffix', '', '实体类后缀', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'dto_suffix', 'Dto', 'DTO类后缀', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'vo_suffix', 'VO', 'VO类后缀', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'controller_suffix', 'Controller', '控制器后缀', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'service_suffix', 'Service', '服务接口后缀', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'service_impl_suffix', 'ServiceImpl', '服务实现后缀', NOW(), 1, NOW(), 1),
('dev', 'code-generator', 'mapper_suffix', 'Mapper', 'Mapper后缀', NOW(), 1, NOW(), 1);