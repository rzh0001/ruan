-- V10: 添加默认显示配置字段
-- 作者: ruanzh
-- 日期: 2025-01-22
-- 描述: 为dev_column_config表添加is_default_show字段，用于控制列表初始显示状态

-- 添加is_default_show字段
ALTER TABLE dev_column_config 
ADD COLUMN is_default_show TINYINT DEFAULT 1 COMMENT '默认显示配置：0-否 1-是';

-- 为现有数据设置默认值
UPDATE dev_column_config 
SET is_default_show = 1 
WHERE is_default_show IS NULL;

-- 添加索引（可选，如果需要按此字段查询）
-- CREATE INDEX idx_dev_column_config_is_default_show ON dev_column_config(is_default_show);