-- 创建全局配置表
CREATE TABLE dev_global_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    
    -- 通用基础配置（前后端共用）
    default_author VARCHAR(50) NOT NULL DEFAULT 'ruanzh' COMMENT '默认作者',
    default_version VARCHAR(20) NOT NULL DEFAULT '1.0' COMMENT '默认版本',
    
    -- 后端配置
    backend_base_package VARCHAR(200) NOT NULL DEFAULT 'com.ruanzh' COMMENT '后端基础包名',
    backend_base_entity VARCHAR(200) DEFAULT 'com.ruanzh.base.BaseEntity' COMMENT '后端基础实体类',
    backend_base_controller VARCHAR(200) DEFAULT 'com.ruanzh.base.BaseController' COMMENT '后端基础控制器类',
    backend_base_service VARCHAR(200) DEFAULT 'com.ruanzh.base.BaseService' COMMENT '后端基础服务类',
    backend_enable TINYINT NOT NULL DEFAULT 1 COMMENT '启用后端代码生成：0-否 1-是',
    backend_use_lombok TINYINT NOT NULL DEFAULT 1 COMMENT '后端使用Lombok：0-否 1-是',
    backend_use_swagger TINYINT NOT NULL DEFAULT 1 COMMENT '后端使用Swagger注解：0-否 1-是',
    backend_use_validation TINYINT NOT NULL DEFAULT 1 COMMENT '后端使用验证注解：0-否 1-是',
    backend_use_record_dto TINYINT NOT NULL DEFAULT 1 COMMENT '后端使用Record作为DTO（而非传统Class）：0-否 1-是',
    backend_modules_path VARCHAR(500) DEFAULT 'ruan-modules' COMMENT '后端模块输出路径',
    
    -- 前端配置
    frontend_enable TINYINT NOT NULL DEFAULT 1 COMMENT '启用前端代码生成：0-否 1-是',
    frontend_modules_path VARCHAR(500) DEFAULT 'ruan-frontend/src/modules' COMMENT '前端模块输出路径',
    frontend_exclude_columns VARCHAR(500) DEFAULT 'id,created,created_by,updated,updated_by,version' COMMENT '前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）',
    
    -- 审计字段
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人ID',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='开发工具全局配置表';

-- 插入默认配置
INSERT INTO dev_global_config (
    default_author,
    default_version,
    backend_base_package,
    backend_base_entity,
    backend_base_controller,
    backend_base_service,
    backend_modules_path,
    frontend_modules_path,
    frontend_exclude_columns
) VALUES (
    'ruanzh',
    '1.0',
    'com.ruanzh',
    'com.ruanzh.base.BaseEntity',
    'com.ruanzh.base.BaseController',
    'com.ruanzh.base.BaseService',
    'ruan-modules',
    'ruan-frontend/src/modules',
    'id,created,created_by,updated,updated_by,version'
);

-- 如果表已存在，删除不需要的列（用于更新现有数据库）
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS base_package;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS base_entity_class;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS base_controller_class;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS base_service_class;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS base_service_impl_class;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS enable_backend_generation;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS enable_frontend_generation;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS use_lombok;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS use_swagger;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS use_validation;
-- ALTER TABLE dev_global_config DROP COLUMN IF EXISTS use_record_dto;