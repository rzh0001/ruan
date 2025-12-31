CREATE TABLE sys_config (
    -- 主键
                            id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',

    -- 业务字段
                            module VARCHAR(50) NOT NULL COMMENT '模块',
                            `group` VARCHAR(30) COMMENT '配置组',
                            code VARCHAR(50) NOT NULL COMMENT '键',
                            value VARCHAR(200) COMMENT '值',
                            remark VARCHAR(200) COMMENT '描述',
    -- 审计字段
                            created DATETIME NOT NULL COMMENT '创建时间',
                            created_by BIGINT COMMENT '创建人ID',
                            updated DATETIME NOT NULL COMMENT '更新时间',
                            updated_by BIGINT COMMENT '更新人ID',
                            version BIGINT NOT NULL DEFAULT 0 COMMENT '版本号',

    -- 索引
                            UNIQUE KEY uk_key (code),
                            INDEX idx_created (created)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';