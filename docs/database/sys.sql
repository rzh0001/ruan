create table ruan.sys_account
(
    id                 bigint auto_increment comment '主键'
        primary key,
    login_name         varchar(64)             not null comment '登录账号',
    password           varchar(128)            null comment '密码',
    account_type       tinyint      default 0  not null comment '账户类型',
    nickname           varchar(128) default '' null comment '昵称',
    mobile             varchar(32)  default '' null comment '手机电话',
    email              varchar(64)  default '' null comment '邮件',
    avatar             varchar(256) default '' null comment '账户头像',
    data_scope         int          default 1  null comment '数据权限类型',
    status             tinyint      default 0  not null comment '数据状态',
    remark             varchar(255) default '' null comment '备注',
    activation_token   varchar(64)             null comment '激活链接',
    activation_expired datetime                null comment '过期时间',
    activation_date    datetime                null comment '激活时间',
    created            datetime                not null comment '创建时间',
    created_by         bigint                  not null comment '创建者',
    updated            datetime                null comment '修改时间',
    updated_by         bigint                  null comment '修改者',
    version            bigint                  not null comment '乐观锁',
    constraint uni_login_name
        unique (login_name)
)
    comment '用户表' row_format = DYNAMIC;

create table ruan.sys_login_log
(
    id          bigint auto_increment comment '主键'
        primary key,
    account_id  bigint          null comment '账号ID',
    login_name  varchar(64)     not null comment '登录账号',
    login_ip    varchar(50)     null comment '登录IP',
    login_time  datetime        not null comment '登录时间',
    status      int             not null comment '登录状态',
    message     varchar(126)    null comment '描述信息',
    user_agent  varchar(500)    null comment '用户代理',
    created     datetime        not null comment '创建时间',
    created_by  bigint unsigned not null comment '创建者',
    modified    datetime        null comment '修改时间',
    modified_by bigint unsigned null comment '修改者',
    version     bigint unsigned not null comment '乐观锁'
)
    comment '登录日志表';

create table ruan.sys_menu
(
    id              bigint auto_increment comment '主键ID'
        primary key,
    parent_id       bigint   default 0                 not null comment '父菜单ID (0表示根菜单)',
    menu_type       tinyint  default 1                 not null comment '菜单类型 (1=菜单 2=按钮)',
    menu_name       varchar(50)                        not null comment '菜单名称',
    permission      varchar(100)                       null comment '权限标识 (如: user:add)',
    path            varchar(200)                       null comment '路由地址 (如: /dashboard)',
    component_path  varchar(200)                       null comment '组件路径 (如: /system/user)',
    icon            varchar(100)                       null comment '菜单图标 (如: ri:user-line)',
    sort_order      int      default 0                 not null comment '菜单排序 (数字越小越靠前)',
    external_link   varchar(500)                       null comment '外部链接地址',
    redirect_path   varchar(200)                       null comment '激活路径 (重定向路径)',
    badge_text      varchar(50)                        null comment '文本徽章 (如: New, Hot)',
    is_enabled      tinyint  default 1                 not null comment '是否启用 (0=禁用 1=启用)',
    page_cache      tinyint  default 0                 not null comment '页面缓存 (0=不缓存 1=缓存)',
    is_hidden       tinyint  default 0                 not null comment '隐藏菜单 (0=显示 1=隐藏)',
    is_internal     tinyint  default 1                 not null comment '是否内嵌 (0=外部 1=内嵌)',
    show_breadcrumb tinyint  default 1                 not null comment '显示微章 (0=不显示 1=显示)',
    fixed_tab       tinyint  default 0                 not null comment '固定标签 (0=不固定 1=固定)',
    hide_breadcrumb tinyint  default 0                 not null comment '标签隐藏 (0=显示 1=隐藏)',
    fullscreen      tinyint  default 0                 not null comment '全屏页面 (0=否 1=是)',
    role_codes      varchar(500)                       null comment '角色权限 (多个用逗号分隔)',
    created         datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by      bigint                             null comment '创建人ID',
    updated         datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by      bigint                             null comment '更新人ID',
    version         int      default 0                 not null comment '乐观锁版本号'
)
    comment '系统菜单表' collate = utf8mb4_unicode_ci;

create index idx_is_enabled
    on ruan.sys_menu (is_enabled);

create index idx_menu_type
    on ruan.sys_menu (menu_type);

create index idx_parent_id
    on ruan.sys_menu (parent_id);

create index idx_sort_order
    on ruan.sys_menu (sort_order);

