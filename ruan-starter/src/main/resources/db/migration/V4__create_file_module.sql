-- =============================================
-- 文件存储模块
-- =============================================

-- 存储配置表
CREATE TABLE IF NOT EXISTS sys_file_config (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_name         VARCHAR(100)  NOT NULL COMMENT '配置名称',
    storage_type        VARCHAR(20)   NOT NULL DEFAULT 'local' COMMENT '存储类型: local/minio/oss',
    is_default          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否默认配置',
    status              TINYINT       NOT NULL DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',

    -- 本地存储
    base_path           VARCHAR(500)  DEFAULT './uploads' COMMENT '本地存储根路径',

    -- MinIO
    endpoint            VARCHAR(500)  DEFAULT NULL COMMENT 'MinIO endpoint',
    access_key          VARCHAR(255)  DEFAULT NULL COMMENT 'MinIO accessKey',
    secret_key          VARCHAR(255)  DEFAULT NULL COMMENT 'MinIO secretKey',
    bucket              VARCHAR(100)  DEFAULT NULL COMMENT 'MinIO bucket',
    region              VARCHAR(50)   DEFAULT NULL COMMENT 'MinIO region',

    -- 全局限制
    max_file_size       BIGINT        DEFAULT 0 COMMENT '允许最大字节，0=不限制',
    allowed_extensions  TEXT          DEFAULT NULL COMMENT '允许扩展名白名单，逗号分隔',
    enable_thumbnail    TINYINT(1)    DEFAULT 0 COMMENT '是否生成缩略图',
    thumbnail_width     INT           DEFAULT 300 COMMENT '缩略图最大宽度',
    thumbnail_height    INT           DEFAULT 300 COMMENT '缩略图最大高度',

    -- 基础字段
    created             DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by          BIGINT        DEFAULT NULL COMMENT '创建人',
    updated             DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by          BIGINT        DEFAULT NULL COMMENT '更新人',
    version             BIGINT        DEFAULT 0 COMMENT '乐观锁'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件存储配置';

-- 文件存储表
CREATE TABLE IF NOT EXISTS sys_file (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_name           VARCHAR(255)  NOT NULL COMMENT '原始文件名',
    file_path           VARCHAR(500)  NOT NULL COMMENT '存储相对路径',
    file_size           BIGINT        NOT NULL COMMENT '文件大小(字节)',
    file_md5            VARCHAR(64)   DEFAULT NULL COMMENT '文件MD5',
    mime_type           VARCHAR(100)  DEFAULT NULL COMMENT 'MIME类型',
    extension           VARCHAR(20)   DEFAULT NULL COMMENT '文件扩展名',
    storage_config_id   BIGINT        DEFAULT NULL COMMENT '存储配置ID',
    url                 VARCHAR(500)  DEFAULT NULL COMMENT '访问URL',
    ref_count           INT           DEFAULT 1 COMMENT '引用计数',

    created             DATETIME      DEFAULT CURRENT_TIMESTAMP,
    created_by          BIGINT        DEFAULT NULL,
    updated             DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BIGINT        DEFAULT NULL,
    version             BIGINT        DEFAULT 0,

    INDEX idx_md5 (file_md5),
    INDEX idx_storage_config (storage_config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件存储记录';

-- 用户文件文件夹
CREATE TABLE IF NOT EXISTS sys_file_folder (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                VARCHAR(100)  NOT NULL COMMENT '文件夹名称',
    user_id             BIGINT        NOT NULL COMMENT '所属用户ID',
    parent_id           BIGINT        DEFAULT 0 COMMENT '父文件夹ID',
    sort_order          INT           DEFAULT 0 COMMENT '排序号',

    created             DATETIME      DEFAULT CURRENT_TIMESTAMP,
    created_by          BIGINT        DEFAULT NULL,
    updated             DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BIGINT        DEFAULT NULL,
    version             BIGINT        DEFAULT 0,

    INDEX idx_user (user_id),
    INDEX idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文件文件夹';

-- 用户文件关联表
CREATE TABLE IF NOT EXISTS sys_user_file (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT        NOT NULL COMMENT '用户ID',
    file_id             BIGINT        NOT NULL COMMENT '文件ID',
    folder_id           BIGINT        DEFAULT 0 COMMENT '所属文件夹ID',
    file_name           VARCHAR(255)  NOT NULL COMMENT '用户侧文件名',
    is_favorite         TINYINT(1)    DEFAULT 0 COMMENT '是否收藏',
    deleted_at          DATETIME      DEFAULT NULL COMMENT '软删除时间',

    created             DATETIME      DEFAULT CURRENT_TIMESTAMP,
    created_by          BIGINT        DEFAULT NULL,
    updated             DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BIGINT        DEFAULT NULL,
    version             BIGINT        DEFAULT 0,

    INDEX idx_user (user_id),
    INDEX idx_file (file_id),
    INDEX idx_folder (folder_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文件关联';

-- 文件上传日志
CREATE TABLE IF NOT EXISTS sys_file_upload_log (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT        DEFAULT NULL COMMENT '用户ID',
    file_id             BIGINT        DEFAULT NULL COMMENT '文件ID',
    source              VARCHAR(50)   DEFAULT NULL COMMENT '上传来源',
    upload_ip           VARCHAR(50)   DEFAULT NULL COMMENT '上传IP',
    result              VARCHAR(20)   NOT NULL DEFAULT 'success' COMMENT '结果: success/failed',
    fail_reason         VARCHAR(500)  DEFAULT NULL COMMENT '失败原因',

    created             DATETIME      DEFAULT CURRENT_TIMESTAMP,
    created_by          BIGINT        DEFAULT NULL,
    updated             DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BIGINT        DEFAULT NULL,
    version             BIGINT        DEFAULT 0,

    INDEX idx_user (user_id),
    INDEX idx_file (file_id),
    INDEX idx_source (source)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件上传日志';

-- 默认存储配置
INSERT INTO sys_file_config (config_name, storage_type, is_default, status, base_path, max_file_size, allowed_extensions)
VALUES ('本地开发存储', 'local', 1, 1, './uploads', 52428800, 'jpg,jpeg,png,gif,bmp,webp,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,zip,rar,7z,md');
