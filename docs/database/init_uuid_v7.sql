-- ============================================================================
-- Ruan 全量初始化脚本（UUID v7 版）
-- ----------------------------------------------------------------------------
-- 用途: 从零新建 / 重建数据库。把原 Flyway 迁移 V1~V9 的全部 DDL 与种子数据
--       合并为单一脚本，所有业务表主键改为 UUID v7（存储为 BINARY(16)）。
--
-- 主键策略:
--   * 所有业务表 `id` 列改为 BINARY(16)，不再自增（AUTO_INCREMENT 已移除）。
--   * 所有外键引用列（dept_id / role_id / account_id / menu_id / parent_id /
--     created_by / updated_by / user_id / file_id ...）同步改为 BINARY(16)。
--   * 树形自引用列（parent_id 等）顶级用 NULL 表示（原 BIGINT 的 0 哨兵已不适用，
--     应用层需把 `parent_id == 0` 的判断改为 `parent_id IS NULL`）。
--   * 运行期新增数据由应用层 MyBatis-Flex 的 UuidV7Generator 生成（UUID v7）。
--   * 本脚本中的种子数据为固定写死的 UUID v7 常量，便于排查关联关系；
--     纯连接表（sys_account_role / sys_role_menu）的 id 用 UUID()（v4）生成，
--     这些行非业务实体，不影响分布式唯一与跨环境迁移两大诉求。
--
-- Quartz 调度表: 保持官方原样（复合主键，非自增），不在本次改造范围。
--
-- ⚠️ 重建警告: 本脚本开头的 DROP 段会删除并重建【所有】表，仅用于初始化/重建，
--    严禁在生产库直接执行。
--
-- 与 Flyway 的衔接（二选一）:
--   A) 放弃旧迁移: 删除 resources/db/migration 下的 V1~V9，把本文件另存为
--      V1__init_full.sql，后续迁移从 V2 继续（种子数据幂等，可重复执行）。
--   B) 保留 Flyway: 手动跑完本脚本后执行 `flyway baseline -baseline-version=9`，
--      让 Flyway 认为 V1~V9 已执行，避免重复建表/冲突。
-- ============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- DROP（重建时启用；首次在空库执行可忽略报错）
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS sys_account, sys_role, sys_account_role, sys_menu, sys_role_menu,
    sys_permission, sys_role_permission, sys_dept, sys_dict, sys_dict_data, sys_config,
    sys_data_permission, sys_position, sys_login_log, dev_table_config, dev_column_config,
    job_info, job_log, sys_file_config, sys_file, sys_file_folder, sys_user_file,
    sys_file_upload_log, sys_user_file_share, sys_password_history;

DROP TABLE IF EXISTS QRTZ_JOB_DETAILS, QRTZ_TRIGGERS, QRTZ_BLOB_TRIGGERS, QRTZ_CRON_TRIGGERS,
    QRTZ_SIMPLE_TRIGGERS, QRTZ_SIMPROP_TRIGGERS, QRTZ_CALENDARS, QRTZ_PAUSED_TRIGGER_GRPS,
    QRTZ_FIRED_TRIGGERS, QRTZ_SCHEDULER_STATE, QRTZ_LOCKS;

SET FOREIGN_KEY_CHECKS = 1;


-- ============================================================================
-- 系统管理模块
-- ============================================================================

-- 账户表
CREATE TABLE IF NOT EXISTS sys_account
(
    id                 BINARY(16)             NOT NULL COMMENT '主键(UUID v7)',
    login_name         VARCHAR(64)            NOT NULL COMMENT '登录账号',
    password           VARCHAR(128)           NULL COMMENT '密码',
    account_type       TINYINT    DEFAULT 0   NOT NULL COMMENT '账户类型',
    nickname           VARCHAR(128) DEFAULT '' NULL COMMENT '昵称',
    mobile             VARCHAR(32)  DEFAULT '' NULL COMMENT '手机电话',
    email              VARCHAR(64)  DEFAULT '' NULL COMMENT '邮件',
    avatar             VARCHAR(256) DEFAULT '' NULL COMMENT '账户头像',
    data_scope         INT         DEFAULT 1  NULL COMMENT '数据权限类型',
    status             TINYINT    DEFAULT 0   NOT NULL COMMENT '数据状态：1正常，0停用',
    remark             VARCHAR(255) DEFAULT '' NULL COMMENT '备注',
    activation_token   VARCHAR(64)            NULL COMMENT '激活链接',
    activation_expired DATETIME               NULL COMMENT '过期时间',
    activation_date    DATETIME               NULL COMMENT '激活时间',
    dept_id            BINARY(16)             NULL COMMENT '所属部门ID',
    position_id        BINARY(16)             NULL COMMENT '职位ID',
    real_name          VARCHAR(50)            NULL COMMENT '真实姓名',
    is_dept_leader     TINYINT    DEFAULT 0   NULL COMMENT '是否部门主管：1是，0否',
    pwd_update_time    DATETIME               NULL COMMENT '密码最后修改时间（密码过期策略）',
    created            DATETIME               NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by         BINARY(16)             NULL COMMENT '创建人ID',
    updated            DATETIME               NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    updated_by         BINARY(16)             NULL COMMENT '修改人ID',
    version            BIGINT                 NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uni_login_name UNIQUE (login_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '账户';

CREATE INDEX idx_dept_id ON sys_account (dept_id);
CREATE INDEX idx_position_id ON sys_account (position_id);

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role
(
    id          BINARY(16)  NOT NULL COMMENT '角色ID(UUID v7)',
    role_name   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    role_code   VARCHAR(50)  NULL COMMENT '角色编码',
    description VARCHAR(200) NULL COMMENT '角色描述',
    data_scope  TINYINT DEFAULT 1 NULL COMMENT '数据权限范围：1全部，2本部门及下级，3本部门，4仅本人',
    status      TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    sort_order  INT     DEFAULT 0 NULL COMMENT '显示顺序',
    created     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT role_code UNIQUE (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色表';

CREATE INDEX idx_role_code ON sys_role (role_code);

-- 账户角色关联表
CREATE TABLE IF NOT EXISTS sys_account_role
(
    id         BINARY(16)  NOT NULL COMMENT 'ID(UUID)',
    account_id BINARY(16)  NOT NULL COMMENT '账户ID',
    role_id    BINARY(16)  NOT NULL COMMENT '角色ID',
    created    DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BINARY(16)  NULL COMMENT '创建人ID',
    updated    DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BINARY(16)  NULL COMMENT '更新人ID',
    version    INT DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_account_role UNIQUE (account_id, role_id),
    CONSTRAINT fk_sar_account FOREIGN KEY (account_id) REFERENCES sys_account (id) ON DELETE CASCADE,
    CONSTRAINT fk_sar_role    FOREIGN KEY (role_id)    REFERENCES sys_role (id)    ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '账户角色关联表';

CREATE INDEX idx_sar_role_id ON sys_account_role (role_id);

-- 菜单表
CREATE TABLE IF NOT EXISTS sys_menu
(
    id              BINARY(16)  NOT NULL COMMENT '菜单ID(UUID v7)',
    menu_name       VARCHAR(50)  NOT NULL COMMENT '菜单名称',
    menu_code       VARCHAR(100) NULL COMMENT '菜单编码',
    parent_id       BINARY(16)   NULL COMMENT '父菜单ID：NULL表示顶级菜单',
    menu_type       TINYINT DEFAULT 1 NULL COMMENT '菜单类型：1目录，2菜单，3按钮',
    path            VARCHAR(200) NULL COMMENT '路由路径',
    component       VARCHAR(200) NULL COMMENT '组件路径',
    redirect        VARCHAR(200) NULL COMMENT '重定向路径',
    icon            VARCHAR(50)  NULL COMMENT '图标',
    title           VARCHAR(50)  NULL COMMENT '菜单标题',
    is_hidden       TINYINT DEFAULT 0 NULL COMMENT '是否隐藏：1隐藏，0显示',
    is_cache        TINYINT DEFAULT 1 NULL COMMENT '是否缓存：1缓存，0不缓存',
    is_affix        TINYINT DEFAULT 0 NULL COMMENT '是否固定：1固定，0不固定',
    permission_code VARCHAR(100) NULL COMMENT '权限标识',
    sort_order      INT     DEFAULT 0 NULL COMMENT '显示顺序',
    status          TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    created         DATETIME     NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BINARY(16)   NULL COMMENT '创建人ID',
    updated         DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BINARY(16)   NULL COMMENT '更新人ID',
    version         INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_menu_code UNIQUE (menu_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '菜单表';

CREATE INDEX idx_menu_code ON sys_menu (menu_code);
CREATE INDEX idx_parent_id ON sys_menu (parent_id);
CREATE INDEX idx_permission_code ON sys_menu (permission_code);

-- 角色菜单关联表
CREATE TABLE IF NOT EXISTS sys_role_menu
(
    id         BINARY(16)  NOT NULL COMMENT 'ID(UUID)',
    role_id    BINARY(16)  NOT NULL COMMENT '角色ID',
    menu_id    BINARY(16)  NOT NULL COMMENT '菜单ID',
    created    DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BINARY(16)  NULL COMMENT '创建人ID',
    updated    DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BINARY(16)  NULL COMMENT '更新人ID',
    version    INT DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_role_menu UNIQUE (role_id, menu_id),
    CONSTRAINT fk_srm_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_srm_menu FOREIGN KEY (menu_id) REFERENCES sys_menu (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色菜单关联表';

CREATE INDEX idx_srm_menu_id ON sys_role_menu (menu_id);

-- 权限表
CREATE TABLE IF NOT EXISTS sys_permission
(
    id              BINARY(16)  NOT NULL COMMENT '权限ID(UUID v7)',
    permission_name VARCHAR(50)  NOT NULL COMMENT '权限名称',
    permission_code VARCHAR(100) NULL COMMENT '权限编码',
    permission_type TINYINT DEFAULT 3 NULL COMMENT '权限类型：3接口权限',
    resource_url    VARCHAR(200) NULL COMMENT '资源URL',
    request_method  VARCHAR(10)  NULL COMMENT '请求方法：GET,POST,PUT,DELETE等',
    description     VARCHAR(200) NULL COMMENT '权限描述',
    sort_order      INT     DEFAULT 0 NULL COMMENT '显示顺序',
    status          TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    created         DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BINARY(16)  NULL COMMENT '创建人ID',
    updated         DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BINARY(16)  NULL COMMENT '更新人ID',
    version         INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_permission_code UNIQUE (permission_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '权限表';

CREATE INDEX idx_perm_code   ON sys_permission (permission_code);
CREATE INDEX idx_resource_url ON sys_permission (resource_url);

-- 角色权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission
(
    id            BINARY(16)  NOT NULL COMMENT 'ID(UUID)',
    role_id       BINARY(16)  NOT NULL COMMENT '角色ID',
    permission_id BINARY(16)  NOT NULL COMMENT '权限ID',
    created       DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by    BINARY(16)  NULL COMMENT '创建人ID',
    updated       DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by    BINARY(16)  NULL COMMENT '更新人ID',
    version       INT DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_role_permission UNIQUE (role_id, permission_id),
    CONSTRAINT fk_srp_role       FOREIGN KEY (role_id)       REFERENCES sys_role (id)       ON DELETE CASCADE,
    CONSTRAINT fk_srp_permission FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色权限关联表';

CREATE INDEX idx_srp_permission_id ON sys_role_permission (permission_id);

-- 部门表
CREATE TABLE IF NOT EXISTS sys_dept
(
    id                BINARY(16)  NOT NULL COMMENT '部门ID(UUID v7)',
    dept_name         VARCHAR(50)  NOT NULL COMMENT '部门名称',
    parent_id         BINARY(16)   NULL COMMENT '父部门ID：NULL表示顶级部门',
    dept_code         VARCHAR(50)  NULL COMMENT '部门编码',
    dept_level        INT     DEFAULT 1 NULL COMMENT '部门层级：1为顶级',
    dept_path         VARCHAR(500) NULL COMMENT '部门路径：如：id1,id2,id3',
    leader_account_id BINARY(16)   NULL COMMENT '部门主管账户ID',
    phone             VARCHAR(20)  NULL COMMENT '联系电话',
    email             VARCHAR(50)  NULL COMMENT '邮箱',
    status            TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    sort_order        INT     DEFAULT 0 NULL COMMENT '显示顺序',
    created           DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by        BINARY(16)  NULL COMMENT '创建人ID',
    updated           DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by        BINARY(16)  NULL COMMENT '更新人ID',
    version           INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_dept_code UNIQUE (dept_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '部门表';

CREATE INDEX idx_dept_code        ON sys_dept (dept_code);
CREATE INDEX idx_parent_id        ON sys_dept (parent_id);
CREATE INDEX idx_leader_account_id ON sys_dept (leader_account_id);

-- 字典表
CREATE TABLE IF NOT EXISTS sys_dict
(
    id          BINARY(16)  NOT NULL COMMENT '字典ID(UUID v7)',
    dict_name   VARCHAR(100) NOT NULL COMMENT '字典名称',
    dict_code   VARCHAR(40)  NOT NULL COMMENT '字典标识',
    description VARCHAR(500) NULL COMMENT '字典描述',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_dict_code UNIQUE (dict_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典表';

CREATE INDEX idx_dict_code ON sys_dict (dict_code);

-- 字典数据表
CREATE TABLE IF NOT EXISTS sys_dict_data
(
    id         BINARY(16)  NOT NULL COMMENT '字典数据ID(UUID v7)',
    dict_code  VARCHAR(100) NOT NULL COMMENT '字典标识',
    dict_label VARCHAR(100) NOT NULL COMMENT '字典标签',
    dict_value VARCHAR(100) NOT NULL COMMENT '字典键值',
    parent_id  BINARY(16)   NULL COMMENT '上级ID：NULL表示顶级',
    sort_order INT     DEFAULT 0 NOT NULL COMMENT '显示顺序',
    tag_color  VARCHAR(100) NULL COMMENT '标签颜色',
    remark     VARCHAR(500) NULL COMMENT '备注',
    created    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BINARY(16) NULL COMMENT '创建人ID',
    updated    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BINARY(16) NULL COMMENT '更新人ID',
    version    BIGINT   NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_dict_code_value UNIQUE (dict_code, dict_value)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典数据表';

CREATE INDEX idx_dd_dict_code  ON sys_dict_data (dict_code);
CREATE INDEX idx_dd_parent_id  ON sys_dict_data (parent_id);
CREATE INDEX idx_dd_sort_order ON sys_dict_data (sort_order);

-- 系统配置表（V8 重构后的最终形态）
CREATE TABLE IF NOT EXISTS sys_config
(
    id          BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    config_name VARCHAR(50)  NOT NULL COMMENT '参数名称',
    config_key  VARCHAR(50)  NOT NULL COMMENT '参数键名',
    config_value VARCHAR(500) NOT NULL COMMENT '参数键值',
    remark      VARCHAR(200) NULL COMMENT '描述',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT DEFAULT 0 NOT NULL COMMENT '版本号',
    PRIMARY KEY (id),
    CONSTRAINT uk_config_key UNIQUE (config_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统配置表';

CREATE INDEX idx_config_created ON sys_config (created);

-- 数据权限表
CREATE TABLE IF NOT EXISTS sys_data_permission
(
    id              BINARY(16)  NOT NULL COMMENT 'ID(UUID v7)',
    account_id      BINARY(16)  NOT NULL COMMENT '账户ID',
    data_type       VARCHAR(50) NOT NULL COMMENT '数据类型（如：order, task等）',
    data_id         BINARY(16)  NOT NULL COMMENT '数据ID',
    permission_type TINYINT DEFAULT 1 NULL COMMENT '权限类型：1查看，2编辑，3删除',
    assigned_by     BINARY(16)  NULL COMMENT '分配人ID',
    assigned_time   DATETIME     NULL COMMENT '分配时间',
    expire_time     DATETIME     NULL COMMENT '过期时间',
    status          TINYINT DEFAULT 1 NULL COMMENT '状态：1有效，0无效',
    created         DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BINARY(16)  NULL COMMENT '创建人ID',
    updated         DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BINARY(16)  NULL COMMENT '更新人ID',
    version         INT     DEFAULT 0 NULL COMMENT '版本号',
    PRIMARY KEY (id),
    CONSTRAINT fk_sdp_account FOREIGN KEY (account_id) REFERENCES sys_account (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '数据权限表';

CREATE INDEX idx_sdp_account_data ON sys_data_permission (account_id, data_type, data_id);
CREATE INDEX idx_sdp_assigned_by  ON sys_data_permission (assigned_by);

-- 职位表
CREATE TABLE IF NOT EXISTS sys_position
(
    id             BINARY(16)  NOT NULL COMMENT '职位ID(UUID v7)',
    position_name  VARCHAR(50)  NOT NULL COMMENT '职位名称',
    position_code  VARCHAR(50)  NULL COMMENT '职位编码',
    position_level INT     DEFAULT 1 NULL COMMENT '职位级别，数字越大级别越高',
    description    VARCHAR(200) NULL COMMENT '职位描述',
    status         TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    sort_order     INT     DEFAULT 0 NULL COMMENT '显示顺序',
    created        DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by     BINARY(16)  NULL COMMENT '创建人ID',
    updated        DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by     BINARY(16)  NULL COMMENT '更新人ID',
    version        INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_position_code UNIQUE (position_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '职位表';

CREATE INDEX idx_position_code ON sys_position (position_code);

-- 登录日志表
CREATE TABLE IF NOT EXISTS sys_login_log
(
    id         BINARY(16)  NOT NULL COMMENT '主键(UUID v7)',
    account_id BINARY(16)  NULL COMMENT '账号ID',
    login_name VARCHAR(64) NOT NULL COMMENT '登录账号',
    login_ip   VARCHAR(50) NULL COMMENT '登录IP',
    login_time DATETIME    NOT NULL COMMENT '登录时间',
    status     INT         NOT NULL COMMENT '登录状态',
    message    VARCHAR(126) NULL COMMENT '描述信息',
    user_agent VARCHAR(500) NULL COMMENT '用户代理',
    created    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BINARY(16)  NULL COMMENT '创建人ID（异步线程无登录上下文时为空）',
    updated    DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    updated_by BINARY(16)  NULL COMMENT '修改人ID',
    version    BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '登录日志表';


-- ============================================================================
-- 开发工具模块
-- ============================================================================

-- 开发工具表配置表
CREATE TABLE IF NOT EXISTS dev_table_config
(
    id                   BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    table_name           VARCHAR(100) NOT NULL COMMENT '表名',
    table_comment        VARCHAR(500) NULL COMMENT '表注释',
    module_name          VARCHAR(50)  NOT NULL COMMENT '模块名称',
    package_name         VARCHAR(200) NOT NULL COMMENT '包名',
    class_name           VARCHAR(100) NOT NULL COMMENT '类名',
    function_name        VARCHAR(100) NOT NULL COMMENT '功能名称',
    generation_mode      TINYINT      DEFAULT 1 NULL COMMENT '生成模式：1-普通CRUD 2-树形结构 3-母子表模式',
    is_tree              TINYINT      DEFAULT 0 NULL COMMENT '是否树形结构：0-否 1-是',
    tree_node_field      VARCHAR(100) NULL COMMENT '树节点字段名',
    tree_name_field      VARCHAR(100) NULL COMMENT '树节点名称字段',
    tree_code_field      VARCHAR(100) NULL COMMENT '树节点编码字段',
    child_table          VARCHAR(100) NULL COMMENT '母子表模式-子表名称',
    parent_relation_field VARCHAR(100) NULL COMMENT '母子表模式-母表关联字段名',
    child_relation_field VARCHAR(100) NULL COMMENT '母子表模式-子表关联字段名',
    created              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by           BINARY(16)   NULL COMMENT '创建人ID',
    updated              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by           BINARY(16)   NULL COMMENT '更新人ID',
    version              BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_table_name UNIQUE (table_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '开发工具表配置表';

CREATE INDEX idx_dtc_module_name ON dev_table_config (module_name);

-- 开发工具字段配置表
CREATE TABLE IF NOT EXISTS dev_column_config
(
    id                 BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    config_id          BINARY(16)  NOT NULL COMMENT '配置ID',
    column_name        VARCHAR(100) NOT NULL COMMENT '数据库字段名',
    column_type        VARCHAR(100) NOT NULL COMMENT '数据库字段类型',
    column_length      INT          NULL COMMENT '字段长度',
    is_nullable        TINYINT      NOT NULL COMMENT '是否可为空：0-否 1-是',
    column_default     VARCHAR(50)  NULL COMMENT '默认值',
    column_comment     VARCHAR(100) NULL COMMENT '字段注释',
    is_primary_key     TINYINT      DEFAULT 0 NULL COMMENT '是否主键：0-否 1-是',
    java_field_name    VARCHAR(100) NOT NULL COMMENT 'Java字段名',
    java_type          VARCHAR(100) NOT NULL COMMENT 'Java类型',
    field_label        VARCHAR(100) NOT NULL COMMENT '字段显示名称',
    field_description  VARCHAR(100) NULL COMMENT '字段描述',
    sort_order         INT          DEFAULT 0 NULL COMMENT '排序',
    form_type          VARCHAR(50)  DEFAULT 'input' NULL COMMENT '表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image,color',
    is_default_show    TINYINT      DEFAULT 1 NULL COMMENT '默认显示配置：0-否 1-是',
    is_editable        TINYINT      DEFAULT 1 NULL COMMENT '是否可编辑：0-不可编辑 1-可编辑',
    is_required        TINYINT      DEFAULT 0 NULL COMMENT '是否必填：0-否 1-是',
    is_readonly        TINYINT      DEFAULT 0 NULL COMMENT '是否只读：0-否 1-是',
    is_ignored         TINYINT      DEFAULT 0 NULL COMMENT '是否忽略：0-否 1-是',
    min_length         INT          NULL COMMENT '最小长度',
    max_length         INT          NULL COMMENT '最大长度',
    min_value          DECIMAL(10,2) NULL COMMENT '最小值',
    max_value          DECIMAL(10,2) NULL COMMENT '最大值',
    regex_pattern      VARCHAR(500) NULL COMMENT '正则表达式',
    validation_message VARCHAR(200) NULL COMMENT '验证失败消息',
    is_query_field     TINYINT      DEFAULT 0 NULL COMMENT '是否查询字段：0-否 1-是',
    query_type         VARCHAR(50)  DEFAULT 'eq' NULL COMMENT '查询类型：eq,ne,like,gt,ge,lt,le,in,between',
    is_list_show       TINYINT      DEFAULT 1 NULL COMMENT '是否在列表显示：0-否 1-是',
    list_width         INT          NULL COMMENT '列表列宽度',
    is_sortable        TINYINT      DEFAULT 0 NULL COMMENT '是否可排序：0-否 1-是',
    dict_code          VARCHAR(100) NULL COMMENT '数据字典编码',
    custom_options     TEXT         NULL COMMENT '自定义选项JSON',
    options_api_url    VARCHAR(500) NULL COMMENT '选项数据API地址',
    option_label_field VARCHAR(100) NULL COMMENT '选项标签字段',
    option_value_field VARCHAR(100) NULL COMMENT '选项值字段',
    created            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by         BINARY(16)   NULL COMMENT '创建人ID',
    updated            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by         BINARY(16)   NULL COMMENT '更新人ID',
    version            BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT fk_dcc_config FOREIGN KEY (config_id) REFERENCES dev_table_config (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '开发工具字段配置表';

CREATE INDEX idx_dcc_column_name ON dev_column_config (column_name);
CREATE INDEX idx_dcc_config_id   ON dev_column_config (config_id);
CREATE INDEX idx_dcc_sort_order  ON dev_column_config (sort_order);


-- ============================================================================
-- 任务调度模块
-- ============================================================================

-- 定时任务调度表
CREATE TABLE IF NOT EXISTS job_info
(
    id              BINARY(16)  NOT NULL COMMENT '任务ID(UUID v7)',
    job_name        VARCHAR(64)           NOT NULL COMMENT '任务名称',
    job_group       VARCHAR(64) DEFAULT 'DEFAULT' NOT NULL COMMENT '任务组名',
    invoke_target   VARCHAR(256)          NOT NULL COMMENT '调用目标',
    job_params      VARCHAR(500) DEFAULT '' NULL COMMENT '任务参数',
    cron_expression VARCHAR(255) DEFAULT '' NULL COMMENT 'cron执行表达式',
    misfire_policy  TINYINT     DEFAULT 3  NULL COMMENT '计划执行错误策略：1立即执行 2执行一次 3放弃执行',
    concurrent      TINYINT     DEFAULT 1  NULL COMMENT '是否并发执行：0允许 1禁止',
    status          TINYINT     DEFAULT 0  NULL COMMENT '状态：0正常 1暂停',
    remark          VARCHAR(500) DEFAULT '' NULL COMMENT '备注信息',
    created         DATETIME    DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    created_by      BINARY(16)  NULL COMMENT '创建人ID',
    updated         DATETIME    DEFAULT CURRENT_TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BINARY(16)  NULL COMMENT '更新人ID',
    version         BIGINT      DEFAULT 0  NOT NULL COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '定时任务调度表';

-- 定时任务日志表
CREATE TABLE IF NOT EXISTS job_log
(
    id             BINARY(16)  NOT NULL COMMENT '任务日志ID(UUID v7)',
    job_name       VARCHAR(64)            NOT NULL COMMENT '任务名称',
    job_group      VARCHAR(64)            NOT NULL COMMENT '任务组名',
    invoke_target  VARCHAR(256)           NOT NULL COMMENT '调用目标',
    job_params     VARCHAR(500) DEFAULT '' NULL COMMENT '任务参数',
    job_message    VARCHAR(500)           NULL COMMENT '日志信息',
    status         TINYINT     DEFAULT 0  NULL COMMENT '执行状态：0正常 1失败',
    exception_info VARCHAR(2000) DEFAULT '' NULL COMMENT '异常信息',
    start_time     DATETIME               NULL COMMENT '开始时间',
    stop_time      DATETIME               NULL COMMENT '结束时间',
    cost_time      BIGINT      DEFAULT 0  NULL COMMENT '耗时(毫秒)',
    created        DATETIME               NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by     BINARY(16)             NULL COMMENT '创建人ID',
    updated        DATETIME               NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by     BINARY(16)             NULL COMMENT '更新人ID',
    version        BIGINT      DEFAULT 0  NOT NULL COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '定时任务调度日志表';


-- ============================================================================
-- 文件存储模块
-- ============================================================================

-- 存储配置表
CREATE TABLE IF NOT EXISTS sys_file_config (
    id                  BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    config_name         VARCHAR(100) NOT NULL COMMENT '配置名称',
    storage_type        VARCHAR(20)  NOT NULL DEFAULT 'local' COMMENT '存储类型: local/minio/oss',
    is_default          TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否默认配置',
    status              TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',

    base_path           VARCHAR(500) DEFAULT './uploads' COMMENT '本地存储根路径',
    endpoint            VARCHAR(500) DEFAULT NULL COMMENT 'MinIO endpoint',
    access_key          VARCHAR(255) DEFAULT NULL COMMENT 'MinIO accessKey',
    secret_key          VARCHAR(255) DEFAULT NULL COMMENT 'MinIO secretKey',
    bucket              VARCHAR(100) DEFAULT NULL COMMENT 'MinIO bucket',
    region              VARCHAR(50)  DEFAULT NULL COMMENT 'MinIO region',

    max_file_size       BIGINT       DEFAULT 0 COMMENT '允许最大字节，0=不限制',
    allowed_extensions  TEXT         DEFAULT NULL COMMENT '允许扩展名白名单，逗号分隔',
    enable_thumbnail    TINYINT(1)   DEFAULT 0 COMMENT '是否生成缩略图',
    thumbnail_width     INT          DEFAULT 300 COMMENT '缩略图最大宽度',
    thumbnail_height    INT          DEFAULT 300 COMMENT '缩略图最大高度',

    created             DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by          BINARY(16)   NULL COMMENT '创建人',
    updated             DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by          BINARY(16)   NULL COMMENT '更新人',
    version             BIGINT       DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件存储配置';

-- 文件存储表
CREATE TABLE IF NOT EXISTS sys_file (
    id                  BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    file_name           VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_path           VARCHAR(500) NOT NULL COMMENT '存储相对路径',
    file_size           BIGINT       NOT NULL COMMENT '文件大小(字节)',
    file_md5            VARCHAR(64)  DEFAULT NULL COMMENT '文件MD5',
    mime_type           VARCHAR(100) DEFAULT NULL COMMENT 'MIME类型',
    extension           VARCHAR(20)  DEFAULT NULL COMMENT '文件扩展名',
    storage_config_id   BINARY(16)   DEFAULT NULL COMMENT '存储配置ID',
    url                 VARCHAR(500) DEFAULT NULL COMMENT '访问URL',
    ref_count           INT          DEFAULT 1 COMMENT '引用计数',
    is_public           TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否公开访问：1是，0否',

    created             DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by          BINARY(16)   NULL,
    updated             DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BINARY(16)   NULL,
    version             BIGINT       DEFAULT 0,

    PRIMARY KEY (id),
    INDEX idx_md5 (file_md5),
    INDEX idx_storage_config (storage_config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件存储记录';

-- 用户文件文件夹
CREATE TABLE IF NOT EXISTS sys_file_folder (
    id                  BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    name                VARCHAR(100) NOT NULL COMMENT '文件夹名称',
    user_id             BINARY(16)  NOT NULL COMMENT '所属用户ID',
    parent_id           BINARY(16)  DEFAULT NULL COMMENT '父文件夹ID：NULL表示顶级',
    sort_order          INT          DEFAULT 0 COMMENT '排序号',

    created             DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by          BINARY(16)   NULL,
    updated             DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BINARY(16)   NULL,
    version             BIGINT       DEFAULT 0,

    PRIMARY KEY (id),
    INDEX idx_user (user_id),
    INDEX idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文件文件夹';

-- 用户文件关联表
CREATE TABLE IF NOT EXISTS sys_user_file (
    id                  BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    user_id             BINARY(16)  NOT NULL COMMENT '用户ID',
    file_id             BINARY(16)  NOT NULL COMMENT '文件ID',
    folder_id           BINARY(16)  DEFAULT NULL COMMENT '所属文件夹ID：NULL表示根目录',
    file_name           VARCHAR(255) NOT NULL COMMENT '用户侧文件名',
    is_favorite         TINYINT(1)   DEFAULT 0 COMMENT '是否收藏',
    deleted_at          DATETIME     DEFAULT NULL COMMENT '软删除时间',

    created             DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by          BINARY(16)   NULL,
    updated             DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BINARY(16)   NULL,
    version             BIGINT       DEFAULT 0,

    PRIMARY KEY (id),
    INDEX idx_user (user_id),
    INDEX idx_file (file_id),
    INDEX idx_folder (folder_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文件关联';

-- 文件上传日志
CREATE TABLE IF NOT EXISTS sys_file_upload_log (
    id                  BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    user_id             BINARY(16)  DEFAULT NULL COMMENT '用户ID',
    file_id             BINARY(16)  DEFAULT NULL COMMENT '文件ID',
    source              VARCHAR(50)  DEFAULT NULL COMMENT '上传来源',
    upload_ip           VARCHAR(50)  DEFAULT NULL COMMENT '上传IP',
    result              VARCHAR(20)  NOT NULL DEFAULT 'success' COMMENT '结果: success/failed',
    fail_reason         VARCHAR(500) DEFAULT NULL COMMENT '失败原因',

    created             DATETIME     DEFAULT CURRENT_TIMESTAMP,
    created_by          BINARY(16)   NULL,
    updated             DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BINARY(16)   NULL,
    version             BIGINT       DEFAULT 0,

    PRIMARY KEY (id),
    INDEX idx_user (user_id),
    INDEX idx_file (file_id),
    INDEX idx_source (source)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件上传日志';

-- 用户文件分享表
CREATE TABLE IF NOT EXISTS sys_user_file_share (
    id              BINARY(16)  NOT NULL COMMENT '主键ID(UUID v7)',
    user_file_id    BINARY(16)  NOT NULL COMMENT '用户文件ID',
    file_id         BINARY(16)  NOT NULL COMMENT '文件ID',
    share_code      VARCHAR(32)  NOT NULL COMMENT '分享码',
    share_type      TINYINT      NOT NULL DEFAULT 1 COMMENT '分享类型：1公开 2密码访问',
    password        VARCHAR(255) DEFAULT NULL COMMENT '访问密码(BCrypt)',
    expire_at       DATETIME     DEFAULT NULL COMMENT '过期时间',
    download_limit  INT          DEFAULT 0 COMMENT '下载次数限制(0=不限)',
    download_count  INT          DEFAULT 0 COMMENT '已下载次数',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1有效 0已撤销',
    remark          VARCHAR(500) DEFAULT NULL COMMENT '分享备注',
    sharer_nickname VARCHAR(100) DEFAULT NULL COMMENT '分享人昵称',

    created             DATETIME DEFAULT CURRENT_TIMESTAMP,
    created_by          BINARY(16) NULL,
    updated             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by          BINARY(16) NULL,
    version             BIGINT    DEFAULT 0,

    PRIMARY KEY (id),
    UNIQUE INDEX uk_share_code (share_code),
    INDEX idx_user_file (user_file_id),
    INDEX idx_file (file_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文件分享';

-- 账户密码历史表
CREATE TABLE IF NOT EXISTS sys_password_history
(
    id          BINARY(16)  NOT NULL COMMENT 'ID(UUID v7)',
    account_id  BINARY(16)  NOT NULL COMMENT '账户ID',
    password    VARCHAR(128) NOT NULL COMMENT '历史密码(BCrypt)',
    created     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)  NULL COMMENT '创建人ID',
    updated     DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)  NULL COMMENT '更新人ID',
    version     BIGINT      NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    KEY idx_ph_account_created (account_id, created)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '账户密码历史表';


-- ============================================================================
-- Quartz 任务调度表（官方原样，复合主键，不在 UUID v7 改造范围）
-- 参考: https://github.com/quartz-scheduler/quartz/blob/main/quartz-core/src/main/resources/org/quartz/impl/jdbcjobstore/tables_mysql_innodb.sql
-- ============================================================================

CREATE TABLE IF NOT EXISTS QRTZ_JOB_DETAILS
(
    SCHED_NAME        VARCHAR(120) NOT NULL,
    JOB_NAME          VARCHAR(200) NOT NULL,
    JOB_GROUP         VARCHAR(200) NOT NULL,
    DESCRIPTION       VARCHAR(250) NULL,
    JOB_CLASS_NAME    VARCHAR(250) NOT NULL,
    IS_DURABLE        VARCHAR(1)   NOT NULL,
    IS_NONCONCURRENT  VARCHAR(1)   NOT NULL,
    IS_UPDATE_DATA    VARCHAR(1)   NOT NULL,
    REQUESTS_RECOVERY VARCHAR(1)   NOT NULL,
    JOB_DATA          BLOB         NULL,
    PRIMARY KEY (SCHED_NAME, JOB_NAME, JOB_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_TRIGGERS
(
    SCHED_NAME     VARCHAR(120) NOT NULL,
    TRIGGER_NAME   VARCHAR(200) NOT NULL,
    TRIGGER_GROUP  VARCHAR(200) NOT NULL,
    JOB_NAME       VARCHAR(200) NOT NULL,
    JOB_GROUP      VARCHAR(200) NOT NULL,
    DESCRIPTION    VARCHAR(250) NULL,
    NEXT_FIRE_TIME BIGINT       NULL,
    PREV_FIRE_TIME BIGINT       NULL,
    PRIORITY       INT          NULL,
    TRIGGER_STATE  VARCHAR(16)  NOT NULL,
    TRIGGER_TYPE   VARCHAR(8)   NOT NULL,
    START_TIME     BIGINT       NOT NULL,
    END_TIME       BIGINT       NULL,
    CALENDAR_NAME  VARCHAR(200) NULL,
    MISFIRE_INSTR  SMALLINT     NULL,
    JOB_DATA       BLOB         NULL,
    PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    CONSTRAINT FK_QRTZ_TRIGGERS_JOB_DETAILS FOREIGN KEY (SCHED_NAME, JOB_NAME, JOB_GROUP)
        REFERENCES QRTZ_JOB_DETAILS (SCHED_NAME, JOB_NAME, JOB_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_BLOB_TRIGGERS
(
    SCHED_NAME    VARCHAR(120) NOT NULL,
    TRIGGER_NAME  VARCHAR(200) NOT NULL,
    TRIGGER_GROUP VARCHAR(200) NOT NULL,
    BLOB_DATA     BLOB         NULL,
    PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    CONSTRAINT FK_QRTZ_BLOB_TRIGGERS_TRIGGERS FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
        REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_CRON_TRIGGERS
(
    SCHED_NAME      VARCHAR(120) NOT NULL,
    TRIGGER_NAME    VARCHAR(200) NOT NULL,
    TRIGGER_GROUP   VARCHAR(200) NOT NULL,
    CRON_EXPRESSION VARCHAR(120) NOT NULL,
    TIME_ZONE_ID    VARCHAR(80)  NULL,
    PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    CONSTRAINT FK_QRTZ_CRON_TRIGGERS_TRIGGERS FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
        REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_SIMPLE_TRIGGERS
(
    SCHED_NAME      VARCHAR(120) NOT NULL,
    TRIGGER_NAME    VARCHAR(200) NOT NULL,
    TRIGGER_GROUP   VARCHAR(200) NOT NULL,
    REPEAT_COUNT    BIGINT       NOT NULL,
    REPEAT_INTERVAL BIGINT       NOT NULL,
    TIMES_TRIGGERED BIGINT       NOT NULL,
    PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    CONSTRAINT FK_QRTZ_SIMPLE_TRIGGERS_TRIGGERS FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
        REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_SIMPROP_TRIGGERS
(
    SCHED_NAME    VARCHAR(120)   NOT NULL,
    TRIGGER_NAME  VARCHAR(200)   NOT NULL,
    TRIGGER_GROUP VARCHAR(200)   NOT NULL,
    STR_PROP_1    VARCHAR(512)   NULL,
    STR_PROP_2    VARCHAR(512)   NULL,
    STR_PROP_3    VARCHAR(512)   NULL,
    INT_PROP_1    INT            NULL,
    INT_PROP_2    INT            NULL,
    LONG_PROP_1   BIGINT         NULL,
    LONG_PROP_2   BIGINT         NULL,
    DEC_PROP_1    DECIMAL(13, 4) NULL,
    DEC_PROP_2    DECIMAL(13, 4) NULL,
    BOOL_PROP_1   VARCHAR(1)     NULL,
    BOOL_PROP_2   VARCHAR(1)     NULL,
    PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    CONSTRAINT FK_QRTZ_SIMPROP_TRIGGERS_TRIGGERS FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
        REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_CALENDARS
(
    SCHED_NAME    VARCHAR(120) NOT NULL,
    CALENDAR_NAME VARCHAR(200) NOT NULL,
    CALENDAR      BLOB         NOT NULL,
    PRIMARY KEY (SCHED_NAME, CALENDAR_NAME)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_PAUSED_TRIGGER_GRPS
(
    SCHED_NAME    VARCHAR(120) NOT NULL,
    TRIGGER_GROUP VARCHAR(200) NOT NULL,
    PRIMARY KEY (SCHED_NAME, TRIGGER_GROUP)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_FIRED_TRIGGERS
(
    SCHED_NAME        VARCHAR(120) NOT NULL,
    ENTRY_ID          VARCHAR(95)  NOT NULL,
    TRIGGER_NAME      VARCHAR(200) NOT NULL,
    TRIGGER_GROUP     VARCHAR(200) NOT NULL,
    INSTANCE_NAME     VARCHAR(200) NOT NULL,
    FIRED_TIME        BIGINT       NOT NULL,
    SCHED_TIME        BIGINT       NOT NULL,
    PRIORITY          INT          NOT NULL,
    STATE             VARCHAR(16)  NOT NULL,
    JOB_NAME          VARCHAR(200) NULL,
    JOB_GROUP         VARCHAR(200) NULL,
    IS_NONCONCURRENT  VARCHAR(1)   NULL,
    REQUESTS_RECOVERY VARCHAR(1)   NULL,
    PRIMARY KEY (SCHED_NAME, ENTRY_ID)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_SCHEDULER_STATE
(
    SCHED_NAME        VARCHAR(120) NOT NULL,
    INSTANCE_NAME     VARCHAR(200) NOT NULL,
    LAST_CHECKIN_TIME BIGINT       NOT NULL,
    CHECKIN_INTERVAL  BIGINT       NOT NULL,
    PRIMARY KEY (SCHED_NAME, INSTANCE_NAME)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS QRTZ_LOCKS
(
    SCHED_NAME VARCHAR(120) NOT NULL,
    LOCK_NAME  VARCHAR(40)  NOT NULL,
    PRIMARY KEY (SCHED_NAME, LOCK_NAME)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX IDX_QRTZ_T_J ON QRTZ_TRIGGERS (SCHED_NAME, JOB_NAME, JOB_GROUP);
CREATE INDEX IDX_QRTZ_T_C ON QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP, TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_N_G_STATE ON QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_GROUP, TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_N_STATE   ON QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP, TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_NEXT_FIRE_TIME ON QRTZ_TRIGGERS (SCHED_NAME, NEXT_FIRE_TIME);
CREATE INDEX IDX_QRTZ_T_NFT_ST   ON QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_STATE, NEXT_FIRE_TIME);
CREATE INDEX IDX_QRTZ_T_NFT_MISFIRE ON QRTZ_TRIGGERS (SCHED_NAME, MISFIRE_INSTR, NEXT_FIRE_TIME);
CREATE INDEX IDX_QRTZ_T_NFT_ST_MISFIRE ON QRTZ_TRIGGERS (SCHED_NAME, MISFIRE_INSTR, NEXT_FIRE_TIME, TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_NFT_ST_MISFIRE_GRP ON QRTZ_TRIGGERS (SCHED_NAME, MISFIRE_INSTR, NEXT_FIRE_TIME, TRIGGER_GROUP, TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_FT_TRIG_INST_NAME ON QRTZ_FIRED_TRIGGERS (SCHED_NAME, INSTANCE_NAME);
CREATE INDEX IDX_QRTZ_FT_INST_JOB_REQ_RCVRY ON QRTZ_FIRED_TRIGGERS (SCHED_NAME, INSTANCE_NAME, REQUESTS_RECOVERY);
CREATE INDEX IDX_QRTZ_FT_J_G ON QRTZ_FIRED_TRIGGERS (SCHED_NAME, JOB_NAME, JOB_GROUP);
CREATE INDEX IDX_QRTZ_FT_JG   ON QRTZ_FIRED_TRIGGERS (SCHED_NAME, JOB_GROUP);
CREATE INDEX IDX_QRTZ_FT_T_G  ON QRTZ_FIRED_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP);
CREATE INDEX IDX_QRTZ_FT_TG   ON QRTZ_FIRED_TRIGGERS (SCHED_NAME, TRIGGER_GROUP);


-- ============================================================================
-- 种子数据（UUID v7）
-- 固定 v7 常量通过 UUID_TO_BIN 写入；关联表用变量保持引用一致。
-- ============================================================================

-- 角色：超级管理员 / 普通用户
INSERT IGNORE INTO sys_role (id, role_name, role_code, description, data_scope, status, sort_order)
VALUES (UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), '超级管理员', 'admin', '系统超级管理员，拥有所有权限', 1, 1, 0);

INSERT IGNORE INTO sys_role (id, role_name, role_code, description, data_scope, status, sort_order)
VALUES (UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), '普通用户', 'user', '普通用户，拥有基本访问权限', 2, 1, 1);

-- 管理员账户（密码: admin123，BCrypt 加密）
INSERT IGNORE INTO sys_account (id, login_name, password, account_type, nickname, email, status, remark, real_name)
VALUES (UUID_TO_BIN('018cc251-f402-796a-8157-4e606a2f3958'), 'admin',
        '$2a$10$434ijQk7xgaxUBFSMGYA9uA32YMtn3.OFrRGzGH.UDPNF8cCdqM0S',
        1, 'Admin', 'admin@ruanzh.com', 1, '超级管理员账户', '系统管理员');

-- 关联管理员账户与超级管理员角色
INSERT IGNORE INTO sys_account_role (id, account_id, role_id)
VALUES (UUID_TO_BIN(UUID()),
        UUID_TO_BIN('018cc251-f402-796a-8157-4e606a2f3958'),
        UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'));

-- 菜单（顶级 parent_id = NULL）
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status, is_hidden)
VALUES (UUID_TO_BIN('018cc251-f403-7dec-879f-003288dc0889'), '仪表盘', 'dashboard', NULL, 2, '/dashboard', '/dashboard/page', 'Home', 'dashboard:view', 1, 1, 0);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), '系统管理', 'system', NULL, 1, 'Settings', 2, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f405-7c0d-8e3f-7b4c80d7b70e'), '开发工具', 'dev', NULL, 1, 'Code', 3, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f406-766b-8fe3-a0f0391b0501'), '文件管理', 'file', NULL, 1, 'File', 4, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f407-716b-8b88-f3fe1b2e7d20'), '账户管理', 'system:account',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/account', '/system/account/page', 'Users', 'system:account:view', 1, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f408-7847-8987-7423451c1db8'), '角色管理', 'system:role',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/role', '/system/role/page', 'Shield', 'system:role:view', 2, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f409-7334-8cb5-5ebe475c4757'), '部门管理', 'system:dept',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/sysDept', '/system/sysDept/page', 'Building', 'system:dept:view', 3, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f40a-7912-87c1-b443832e2166'), '菜单管理', 'system:menu',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/sysMenu', '/system/sysMenu/page', 'Menu', 'system:menu:view', 4, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f40b-72c4-89c7-277b7831a72a'), '字典管理', 'system:dict',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/sysDict', '/system/sysDict/page', 'Bookmark', 'system:dict:view', 5, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f40c-7d38-85ed-cb954c80458a'), '字典数据', 'system:dict-data',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/sysDictData', '/system/sysDictData/page', 'List', 'system:dictData:view', 6, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f40d-7465-87ba-4f7abe63fbcf'), '系统配置', 'system:config',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/config', '/system/config/page', 'Cog', 'system:config:view', 7, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f40e-7861-8326-a9366f83176f'), '职位管理', 'system:position',
        UUID_TO_BIN('018cc251-f404-77e9-83f4-55363447d96b'), 2, '/system/sysPosition', '/system/sysPosition/page', 'UserCheck', 'system:position:view', 8, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f40f-7554-86d6-271d4f406003'), '表配置', 'dev:table-config',
        UUID_TO_BIN('018cc251-f405-7c0d-8e3f-7b4c80d7b70e'), 2, '/dev/tableConfig', '/dev/tableConfig/page', 'Table', 'dev:tableConfig:view', 1, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f410-7166-8e99-e1ebfa858f3e'), '我的文件', 'file:my',
        UUID_TO_BIN('018cc251-f406-766b-8fe3-a0f0391b0501'), 2, '/file', '/file/page', 'FolderOpen', 'file:my:view', 1, 1);

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f411-77de-81a5-5b61004e4bf4'), '存储配置', 'file:config',
        UUID_TO_BIN('018cc251-f406-766b-8fe3-a0f0391b0501'), 2, '/file/config', '/file/config/page', 'HardDrive', 'file:config:view', 2, 1);

-- 为超级管理员角色分配全部菜单
INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), id
FROM sys_menu;

-- 字典
INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (UUID_TO_BIN('018cc251-f412-7482-83f0-1e501cfc10af'), '文件存储类型', 'file_storage_type', '文件存储配置的存储引擎类型');

INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (UUID_TO_BIN('018cc251-f413-7e5c-8bdc-2d46ababfc47'), '文件分享类型', 'file_share_type', '用户文件分享的访问方式');

INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'file_storage_type', '本地存储',   'local', 1, '#52c41a', '服务器本地文件系统'),
       (UUID_TO_BIN(UUID()), 'file_storage_type', 'MinIO',     'minio', 2, '#1890ff', 'MinIO 对象存储'),
       (UUID_TO_BIN(UUID()), 'file_storage_type', '阿里云OSS',  'oss',  3, '#ff4d4f', '阿里云对象存储');

INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (UUID_TO_BIN(UUID()), 'file_share_type', '公开分享', '1', 1, '#52c41a', '无需密码可直接访问'),
       (UUID_TO_BIN(UUID()), 'file_share_type', '密码访问', '2', 2, '#faad14', '需要密码才能访问');

-- 默认文件存储配置
INSERT INTO sys_file_config (id, config_name, storage_type, is_default, status, base_path, max_file_size, allowed_extensions)
VALUES (UUID_TO_BIN('018cc251-f414-7150-8b33-4c699fdd2c97'), '本地开发存储', 'local', 1, 1, './uploads', 52428800,
        'jpg,jpeg,png,gif,bmp,webp,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,zip,rar,7z,md');

-- 安全配置（登录/密码策略），幂等
INSERT INTO sys_config (id, config_name, config_key, config_value, remark)
VALUES
    (UUID_TO_BIN(UUID()), '密码最小长度',   'security.password.min.length',      '8',   '密码最短字符数，建议 6~12。修改后新密码即按此校验，存量密码不受影响'),
    (UUID_TO_BIN(UUID()), '密码最大长度',   'security.password.max.length',      '32',  '密码最长字符数，防止超长输入造成哈希计算开销。建议 32~128'),
    (UUID_TO_BIN(UUID()), '必须含大写字母', 'security.password.require.upper',   'true', '1/true 时新密码必须包含 A-Z；0/false 关闭'),
    (UUID_TO_BIN(UUID()), '必须含小写字母', 'security.password.require.lower',   'true', '1/true 时新密码必须包含 a-z；0/false 关闭'),
    (UUID_TO_BIN(UUID()), '必须含数字',     'security.password.require.digit',   'true', '1/true 时新密码必须包含 0-9；0/false 关闭'),
    (UUID_TO_BIN(UUID()), '必须含特殊字符', 'security.password.require.special', 'false','1/true 时新密码必须包含特殊符号(如 !@#$%)；0/false 关闭'),
    (UUID_TO_BIN(UUID()), '密码有效期(天)',  'security.password.expire.days',     '90',  '密码过期天数，0 表示永不过期。到期后登录强制要求改密'),
    (UUID_TO_BIN(UUID()), '禁止重复密码次数','security.password.history.count',   '5',   '登录/改密时不能使用最近这个次数的历史密码，0 表示不校验'),
    (UUID_TO_BIN(UUID()), '登录失败锁定次数', 'security.login.fail.max.count',   '5',   '密码错误达到该次数即触发账号锁定（与下方编号配合使用）'),
    (UUID_TO_BIN(UUID()), '登录失败锁定分钟', 'security.login.fail.lock.minutes','30',  '锁定持续时长（分钟），到期自动解除'),
    (UUID_TO_BIN(UUID()), '失败计数统计窗口', 'security.login.fail.lock.window', '15',  '仅统计最近这个分钟内的失败次数，避免历史累计误锁'),
    (UUID_TO_BIN(UUID()), '登录失败锁定开关', 'security.login.fail.lock.enabled','true','1/true 启用失败锁定；0/false 仅记录日志不锁定'),
    (UUID_TO_BIN(UUID()), '自助注册开关',    'security.register.enabled',        'true','是否开放自助注册接口，0/false 关闭注册仅管理员建号')
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    remark       = VALUES(remark);
