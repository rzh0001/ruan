-- =============================================
-- V6: 文件公开访问 + 用户文件分享 + 字典/菜单
-- =============================================

-- ==================== 表结构变更 ====================

-- sys_file 加公开标记
ALTER TABLE sys_file
ADD COLUMN is_public TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否公开访问：1是，0否' AFTER ref_count;

-- 用户文件分享表
CREATE TABLE IF NOT EXISTS sys_user_file_share (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_file_id    BIGINT       NOT NULL COMMENT '用户文件ID',
    file_id         BIGINT       NOT NULL COMMENT '文件ID',
    share_code      VARCHAR(32)  NOT NULL COMMENT '分享码',
    share_type      TINYINT      NOT NULL DEFAULT 1 COMMENT '分享类型：1公开 2密码访问',
    password        VARCHAR(255) DEFAULT NULL COMMENT '访问密码(BCrypt)',
    expire_at       DATETIME     DEFAULT NULL COMMENT '过期时间',
    download_limit  INT          DEFAULT 0 COMMENT '下载次数限制(0=不限)',
    download_count  INT          DEFAULT 0 COMMENT '已下载次数',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1有效 0已撤销',

    created         DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by      BIGINT       DEFAULT NULL,
    updated         DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by      BIGINT       DEFAULT NULL,
    version         BIGINT       DEFAULT 0,

    UNIQUE INDEX uk_share_code (share_code),
    INDEX idx_user_file (user_file_id),
    INDEX idx_file (file_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文件分享';

-- ==================== 数据字典 ====================

-- 文件存储类型字典
INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (10, '文件存储类型', 'file_storage_type', '文件存储配置的存储引擎类型');

INSERT IGNORE INTO sys_dict_data (dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES ('file_storage_type', '本地存储',   'local', 1, '#52c41a', '服务器本地文件系统'),
       ('file_storage_type', 'MinIO',     'minio', 2, '#1890ff', 'MinIO 对象存储'),
       ('file_storage_type', '阿里云OSS',  'oss',   3, '#ff4d4f', '阿里云对象存储');

-- 文件分享类型字典
INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (11, '文件分享类型', 'file_share_type', '用户文件分享的访问方式');

INSERT IGNORE INTO sys_dict_data (dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES ('file_share_type', '公开分享', '1', 1, '#52c41a', '无需密码可直接访问'),
       ('file_share_type', '密码访问', '2', 2, '#faad14', '需要密码才能访问');

-- ==================== 文件模块菜单 ====================

-- 一级菜单：文件管理目录
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (4, '文件管理', 'file', 0, 1, 'File', 4, 1);

-- 二级菜单：我的文件
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (30, '我的文件', 'file:my', 4, 2, '/file', '/file/page', 'FolderOpen', 'file:my:view', 1, 1);

-- 二级菜单：存储配置
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (31, '存储配置', 'file:config', 4, 2, '/file/config', '/file/config/page', 'HardDrive', 'file:config:view', 2, 1);

-- 为 admin 角色分配文件模块菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu
WHERE menu_code IN ('file', 'file:my', 'file:config')
  AND id NOT IN (SELECT menu_id FROM sys_role_menu WHERE role_id = 1);
