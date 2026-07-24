-- ============================================================================
-- V1: 初始化数据库表结构
-- 描述: 创建所有业务表、Quartz 任务调度表
-- 数据库: MySQL 8.0+
-- 编码: utf8mb4
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 系统管理模块
-- ----------------------------------------------------------------------------

-- 账户表
CREATE TABLE IF NOT EXISTS sys_account
(
    id                 BIGINT AUTO_INCREMENT COMMENT '主键',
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
    dept_id            BIGINT                 NULL COMMENT '所属部门ID',
    position_id        BIGINT                 NULL COMMENT '职位ID',
    real_name          VARCHAR(50)            NULL COMMENT '真实姓名',
    is_dept_leader     TINYINT    DEFAULT 0   NULL COMMENT '是否部门主管：1是，0否',
    created            DATETIME               NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by         BIGINT                 NULL COMMENT '创建人ID',
    updated            DATETIME               NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    updated_by         BIGINT                 NULL COMMENT '修改人ID',
    version            BIGINT                 NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uni_login_name UNIQUE (login_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '账户';

CREATE INDEX idx_dept_id ON sys_account (dept_id);
CREATE INDEX idx_position_id ON sys_account (position_id);

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role
(
    id          BIGINT AUTO_INCREMENT COMMENT '角色ID',
    role_name   VARCHAR(50)       NOT NULL COMMENT '角色名称',
    role_code   VARCHAR(50)       NULL COMMENT '角色编码',
    description VARCHAR(200)      NULL COMMENT '角色描述',
    data_scope  TINYINT DEFAULT 1 NULL COMMENT '数据权限范围：1全部，2本部门及下级，3本部门，4仅本人',
    status      TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    sort_order  INT     DEFAULT 0 NULL COMMENT '显示顺序',
    created     DATETIME          NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT            NULL COMMENT '创建人ID',
    updated     DATETIME          NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT            NULL COMMENT '更新人ID',
    version     INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT role_code UNIQUE (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色表';

CREATE INDEX idx_role_code ON sys_role (role_code);

-- 账户角色关联表
CREATE TABLE IF NOT EXISTS sys_account_role
(
    id         BIGINT AUTO_INCREMENT COMMENT 'ID',
    account_id BIGINT       NOT NULL COMMENT '账户ID',
    role_id    BIGINT       NOT NULL COMMENT '角色ID',
    created    DATETIME     NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT       NULL COMMENT '创建人ID',
    updated    DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT       NULL COMMENT '更新人ID',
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
    id              BIGINT AUTO_INCREMENT COMMENT '菜单ID',
    menu_name       VARCHAR(50)       NOT NULL COMMENT '菜单名称',
    menu_code       VARCHAR(100)      NULL COMMENT '菜单编码',
    parent_id       BIGINT  DEFAULT 0 NULL COMMENT '父菜单ID：0表示顶级菜单',
    menu_type       TINYINT DEFAULT 1 NULL COMMENT '菜单类型：1目录，2菜单，3按钮',
    path            VARCHAR(200)      NULL COMMENT '路由路径',
    component       VARCHAR(200)      NULL COMMENT '组件路径',
    redirect        VARCHAR(200)      NULL COMMENT '重定向路径',
    icon            VARCHAR(50)       NULL COMMENT '图标',
    title           VARCHAR(50)       NULL COMMENT '菜单标题',
    is_hidden       TINYINT DEFAULT 0 NULL COMMENT '是否隐藏：1隐藏，0显示',
    is_cache        TINYINT DEFAULT 1 NULL COMMENT '是否缓存：1缓存，0不缓存',
    is_affix        TINYINT DEFAULT 0 NULL COMMENT '是否固定：1固定，0不固定',
    permission_code VARCHAR(100)      NULL COMMENT '权限标识',
    sort_order      INT     DEFAULT 0 NULL COMMENT '显示顺序',
    status          TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    created         DATETIME          NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BIGINT            NULL COMMENT '创建人ID',
    updated         DATETIME          NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BIGINT            NULL COMMENT '更新人ID',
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
    id         BIGINT AUTO_INCREMENT COMMENT 'ID',
    role_id    BIGINT        NOT NULL COMMENT '角色ID',
    menu_id    BIGINT        NOT NULL COMMENT '菜单ID',
    created    DATETIME      NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT        NULL COMMENT '创建人ID',
    updated    DATETIME      NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT        NULL COMMENT '更新人ID',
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
    id              BIGINT AUTO_INCREMENT COMMENT '权限ID',
    permission_name VARCHAR(50)       NOT NULL COMMENT '权限名称',
    permission_code VARCHAR(100)      NULL COMMENT '权限编码',
    permission_type TINYINT DEFAULT 3 NULL COMMENT '权限类型：3接口权限',
    resource_url    VARCHAR(200)      NULL COMMENT '资源URL',
    request_method  VARCHAR(10)       NULL COMMENT '请求方法：GET,POST,PUT,DELETE等',
    description     VARCHAR(200)      NULL COMMENT '权限描述',
    sort_order      INT     DEFAULT 0 NULL COMMENT '显示顺序',
    status          TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    created         DATETIME          NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BIGINT            NULL COMMENT '创建人ID',
    updated         DATETIME          NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BIGINT            NULL COMMENT '更新人ID',
    version         INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_permission_code UNIQUE (permission_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '权限表';

CREATE INDEX idx_perm_code   ON sys_permission (permission_code);
CREATE INDEX idx_resource_url ON sys_permission (resource_url);

-- 角色权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission
(
    id            BIGINT AUTO_INCREMENT COMMENT 'ID',
    role_id       BIGINT        NOT NULL COMMENT '角色ID',
    permission_id BIGINT        NOT NULL COMMENT '权限ID',
    created       DATETIME      NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by    BIGINT        NULL COMMENT '创建人ID',
    updated       DATETIME      NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by    BIGINT        NULL COMMENT '更新人ID',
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
    id                BIGINT AUTO_INCREMENT COMMENT '部门ID',
    dept_name         VARCHAR(50)       NOT NULL COMMENT '部门名称',
    parent_id         BIGINT  DEFAULT 0 NULL COMMENT '父部门ID：0表示顶级部门',
    dept_code         VARCHAR(50)       NULL COMMENT '部门编码',
    dept_level        INT     DEFAULT 1 NULL COMMENT '部门层级：1为顶级',
    dept_path         VARCHAR(500)      NULL COMMENT '部门路径：如：1,2,3',
    leader_account_id BIGINT            NULL COMMENT '部门主管账户ID',
    phone             VARCHAR(20)       NULL COMMENT '联系电话',
    email             VARCHAR(50)       NULL COMMENT '邮箱',
    status            TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    sort_order        INT     DEFAULT 0 NULL COMMENT '显示顺序',
    created           DATETIME          NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by        BIGINT            NULL COMMENT '创建人ID',
    updated           DATETIME          NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by        BIGINT            NULL COMMENT '更新人ID',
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
    id          BIGINT AUTO_INCREMENT COMMENT '字典ID',
    dict_name   VARCHAR(100) NOT NULL COMMENT '字典名称',
    dict_code   VARCHAR(40)  NOT NULL COMMENT '字典标识',
    description VARCHAR(500) NULL COMMENT '字典描述',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT       NULL COMMENT '创建人ID',
    updated     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT       NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_dict_code UNIQUE (dict_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典表';

CREATE INDEX idx_dict_code ON sys_dict (dict_code);

-- 字典数据表
CREATE TABLE IF NOT EXISTS sys_dict_data
(
    id         BIGINT AUTO_INCREMENT COMMENT '字典数据ID',
    dict_code  VARCHAR(100) NOT NULL COMMENT '字典标识',
    dict_label VARCHAR(100) NOT NULL COMMENT '字典标签',
    dict_value VARCHAR(100) NOT NULL COMMENT '字典键值',
    parent_id  BIGINT  DEFAULT 0  NULL COMMENT '上级ID：0表示顶级',
    sort_order INT     DEFAULT 0  NOT NULL COMMENT '显示顺序',
    tag_color  VARCHAR(100)       NULL COMMENT '标签颜色',
    remark     VARCHAR(500)       NULL COMMENT '备注',
    created    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT             NULL COMMENT '创建人ID',
    updated    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT             NULL COMMENT '更新人ID',
    version    BIGINT   NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_dict_code_value UNIQUE (dict_code, dict_value)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典数据表';

CREATE INDEX idx_dd_dict_code  ON sys_dict_data (dict_code);
CREATE INDEX idx_dd_parent_id  ON sys_dict_data (parent_id);
CREATE INDEX idx_dd_sort_order ON sys_dict_data (sort_order);

-- 系统配置表
CREATE TABLE IF NOT EXISTS sys_config
(
    id         BIGINT AUTO_INCREMENT COMMENT '主键ID',
    module     VARCHAR(50)    NOT NULL COMMENT '模块',
    `group`    VARCHAR(30)    NULL COMMENT '配置组',
    code       VARCHAR(50)    NOT NULL COMMENT '键',
    value      VARCHAR(100)   NOT NULL COMMENT '值',
    remark     VARCHAR(200)   NULL COMMENT '描述',
    created    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT         NULL COMMENT '创建人ID',
    updated    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT         NULL COMMENT '更新人ID',
    version    BIGINT DEFAULT 0 NOT NULL COMMENT '版本号',
    PRIMARY KEY (id),
    CONSTRAINT uk_config_code UNIQUE (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统配置表';

CREATE INDEX idx_config_created ON sys_config (created);

-- 数据权限表
CREATE TABLE IF NOT EXISTS sys_data_permission
(
    id              BIGINT AUTO_INCREMENT COMMENT 'ID',
    account_id      BIGINT            NOT NULL COMMENT '账户ID',
    data_type       VARCHAR(50)       NOT NULL COMMENT '数据类型（如：order, task等）',
    data_id         BIGINT            NOT NULL COMMENT '数据ID',
    permission_type TINYINT DEFAULT 1 NULL COMMENT '权限类型：1查看，2编辑，3删除',
    assigned_by     BIGINT            NULL COMMENT '分配人ID',
    assigned_time   DATETIME          NULL COMMENT '分配时间',
    expire_time     DATETIME          NULL COMMENT '过期时间',
    status          TINYINT DEFAULT 1 NULL COMMENT '状态：1有效，0无效',
    created         DATETIME          NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by      BIGINT            NULL COMMENT '创建人ID',
    updated         DATETIME          NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BIGINT            NULL COMMENT '更新人ID',
    version         INT     DEFAULT 0 NULL COMMENT '版本号',
    PRIMARY KEY (id),
    CONSTRAINT fk_sdp_account FOREIGN KEY (account_id) REFERENCES sys_account (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '数据权限表';

CREATE INDEX idx_sdp_account_data ON sys_data_permission (account_id, data_type, data_id);
CREATE INDEX idx_sdp_assigned_by  ON sys_data_permission (assigned_by);

-- 职位表
CREATE TABLE IF NOT EXISTS sys_position
(
    id             BIGINT AUTO_INCREMENT COMMENT '职位ID',
    position_name  VARCHAR(50)       NOT NULL COMMENT '职位名称',
    position_code  VARCHAR(50)       NULL COMMENT '职位编码',
    position_level INT     DEFAULT 1 NULL COMMENT '职位级别，数字越大级别越高',
    description    VARCHAR(200)      NULL COMMENT '职位描述',
    status         TINYINT DEFAULT 1 NULL COMMENT '状态：1正常，0停用',
    sort_order     INT     DEFAULT 0 NULL COMMENT '显示顺序',
    created        DATETIME          NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by     BIGINT            NULL COMMENT '创建人ID',
    updated        DATETIME          NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by     BIGINT            NULL COMMENT '更新人ID',
    version        INT     DEFAULT 0 NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_position_code UNIQUE (position_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '职位表';

CREATE INDEX idx_position_code ON sys_position (position_code);

-- 登录日志表
CREATE TABLE IF NOT EXISTS sys_login_log
(
    id         BIGINT AUTO_INCREMENT COMMENT '主键',
    account_id BIGINT          NULL COMMENT '账号ID',
    login_name VARCHAR(64)     NOT NULL COMMENT '登录账号',
    login_ip   VARCHAR(50)     NULL COMMENT '登录IP',
    login_time DATETIME        NOT NULL COMMENT '登录时间',
    status     INT             NOT NULL COMMENT '登录状态',
    message    VARCHAR(126)    NULL COMMENT '描述信息',
    user_agent VARCHAR(500)    NULL COMMENT '用户代理',
    created    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT          NOT NULL COMMENT '创建人ID',
    updated    DATETIME        NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    updated_by BIGINT          NULL COMMENT '修改人ID',
    version    BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '登录日志表';


-- ----------------------------------------------------------------------------
-- 开发工具模块
-- ----------------------------------------------------------------------------

-- 开发工具表配置表
CREATE TABLE IF NOT EXISTS dev_table_config
(
    id                   BIGINT AUTO_INCREMENT COMMENT '主键ID',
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
    created_by           BIGINT       NULL COMMENT '创建人ID',
    updated              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by           BIGINT       NULL COMMENT '更新人ID',
    version              BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_table_name UNIQUE (table_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '开发工具表配置表';

CREATE INDEX idx_dtc_module_name ON dev_table_config (module_name);

-- 开发工具字段配置表
CREATE TABLE IF NOT EXISTS dev_column_config
(
    id                 BIGINT AUTO_INCREMENT COMMENT '主键ID',
    config_id          BIGINT        NOT NULL COMMENT '配置ID',
    column_name        VARCHAR(100)  NOT NULL COMMENT '数据库字段名',
    column_type        VARCHAR(100)  NOT NULL COMMENT '数据库字段类型',
    column_length      INT           NULL COMMENT '字段长度',
    is_nullable        TINYINT       NOT NULL COMMENT '是否可为空：0-否 1-是',
    column_default     VARCHAR(50)   NULL COMMENT '默认值',
    column_comment     VARCHAR(100)  NULL COMMENT '字段注释',
    is_primary_key     TINYINT       DEFAULT 0 NULL COMMENT '是否主键：0-否 1-是',
    java_field_name    VARCHAR(100)  NOT NULL COMMENT 'Java字段名',
    java_type          VARCHAR(100)  NOT NULL COMMENT 'Java类型',
    field_label        VARCHAR(100)  NOT NULL COMMENT '字段显示名称',
    field_description  VARCHAR(100)  NULL COMMENT '字段描述',
    sort_order         INT           DEFAULT 0 NULL COMMENT '排序',
    form_type          VARCHAR(50)   DEFAULT 'input' NULL COMMENT '表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image,color',
    is_default_show    TINYINT       DEFAULT 1 NULL COMMENT '默认显示配置：0-否 1-是',
    is_editable        TINYINT       DEFAULT 1 NULL COMMENT '是否可编辑：0-不可编辑 1-可编辑',
    is_required        TINYINT       DEFAULT 0 NULL COMMENT '是否必填：0-否 1-是',
    is_readonly        TINYINT       DEFAULT 0 NULL COMMENT '是否只读：0-否 1-是',
    is_ignored         TINYINT       DEFAULT 0 NULL COMMENT '是否忽略：0-否 1-是',
    min_length         INT           NULL COMMENT '最小长度',
    max_length         INT           NULL COMMENT '最大长度',
    min_value          DECIMAL(10,2) NULL COMMENT '最小值',
    max_value          DECIMAL(10,2) NULL COMMENT '最大值',
    regex_pattern      VARCHAR(500)  NULL COMMENT '正则表达式',
    validation_message VARCHAR(200)  NULL COMMENT '验证失败消息',
    is_query_field     TINYINT       DEFAULT 0 NULL COMMENT '是否查询字段：0-否 1-是',
    query_type         VARCHAR(50)   DEFAULT 'eq' NULL COMMENT '查询类型：eq,ne,like,gt,ge,lt,le,in,between',
    is_list_show       TINYINT       DEFAULT 1 NULL COMMENT '是否在列表显示：0-否 1-是',
    list_width         INT           NULL COMMENT '列表列宽度',
    is_sortable        TINYINT       DEFAULT 0 NULL COMMENT '是否可排序：0-否 1-是',
    dict_code          VARCHAR(100)  NULL COMMENT '数据字典编码',
    custom_options     TEXT          NULL COMMENT '自定义选项JSON',
    options_api_url    VARCHAR(500)  NULL COMMENT '选项数据API地址',
    option_label_field VARCHAR(100)  NULL COMMENT '选项标签字段',
    option_value_field VARCHAR(100)  NULL COMMENT '选项值字段',
    created            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by         BIGINT        NULL COMMENT '创建人ID',
    updated            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by         BIGINT        NULL COMMENT '更新人ID',
    version            BIGINT        NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT fk_dcc_config FOREIGN KEY (config_id) REFERENCES dev_table_config (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '开发工具字段配置表';

CREATE INDEX idx_dcc_column_name ON dev_column_config (column_name);
CREATE INDEX idx_dcc_config_id   ON dev_column_config (config_id);
CREATE INDEX idx_dcc_sort_order  ON dev_column_config (sort_order);


-- ----------------------------------------------------------------------------
-- 任务调度模块
-- ----------------------------------------------------------------------------

-- 定时任务调度表
CREATE TABLE IF NOT EXISTS job_info
(
    id              INT AUTO_INCREMENT COMMENT '任务ID',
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
    created_by      BIGINT      DEFAULT 0  NOT NULL COMMENT '创建人ID',
    updated         DATETIME    DEFAULT CURRENT_TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by      BIGINT      DEFAULT 0  NULL COMMENT '更新人ID',
    version         BIGINT      DEFAULT 0  NOT NULL COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '定时任务调度表';

-- 定时任务日志表
CREATE TABLE IF NOT EXISTS job_log
(
    id             BIGINT AUTO_INCREMENT COMMENT '任务日志ID',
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
    created_by     BIGINT                 NOT NULL COMMENT '创建人ID',
    updated        DATETIME               NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by     BIGINT                 NULL COMMENT '更新人ID',
    version        BIGINT      DEFAULT 0  NOT NULL COMMENT '乐观锁',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '定时任务调度日志表';


-- ----------------------------------------------------------------------------
-- Quartz 任务调度表
-- 参考: https://github.com/quartz-scheduler/quartz/blob/main/quartz-core/src/main/resources/org/quartz/impl/jdbcjobstore/tables_mysql_innodb.sql
-- ----------------------------------------------------------------------------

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
