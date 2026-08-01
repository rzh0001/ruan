-- ============================================================
-- V8: 系统配置表重构
-- 去掉 module/group 两级分类，改为 RuoYi 风格四字段：
-- config_name(参数名称) / config_key(参数键名) / config_value(参数键值) / remark(备注)
-- 唯一约束从 uk_config_code(code) 改为 uk_config_key(config_key)
-- value 长度 100 -> 500（配置值可能存储 URL/JSON/模板）
-- ============================================================

ALTER TABLE sys_config
    DROP INDEX uk_config_code,
    DROP COLUMN module,
    DROP COLUMN `group`,
    CHANGE COLUMN code  config_key   VARCHAR(50)  NOT NULL COMMENT '参数键名',
    CHANGE COLUMN value config_value VARCHAR(500) NOT NULL COMMENT '参数键值',
    ADD COLUMN config_name VARCHAR(50) NULL COMMENT '参数名称' AFTER id;

-- 存量数据回填：config_name 先用 config_key 占位，避免 NOT NULL 列在含数据表上失败
UPDATE sys_config SET config_name = config_key WHERE config_name IS NULL OR config_name = '';

ALTER TABLE sys_config
    MODIFY COLUMN config_name VARCHAR(50) NOT NULL COMMENT '参数名称',
    ADD CONSTRAINT uk_config_key UNIQUE (config_key);
