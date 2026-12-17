-- ⚠️ 已废弃，不再维护：本脚本为过时的全量初始化脚本，数据库初始化/重建请以
--    ruan-starter/src/main/resources/db/migration/ 下的 Flyway 迁移从空库全量执行为准。
-- ============================================================================
-- Ruan 全量初始化脚本（历史 bigint 自增主键版，ruan. 前缀）
-- ----------------------------------------------------------------------------
-- ⚠️ 历史脚本，不是主脚本：主键为 bigint AUTO_INCREMENT，仅用于旧环境追溯/比对。
--    新建库请使用 init_uuid_v7.sql（UUID v7 / BINARY(16)），或直接用 Flyway 执行
--    V1 → V2 → V3 → V4 → V5 → V6 → V7。本脚本的语义与迁移等价：
--      * V1：建表 + 基础种子；V2：清理 dev 模块；V3：idx_login_log_account_time /
--        idx_account_email / idx_account_activation_token 三索引（本脚本已补齐）；
--      * V4：账户多部门 sys_account_dept + sys_position.dept_id/data_scope，
--        回填仅迁移显式 2~5 档，DEFAULT 1(ALL)/NULL 落成 NULL，并用 EXISTS 跳过悬空外键；
--      * V5：96 个三段式权限码种子 + admin 全量授权 + user 18 个 :view 授权；
--      * V6：幂等加固（收紧 data_scope、补索引/列），Flyway 单独执行；
--      * V7：reconcile 幂等收敛（补 96 码种子 + admin/user 授权 + 重复 V6 加固）。
--    已应用草稿 V4 的库需先 `flyway repair` 刷新 V4 checksum；但 repair 不会让已 success 的
--    草稿 V5/V6 重跑，应靠 V7 幂等收敛（推荐）或删除 V5/V6 历史记录让 Flyway 重跑。
-- ============================================================================

create table ruan.job_info
(
    id              int auto_increment comment '浠诲姟ID'
        primary key,
    job_name        varchar(64)                            not null comment '浠诲姟鍚嶇О',
    job_group       varchar(64)  default 'DEFAULT'         not null comment '浠诲姟缁勫悕',
    invoke_target   varchar(256)                           not null comment '璋冪敤鐩爣',
    job_params      varchar(500) default ''                null comment '浠诲姟鍙傛暟',
    cron_expression varchar(255) default ''                null comment 'cron鎵ц琛ㄨ揪寮?,
    misfire_policy  tinyint      default 3                 null comment '璁″垝鎵ц閿欒绛栫暐锛?绔嬪嵆鎵ц 2鎵ц涓€娆?3鏀惧純鎵ц锛?,
    concurrent      tinyint      default 1                 null comment '鏄惁骞跺彂鎵ц锛?鍏佽 1绂佹锛?,
    status          tinyint      default 0                 null comment '鐘舵€侊紙0姝ｅ父 1鏆傚仠锛?,
    remark          varchar(500) default ''                null comment '澶囨敞淇℃伅',
    created         datetime     default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    created_by      bigint       default 0                 not null comment '鍒涘缓鑰?,
    updated         datetime     default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    updated_by      bigint       default 0                 null comment '鏇存柊鑰?,
    version         bigint       default 0                 not null comment '涔愯閿?
)
    comment '瀹氭椂浠诲姟璋冨害琛?;

create table ruan.job_log
(
    id             bigint auto_increment comment '浠诲姟鏃ュ織ID'
        primary key,
    job_name       varchar(64)              not null comment '浠诲姟鍚嶇О',
    job_group      varchar(64)              not null comment '浠诲姟缁勫悕',
    invoke_target  varchar(256)             not null comment '璋冪敤鐩爣',
    job_params     varchar(500)  default '' null comment '浠诲姟鍙傛暟',
    job_message    varchar(500)             null comment '鏃ュ織淇℃伅',
    status         tinyint       default 0  null comment '鎵ц鐘舵€侊紙0姝ｅ父 1澶辫触锛?,
    exception_info varchar(2000) default '' null comment '寮傚父淇℃伅',
    start_time     datetime                 null comment '寮€濮嬫椂闂?,
    stop_time      datetime                 null comment '缁撴潫鏃堕棿',
    cost_time      bigint        default 0  null comment '鑰楁椂(姣)',
    created        datetime                 not null comment '鍒涘缓鏃堕棿',
    created_by     bigint                   not null comment '鍒涘缓鑰?,
    updated        datetime                 null comment '鏇存柊鏃堕棿',
    updated_by     bigint                   null comment '鏇存柊鑰?,
    version        bigint        default 0  not null comment '涔愯閿?
)
    comment '瀹氭椂浠诲姟璋冨害鏃ュ織琛?;

create table ruan.qrtz_calendars
(
    SCHED_NAME    varchar(120) not null,
    CALENDAR_NAME varchar(200) not null,
    CALENDAR      blob         not null,
    primary key (SCHED_NAME, CALENDAR_NAME)
);

create table ruan.qrtz_fired_triggers
(
    SCHED_NAME        varchar(120) not null,
    ENTRY_ID          varchar(95)  not null,
    TRIGGER_NAME      varchar(200) not null,
    TRIGGER_GROUP     varchar(200) not null,
    INSTANCE_NAME     varchar(200) not null,
    FIRED_TIME        bigint       not null,
    SCHED_TIME        bigint       not null,
    PRIORITY          int          not null,
    STATE             varchar(16)  not null,
    JOB_NAME          varchar(200) null,
    JOB_GROUP         varchar(200) null,
    IS_NONCONCURRENT  varchar(1)   null,
    REQUESTS_RECOVERY varchar(1)   null,
    primary key (SCHED_NAME, ENTRY_ID)
);

create table ruan.qrtz_job_details
(
    SCHED_NAME        varchar(120) not null,
    JOB_NAME          varchar(200) not null,
    JOB_GROUP         varchar(200) not null,
    DESCRIPTION       varchar(250) null,
    JOB_CLASS_NAME    varchar(250) not null,
    IS_DURABLE        varchar(1)   not null,
    IS_NONCONCURRENT  varchar(1)   not null,
    IS_UPDATE_DATA    varchar(1)   not null,
    REQUESTS_RECOVERY varchar(1)   not null,
    JOB_DATA          blob         null,
    primary key (SCHED_NAME, JOB_NAME, JOB_GROUP)
);

create table ruan.qrtz_locks
(
    SCHED_NAME varchar(120) not null,
    LOCK_NAME  varchar(40)  not null,
    primary key (SCHED_NAME, LOCK_NAME)
);

create table ruan.qrtz_paused_trigger_grps
(
    SCHED_NAME    varchar(120) not null,
    TRIGGER_GROUP varchar(200) not null,
    primary key (SCHED_NAME, TRIGGER_GROUP)
);

create table ruan.qrtz_scheduler_state
(
    SCHED_NAME        varchar(120) not null,
    INSTANCE_NAME     varchar(200) not null,
    LAST_CHECKIN_TIME bigint       not null,
    CHECKIN_INTERVAL  bigint       not null,
    primary key (SCHED_NAME, INSTANCE_NAME)
);

create table ruan.qrtz_triggers
(
    SCHED_NAME     varchar(120) not null,
    TRIGGER_NAME   varchar(200) not null,
    TRIGGER_GROUP  varchar(200) not null,
    JOB_NAME       varchar(200) not null,
    JOB_GROUP      varchar(200) not null,
    DESCRIPTION    varchar(250) null,
    NEXT_FIRE_TIME bigint       null,
    PREV_FIRE_TIME bigint       null,
    PRIORITY       int          null,
    TRIGGER_STATE  varchar(16)  not null,
    TRIGGER_TYPE   varchar(8)   not null,
    START_TIME     bigint       not null,
    END_TIME       bigint       null,
    CALENDAR_NAME  varchar(200) null,
    MISFIRE_INSTR  smallint     null,
    JOB_DATA       blob         null,
    primary key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    constraint qrtz_triggers_ibfk_1
        foreign key (SCHED_NAME, JOB_NAME, JOB_GROUP) references ruan.qrtz_job_details (SCHED_NAME, JOB_NAME, JOB_GROUP)
);

create table ruan.qrtz_blob_triggers
(
    SCHED_NAME    varchar(120) not null,
    TRIGGER_NAME  varchar(200) not null,
    TRIGGER_GROUP varchar(200) not null,
    BLOB_DATA     blob         null,
    primary key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    constraint qrtz_blob_triggers_ibfk_1
        foreign key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) references ruan.qrtz_triggers (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
);

create table ruan.qrtz_cron_triggers
(
    SCHED_NAME      varchar(120) not null,
    TRIGGER_NAME    varchar(200) not null,
    TRIGGER_GROUP   varchar(200) not null,
    CRON_EXPRESSION varchar(120) not null,
    TIME_ZONE_ID    varchar(80)  null,
    primary key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    constraint qrtz_cron_triggers_ibfk_1
        foreign key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) references ruan.qrtz_triggers (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
);

create table ruan.qrtz_simple_triggers
(
    SCHED_NAME      varchar(120) not null,
    TRIGGER_NAME    varchar(200) not null,
    TRIGGER_GROUP   varchar(200) not null,
    REPEAT_COUNT    bigint       not null,
    REPEAT_INTERVAL bigint       not null,
    TIMES_TRIGGERED bigint       not null,
    primary key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    constraint qrtz_simple_triggers_ibfk_1
        foreign key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) references ruan.qrtz_triggers (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
);

create table ruan.qrtz_simprop_triggers
(
    SCHED_NAME    varchar(120)   not null,
    TRIGGER_NAME  varchar(200)   not null,
    TRIGGER_GROUP varchar(200)   not null,
    STR_PROP_1    varchar(512)   null,
    STR_PROP_2    varchar(512)   null,
    STR_PROP_3    varchar(512)   null,
    INT_PROP_1    int            null,
    INT_PROP_2    int            null,
    LONG_PROP_1   bigint         null,
    LONG_PROP_2   bigint         null,
    DEC_PROP_1    decimal(13, 4) null,
    DEC_PROP_2    decimal(13, 4) null,
    BOOL_PROP_1   varchar(1)     null,
    BOOL_PROP_2   varchar(1)     null,
    primary key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    constraint qrtz_simprop_triggers_ibfk_1
        foreign key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) references ruan.qrtz_triggers (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
);

create index SCHED_NAME
    on ruan.qrtz_triggers (SCHED_NAME, JOB_NAME, JOB_GROUP);

create table ruan.sys_account
(
    id                 bigint auto_increment comment '涓婚敭'
        primary key,
    login_name         varchar(64)             not null comment '鐧诲綍璐﹀彿',
    password           varchar(128)            null comment '瀵嗙爜',
    account_type       tinyint      default 0  not null comment '璐︽埛绫诲瀷',
    nickname           varchar(128) default '' null comment '鏄电О',
    mobile             varchar(32)  default '' null comment '鎵嬫満鐢佃瘽',
    email              varchar(64)  default '' null comment '閭欢',
    avatar             varchar(256) default '' null comment '璐︽埛澶村儚',
    data_scope         int          default 1  null comment '鏁版嵁鏉冮檺绫诲瀷',
    status             tinyint      default 0  not null comment '鏁版嵁鐘舵€?,
    remark             varchar(255) default '' null comment '澶囨敞',
    activation_token   varchar(64)             null comment '婵€娲婚摼鎺?,
    activation_expired datetime                null comment '杩囨湡鏃堕棿',
    activation_date    datetime                null comment '婵€娲绘椂闂?,
    created            datetime                not null comment '鍒涘缓鏃堕棿',
    created_by         bigint                  not null comment '鍒涘缓鑰?,
    updated            datetime                null comment '淇敼鏃堕棿',
    updated_by         bigint                  null comment '淇敼鑰?,
    version            bigint                  not null comment '涔愯閿?,
    dept_id            bigint                  null comment '鎵€灞為儴闂↖D',
    position_id        bigint                  null comment '鑱屼綅ID',
    real_name          varchar(50)             null comment '鐪熷疄濮撳悕',
    is_dept_leader     tinyint      default 0  null comment '鏄惁閮ㄩ棬涓荤锛?鏄紝0鍚?,
    constraint uni_login_name
        unique (login_name)
)
    comment '璐︽埛' row_format = DYNAMIC;

create index idx_dept_id
    on ruan.sys_account (dept_id);

create index idx_position_id
    on ruan.sys_account (position_id);

-- 等价于 V3__performance_indexes.sql：邮箱登录 / 激活令牌查询
create index idx_account_email
    on ruan.sys_account (email);

create index idx_account_activation_token
    on ruan.sys_account (activation_token);

create table ruan.sys_config
(
    id         bigint auto_increment comment '涓婚敭ID'
        primary key,
    module     varchar(50)      not null comment '妯″潡',
    `group`    varchar(30)      null comment '閰嶇疆缁?,
    code       varchar(50)      not null comment '閿?,
    value      varchar(100)     not null comment '鍊?,
    remark     varchar(200)     null comment '鎻忚堪',
    created    datetime         not null comment '鍒涘缓鏃堕棿',
    created_by bigint           null comment '鍒涘缓浜篒D',
    updated    datetime         not null comment '鏇存柊鏃堕棿',
    updated_by bigint           null comment '鏇存柊浜篒D',
    version    bigint default 0 not null comment '鐗堟湰鍙?,
    constraint uk_key
        unique (code)
)
    comment '绯荤粺閰嶇疆琛? collate = utf8mb4_unicode_ci;

create index idx_created
    on ruan.sys_config (created);

create table ruan.sys_data_permission
(
    id              bigint auto_increment comment 'ID'
        primary key,
    account_id      bigint            not null comment '璐︽埛ID',
    data_type       varchar(50)       not null comment '鏁版嵁绫诲瀷锛堝锛歰rder, task绛夛級',
    data_id         bigint            not null comment '鏁版嵁ID',
    permission_type tinyint default 1 null comment '鏉冮檺绫诲瀷锛?鏌ョ湅锛?缂栬緫锛?鍒犻櫎',
    assigned_by     bigint            null comment '鍒嗛厤浜篒D',
    assigned_time   datetime          null comment '鍒嗛厤鏃堕棿',
    expire_time     datetime          null comment '杩囨湡鏃堕棿',
    status          tinyint default 1 null comment '鐘舵€侊細1鏈夋晥锛?鏃犳晥',
    created         datetime          null comment '鍒涘缓鏃堕棿',
    created_by      bigint            null comment '鍒涘缓浜?,
    updated         datetime          null comment '鏇存柊鏃堕棿',
    updated_by      bigint            null comment '鏇存柊浜?,
    version         int     default 0 null comment '鐗堟湰鍙?,
    constraint sys_data_permission_ibfk_1
        foreign key (account_id) references ruan.sys_account (id)
            on delete cascade
)
    comment '鏁版嵁鏉冮檺琛?;

create index idx_account_data
    on ruan.sys_data_permission (account_id, data_type, data_id);

create index idx_assigned_by
    on ruan.sys_data_permission (assigned_by);

create table ruan.sys_dept
(
    id                bigint auto_increment comment '閮ㄩ棬ID'
        primary key,
    dept_name         varchar(50)       not null comment '閮ㄩ棬鍚嶇О',
    parent_id         bigint  default 0 null comment '鐖堕儴闂↖D锛?琛ㄧず椤剁骇閮ㄩ棬',
    dept_code         varchar(50)       null comment '閮ㄩ棬缂栫爜',
    dept_level        int     default 1 null comment '閮ㄩ棬灞傜骇锛?涓洪《绾?,
    dept_path         varchar(500)      null comment '閮ㄩ棬璺緞锛氬锛?,2,3',
    leader_account_id bigint            null comment '閮ㄩ棬涓荤璐︽埛ID',
    phone             varchar(20)       null comment '鑱旂郴鐢佃瘽',
    email             varchar(50)       null comment '閭',
    status            tinyint default 1 null comment '鐘舵€侊細1姝ｅ父锛?鍋滅敤',
    sort_order        int     default 0 null comment '鏄剧ず椤哄簭',
    created           datetime          null comment '鍒涘缓鏃堕棿',
    created_by        bigint            null comment '鍒涘缓浜?,
    updated           datetime          null comment '鏇存柊鏃堕棿',
    updated_by        bigint            null comment '鏇存柊浜?,
    version           int     default 0 null comment '鐗堟湰鍙?,
    constraint dept_code
        unique (dept_code)
)
    comment '閮ㄩ棬琛?;

create index idx_dept_code
    on ruan.sys_dept (dept_code);

create index idx_leader_account_id
    on ruan.sys_dept (leader_account_id);

create index idx_parent_id
    on ruan.sys_dept (parent_id);

create table ruan.sys_dict
(
    id          bigint auto_increment comment '瀛楀吀ID'
        primary key,
    dict_name   varchar(100)                       not null comment '瀛楀吀鍚嶇О',
    dict_code   varchar(40)                        not null comment '瀛楀吀鏍囪瘑',
    description varchar(500)                       null comment '瀛楀吀鎻忚堪',
    created     datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    created_by  bigint                             null comment '鍒涘缓浜篒D',
    updated     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    updated_by  bigint                             null comment '鏇存柊浜篒D',
    version     bigint   default 0                 not null comment '涔愯閿佺増鏈彿',
    constraint uk_dict_type
        unique (dict_code)
)
    comment '瀛楀吀琛? collate = utf8mb4_unicode_ci;

create index idx_dict_type
    on ruan.sys_dict (dict_code);

create table ruan.sys_dict_data
(
    id         bigint auto_increment comment '瀛楀吀鏁版嵁ID'
        primary key,
    dict_code  varchar(100)                       not null comment '瀛楀吀鏍囪瘑',
    dict_label varchar(100)                       not null comment '瀛楀吀鏍囩',
    dict_value varchar(100)                       not null comment '瀛楀吀閿€?,
    parent_id  bigint   default 0                 null comment '涓婄骇ID锛?琛ㄧず椤剁骇',
    sort_order int      default 0                 not null comment '鏄剧ず椤哄簭',
    tag_color  varchar(100)                       null comment '鏍囩棰滆壊',
    remark     varchar(500)                       null comment '澶囨敞',
    created    datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    created_by bigint                             null comment '鍒涘缓浜篒D',
    updated    datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    updated_by bigint                             null comment '鏇存柊浜篒D',
    version    bigint   default 0                 not null comment '涔愯閿佺増鏈彿',
    constraint uk_dict_type_value
        unique (dict_code, dict_value)
)
    comment '瀛楀吀鏁版嵁琛? collate = utf8mb4_unicode_ci;

create index idx_dict_type
    on ruan.sys_dict_data (dict_code);

create index idx_parent_id
    on ruan.sys_dict_data (parent_id);

create index idx_sort_order
    on ruan.sys_dict_data (sort_order);

create table ruan.sys_login_log
(
    id         bigint auto_increment comment '涓婚敭'
        primary key,
    account_id bigint          null comment '璐﹀彿ID',
    login_name varchar(64)     not null comment '鐧诲綍璐﹀彿',
    login_ip   varchar(50)     null comment '鐧诲綍IP',
    login_time datetime        not null comment '鐧诲綍鏃堕棿',
    status     int             not null comment '鐧诲綍鐘舵€?,
    message    varchar(126)    null comment '鎻忚堪淇℃伅',
    user_agent varchar(500)    null comment '鐢ㄦ埛浠ｇ悊',
    created    datetime        not null comment '鍒涘缓鏃堕棿',
    created_by bigint          not null comment '鍒涘缓鑰?,
    updated    datetime        null comment '淇敼鏃堕棿',
    updated_by bigint          null comment '淇敼鑰?,
    version    bigint unsigned not null comment '涔愯閿?
)
    comment '鐧诲綍鏃ュ織琛?;

-- 等价于 V3__performance_indexes.sql：登录失败次数统计 / 按账户+时间检索
create index idx_login_log_account_time
    on ruan.sys_login_log (account_id, login_time);

create table ruan.sys_menu
(
    id              bigint auto_increment comment '鑿滃崟ID'
        primary key,
    menu_name       varchar(50)       not null comment '鑿滃崟鍚嶇О',
    menu_code       varchar(100)      null comment '鑿滃崟缂栫爜',
    parent_id       bigint  default 0 null comment '鐖惰彍鍗旾D:0琛ㄧず椤剁骇鑿滃崟',
    menu_type       tinyint default 1 null comment '鑿滃崟绫诲瀷锛?鐩綍锛?鑿滃崟锛?鎸夐挳',
    path            varchar(200)      null comment '璺敱璺緞',
    component       varchar(200)      null comment '缁勪欢璺緞',
    redirect        varchar(200)      null comment '閲嶅畾鍚戣矾寰?,
    icon            varchar(50)       null comment '鍥炬爣',
    title           varchar(50)       null comment '鑿滃崟鏍囬',
    is_hidden       tinyint default 0 null comment '鏄惁闅愯棌锛?闅愯棌锛?鏄剧ず',
    is_cache        tinyint default 1 null comment '鏄惁缂撳瓨锛?缂撳瓨锛?涓嶇紦瀛?,
    is_affix        tinyint default 0 null comment '鏄惁鍥哄畾锛?鍥哄畾锛?涓嶅浐瀹?,
    permission_code varchar(100)      null comment '鏉冮檺鏍囪瘑',
    sort_order      int     default 0 null comment '鏄剧ず椤哄簭',
    status          tinyint default 1 null comment '鐘舵€侊細1姝ｅ父锛?鍋滅敤',
    created         datetime          null comment '鍒涘缓鏃堕棿',
    created_by      bigint            null comment '鍒涘缓浜?,
    updated         datetime          null comment '鏇存柊鏃堕棿',
    updated_by      bigint            null comment '鏇存柊浜?,
    version         int     default 0 null comment '鐗堟湰鍙?,
    constraint menu_code
        unique (menu_code)
)
    comment '鑿滃崟琛?;

create index idx_menu_code
    on ruan.sys_menu (menu_code);

create index idx_parent_id
    on ruan.sys_menu (parent_id);

create index idx_permission_code
    on ruan.sys_menu (permission_code);

create table ruan.sys_permission
(
    id              bigint auto_increment comment '鏉冮檺ID'
        primary key,
    permission_name varchar(50)       not null comment '鏉冮檺鍚嶇О',
    permission_code varchar(100)      null comment '鏉冮檺缂栫爜',
    permission_type tinyint default 3 null comment '鏉冮檺绫诲瀷锛?鎺ュ彛鏉冮檺',
    resource_url    varchar(200)      null comment '璧勬簮URL',
    request_method  varchar(10)       null comment '璇锋眰鏂规硶锛欸ET,POST,PUT,DELETE绛?,
    description     varchar(200)      null comment '鏉冮檺鎻忚堪',
    sort_order      int     default 0 null comment '鏄剧ず椤哄簭',
    status          tinyint default 1 null comment '鐘舵€侊細1姝ｅ父锛?鍋滅敤',
    created         datetime          null comment '鍒涘缓鏃堕棿',
    created_by      bigint            null comment '鍒涘缓浜?,
    updated         datetime          null comment '鏇存柊鏃堕棿',
    updated_by      bigint            null comment '鏇存柊浜?,
    version         int     default 0 null comment '鐗堟湰鍙?,
    constraint permission_code
        unique (permission_code)
)
    comment '鏉冮檺琛?;

create index idx_permission_code
    on ruan.sys_permission (permission_code);

create index idx_resource_url
    on ruan.sys_permission (resource_url);

create table ruan.sys_position
(
    id             bigint auto_increment comment '鑱屼綅ID'
        primary key,
    position_name  varchar(50)       not null comment '鑱屼綅鍚嶇О',
    position_code  varchar(50)       null comment '鑱屼綅缂栫爜',
    position_level int     default 1 null comment '鑱屼綅绾у埆锛屾暟瀛楄秺澶х骇鍒秺楂?,
    description    varchar(200)      null comment '鑱屼綅鎻忚堪',
    status         tinyint default 1 null comment '鐘舵€侊細1姝ｅ父锛?鍋滅敤',
    sort_order     int     default 0 null comment '鏄剧ず椤哄簭',
    created        datetime          null comment '鍒涘缓鏃堕棿',
    created_by     bigint            null comment '鍒涘缓浜?,
    updated        datetime          null comment '鏇存柊鏃堕棿',
    updated_by     bigint            null comment '鏇存柊浜?,
    version        int     default 0 null comment '鐗堟湰鍙?,
    constraint position_code
        unique (position_code)
)
    comment '鑱屼綅琛?;

create index idx_position_code
    on ruan.sys_position (position_code);

create table ruan.sys_role
(
    id          bigint auto_increment comment '瑙掕壊ID'
        primary key,
    role_name   varchar(50)       not null comment '瑙掕壊鍚嶇О',
    role_code   varchar(50)       null comment '瑙掕壊缂栫爜',
    description varchar(200)      null comment '瑙掕壊鎻忚堪',
    data_scope  tinyint default 1 null comment '鏁版嵁鏉冮檺鑼冨洿锛?鍏ㄩ儴锛?鏈儴闂ㄥ強涓嬬骇锛?鏈儴闂紝4浠呮湰浜?,
    status      tinyint default 1 null comment '鐘舵€侊細1姝ｅ父锛?鍋滅敤',
    sort_order  int     default 0 null comment '鏄剧ず椤哄簭',
    created     datetime          null comment '鍒涘缓鏃堕棿',
    created_by  bigint            null comment '鍒涘缓浜?,
    updated     datetime          null comment '鏇存柊鏃堕棿',
    updated_by  bigint            null comment '鏇存柊浜?,
    version     int     default 0 null comment '鐗堟湰鍙?,
    constraint role_code
        unique (role_code)
)
    comment '瑙掕壊琛?;

create table ruan.sys_account_role
(
    id         bigint auto_increment comment 'ID'
        primary key,
    account_id bigint        not null comment '璐︽埛ID',
    role_id    bigint        not null comment '瑙掕壊ID',
    created    datetime      null comment '鍒涘缓鏃堕棿',
    created_by bigint        null comment '鍒涘缓浜?,
    updated    datetime      null comment '鏇存柊鏃堕棿',
    updated_by bigint        null comment '鏇存柊浜?,
    version    int default 0 null comment '鐗堟湰鍙?,
    constraint uk_account_role
        unique (account_id, role_id),
    constraint sys_account_role_ibfk_1
        foreign key (account_id) references ruan.sys_account (id)
            on delete cascade,
    constraint sys_account_role_ibfk_2
        foreign key (role_id) references ruan.sys_role (id)
            on delete cascade
)
    comment '璐︽埛瑙掕壊鍏宠仈琛?;

create index role_id
    on ruan.sys_account_role (role_id);

create index idx_role_code
    on ruan.sys_role (role_code);

create table ruan.sys_role_menu
(
    id         bigint auto_increment comment 'ID'
        primary key,
    role_id    bigint        not null comment '瑙掕壊ID',
    menu_id    bigint        not null comment '鑿滃崟ID',
    created    datetime      null comment '鍒涘缓鏃堕棿',
    created_by bigint        null comment '鍒涘缓浜?,
    updated    datetime      null comment '鏇存柊鏃堕棿',
    updated_by bigint        null comment '鏇存柊浜?,
    version    int default 0 null comment '鐗堟湰鍙?,
    constraint uk_role_menu
        unique (role_id, menu_id),
    constraint sys_role_menu_ibfk_1
        foreign key (role_id) references ruan.sys_role (id)
            on delete cascade,
    constraint sys_role_menu_ibfk_2
        foreign key (menu_id) references ruan.sys_menu (id)
            on delete cascade
)
    comment '瑙掕壊鑿滃崟鍏宠仈琛?;

create index menu_id
    on ruan.sys_role_menu (menu_id);

create table ruan.sys_role_permission
(
    id            bigint auto_increment comment 'ID'
        primary key,
    role_id       bigint        not null comment '瑙掕壊ID',
    permission_id bigint        not null comment '鏉冮檺ID',
    created       datetime      null comment '鍒涘缓鏃堕棿',
    created_by    bigint        null comment '鍒涘缓浜?,
    updated       datetime      null comment '鏇存柊鏃堕棿',
    updated_by    bigint        null comment '鏇存柊浜?,
    version       int default 0 null comment '鐗堟湰鍙?,
    constraint uk_role_permission
        unique (role_id, permission_id),
    constraint sys_role_permission_ibfk_1
        foreign key (role_id) references ruan.sys_role (id)
            on delete cascade,
    constraint sys_role_permission_ibfk_2
        foreign key (permission_id) references ruan.sys_permission (id)
            on delete cascade
)
    comment '瑙掕壊鏉冮檺鍏宠仈琛?;

create index permission_id
    on ruan.sys_role_permission (permission_id);

INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (23, 'rzh0001', '78dd9df3e24e7f33a83cd1eb7315e5401efe173790f84567f464ac9ead44cffb', 1, 'aruan', null,
        'rzh0001@qq.com', null, null, 1, null, null, null, '2025-11-19 11:51:46', '2025-11-19 11:51:16', 1,
        '2025-11-20 17:54:01', 1, 7, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (24, 'rzh00011', null, 1, 'aruan', null, 'rzh00011@qq.com', null, null, 0, null,
        'owOysDj6R4gX0yARQX5kqqx4380zuXaWYKVxMt85DUpXOSLLTXDtFf1PwxkDHMJS', '2025-11-27 15:41:57', null,
        '2025-11-26 15:41:56', 0, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (25, 'admin', '123456', 1, '?????', null, 'admin@ruanzh.com', null, null, 0, null,
        'zUyD4ROWI3QhGyEKRdCpX6d5hgi03bZzffl69SeqZKVxGBPh4TxOtqzH4qHLpSj9', '2025-12-18 07:59:05', null,
        '2025-12-17 07:59:05', -1, null, null, 0, null, null, null, null);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (26, 'admin2', '123456', 1, '?????2', null, 'admin2@ruanzh.com', null, null, 0, null,
        'AzXrJ0VhdXPKr0QDLPxtScjnYTfU4Hy7607lFVyWYKW0JNTqmZrtmG7yiiyzlvLK', '2025-12-18 08:00:20', null,
        '2025-12-17 08:00:20', -1, null, null, 0, null, null, null, null);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (28, 'newuser', '123456', 1, '???', null, 'newuser@ruanzh.com', null, null, 0, null,
        'bEZCuRxbtbidvvcvX7uGUIA93vwnMU7I8XCnUrPUDHvjDOMYpIBH5qycCmz9zXLk', '2025-12-18 08:09:48', null,
        '2025-12-17 08:09:48', -1, null, null, 0, null, null, null, null);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (30, 'ruanzh11', '123456', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:29:21', 23, null, null,
        0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (31, 'ruanzh', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 1, '', '', '', '', 1, 1, '',
        null, null, null, '2025-12-18 17:30:52', 23, '2025-12-21 20:46:06', 31, 1, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (33, '234234', '2342341', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:35:01', 23, null, null,
        0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (37, '123124', '12314444', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:42:03', 23, null, null,
        0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (38, 'ruanzhqweqwe', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 2, '', '', '', '', 1, 1,
        '', null, null, null, '2025-12-19 03:24:28', 31, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (39, 'ruanzhqweqwewqss', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 2, '', '', '', '',
        1, 1, '', null, null, null, '2025-12-19 03:24:38', 31, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope,
                              status, remark, activation_token, activation_expired, activation_date, created,
                              created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader)
VALUES (40, 'ruanzhxxxx', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 2, '', '', '', '', 1, 1,
        '', null, null, null, '2025-12-19 03:24:45', 31, null, null, 0, null, null, null, 0);

INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (19, '鏈儴', 0, 'DEPT001', 1, '', 0, '', '', 1, 0, '2026-01-28 22:37:14', 31, '2026-01-28 22:37:14', null, 0);
INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (20, '鎶€鏈儴', 19, 'DEPT001001', 2, '19,', 0, '', '', 1, 0, '2026-01-28 22:37:22', 31, '2026-01-28 22:37:22',
        null, 0);
INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (21, '浜轰簨閮?, 19, 'DEPT001002', 2, '19,', 0, '', '', 1, 0, '2026-01-28 22:37:31', 31, '2026-01-28 22:37:31',
        null, 0);
INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (22, '娴锋钵', 0, 'DEPT002', 1, '', 0, '', '', 1, 0, '2026-01-28 22:37:46', 31, '2026-01-28 22:37:46', null, 0);

INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (12, '璐︽埛绫诲瀷', 'sys_account_type', '', '2025-12-27 01:05:23', 31, '2025-12-27 01:05:23', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (13, '璐︽埛鐘舵€?, 'sys_account_status', '', '2025-12-27 01:08:18', 31, '2025-12-27 01:08:18', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (14, '璐︽埛鏁版嵁鏉冮檺', 'sys_account_data_scope', '', '2025-12-27 01:08:47', 31, '2025-12-27 01:08:47', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (15, '绯荤粺妯″潡', 'system_module', '', '2025-12-29 15:58:54', 31, '2025-12-29 15:59:20', 31, 1);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (16, '鏄惁', 'YES_NO', '', '2026-01-02 23:34:31', 31, '2026-01-02 23:34:31', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (17, '鑿滃崟绫诲瀷', 'sys_menu_menu_type', 'sys_menu琛╩enu_type瀛楁鐨勬暟鎹瓧鍏?, '2026-01-23 02:02:36', 31,
        '2026-01-23 02:02:36', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (18, '璐︽埛绫诲瀷', 'sys_account_account_type', 'sys_account琛╝ccount_type瀛楁鐨勬暟鎹瓧鍏?, '2026-01-29 08:57:49',
        31, '2026-01-29 08:57:49', null, 0);

INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (66, 'sys_account_type', '绠＄悊鍛?, '1', 0, 1, '', '', '2025-12-27 01:06:22', 31, '2025-12-27 01:14:51', 31, 1);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (67, 'sys_account_type', '鏅€氳处鎴?, '2', 0, 2, '', '', '2025-12-27 01:06:57', 31, '2025-12-27 01:14:58', 31, 1);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (68, 'sys_account_status', '姝ｅ父', '1', 0, 1, '', '', '2025-12-27 01:09:27', 31, '2025-12-27 01:09:27', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (69, 'sys_account_status', '鍐荤粨', '-1', 0, 2, '', '', '2025-12-27 01:09:45', 31, '2025-12-27 01:09:45', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (70, 'sys_account_data_scope', '鍏ㄩ儴鏁版嵁', '1', 0, 1, '', '', '2025-12-27 01:12:16', 31, '2025-12-27 01:12:16',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (71, 'sys_account_data_scope', '閮ㄩ棬鏁版嵁', '2', 0, 2, '', '', '2025-12-27 01:12:32', 31, '2025-12-27 01:12:32',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (72, 'sys_account_data_scope', '涓汉鏁版嵁', '3', 0, 3, '', '', '2025-12-27 01:12:47', 31, '2025-12-27 01:12:47',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (73, 'sys_account_data_scope', '鑷畾涔夋暟鎹?, '4', 0, 4, '', '', '2025-12-27 01:13:05', 31, '2025-12-27 01:13:05',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (74, 'system_module', '绯荤粺妯″潡', 'system', 0, 1, '', '', '2025-12-29 16:01:30', 31, '2025-12-29 16:01:30', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (75, 'system_module', '浠诲姟妯″潡', 'job', 0, 2, '', '', '2025-12-29 16:03:26', 31, '2025-12-29 16:03:26', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (77, 'system_module', '娑堟伅妯″潡', 'message', 0, 4, '', '', '2025-12-29 16:06:33', 31, '2025-12-29 16:06:33',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (78, 'YES_NO', '鍚?, '0', 0, 1, '', '', '2026-01-02 23:34:57', 31, '2026-01-02 23:34:57', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (79, 'YES_NO', '鏄?, '1', 0, 1, '', '', '2026-01-02 23:35:09', 31, '2026-01-02 23:35:09', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (80, 'sys_menu_menu_type', '鐩綍', '1', 0, 1, '', '', '2026-01-24 10:39:33', 31, '2026-01-24 10:39:33', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (81, 'sys_menu_menu_type', '鑿滃崟', '2', 0, 2, '', '', '2026-01-24 10:39:52', 31, '2026-01-24 10:39:52', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (82, 'sys_menu_menu_type', '鎸夐挳', '3', 0, 3, '', '', '2026-01-24 10:40:05', 31, '2026-01-24 10:40:05', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (83, 'sys_account_account_type', '绠＄悊鍛?, '1', 0, 1, '', '', '2026-01-29 08:59:10', 31, '2026-01-29 08:59:37',
        31, 1);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (84, 'sys_account_account_type', '鏅€氳处鎴?, '2', 0, 2, '', '', '2026-01-29 08:59:29', 31, '2026-01-29 08:59:29',
        null, 0);

INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (1, '棣栭〉', 'dashboard', 0, 2, '/dashboard', '/dashboard/page', null, 'Home', '棣栭〉', 0, 1, 1, 'dashboard:view',
        1, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (2, '绯荤粺绠＄悊', 'system', 0, 1, '/system', null, '/system/account', 'Shield', '绯荤粺绠＄悊', 0, 1, 0, 'system:view',
        2, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (11, '璐︽埛绠＄悊', 'system:account', 2, 2, '/system/account', '/system/account/page', null, 'Users', '璐︽埛绠＄悊', 0,
        1, 0, 'system:account:view', 1, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (12, '瑙掕壊绠＄悊', 'system:role', 2, 2, '/system/role', '/system/role/page', null, 'Shield', '瑙掕壊绠＄悊', 0, 1, 0,
        'system:role:view', 2, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (13, '閮ㄩ棬绠＄悊', 'system:dept', 2, 2, '/system/departments', '/system/departments/page', null, 'Building',
        '閮ㄩ棬绠＄悊', 0, 1, 0, 'system:dept:view', 3, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (16, '瀛楀吀绠＄悊', 'system:dict', 2, 2, '/system/dict', '/system/dict/page', null, 'Database', '瀛楀吀绠＄悊', 0, 1, 0,
        'system:dict:view', 6, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (17, '瀛楀吀鏁版嵁', 'system:dictData', 2, 2, '/system/dictData', '/system/dictData/page', null, 'Database',
        '瀛楀吀鏁版嵁', 0, 1, 0, 'system:dictData:view', 7, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (18, '绯荤粺閰嶇疆', 'system:config', 2, 2, '/system/config', '/system/config/page', null, 'Cog', '绯荤粺閰嶇疆', 0, 1,
        0, 'system:config:view', 8, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (111, '鏂板璐︽埛', 'system:account:create', 11, 3, null, null, null, null, null, 1, 0, 0, 'system:account:create',
        1, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (112, '缂栬緫璐︽埛', 'system:account:update', 11, 3, null, null, null, null, null, 1, 0, 0, 'system:account:update',
        2, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (113, '鍒犻櫎璐︽埛', 'system:account:delete', 11, 3, null, null, null, null, null, 1, 0, 0, 'system:account:delete',
        3, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (121, '鏂板瑙掕壊', 'system:role:create', 12, 3, null, null, null, null, null, 1, 0, 0, 'system:role:create', 1, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (122, '缂栬緫瑙掕壊', 'system:role:update', 12, 3, null, null, null, null, null, 1, 0, 0, 'system:role:update', 2, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (123, '鍒犻櫎瑙掕壊', 'system:role:delete', 12, 3, null, null, null, null, null, 1, 0, 0, 'system:role:delete', 3, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (141, '鏂板鑿滃崟', 'system:menu:create', 14, 3, null, null, null, null, null, 1, 0, 0, 'system:menu:create', 1, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (142, '缂栬緫鑿滃崟', 'system:menu:update', 14, 3, null, null, null, null, null, 1, 0, 0, 'system:menu:update', 2, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (143, '鍒犻櫎鑿滃崟', 'system:menu:delete', 14, 3, null, null, null, null, null, 1, 0, 0, 'system:menu:delete', 3, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (147, '鑿滃崟绠＄悊', 'system:sys_menu', 2, 2, '/system/sysMenu', '/system/sysMenu/page', null, 'Table', '鑿滃崟绠＄悊',
        0, null, null, 'system:sys_menu:view', 100, 1, '2026-01-19 13:44:34', 31, '2026-01-19 13:44:34', null, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (149, '閮ㄩ棬绠＄悊', 'system:sys_dept', 2, 2, '/system/sysDept', '/system/sysDept/page', null, 'Folder', null, 0,
        null, null, 'system:sys_dept:view', 100, 1, '2026-01-28 13:41:34', 31, '2026-01-28 13:41:34', null, 0);

-- ============================================================================
-- 权限种子：三段式权限码（共 96 个 = system 60 + 关联 16 + job 12 + file 8）
-- 本文件为旧版 bigint 自增主键结构（ruan. 前缀）；permission_code UNIQUE，INSERT IGNORE 幂等。
-- ============================================================================

-- 角色种子（按 role_code 幂等，auto_increment 主键，避免与既有 id 冲突）
INSERT IGNORE INTO ruan.sys_role (role_name, role_code, description, data_scope, status, sort_order)
VALUES ('超级管理员', 'admin', '系统超级管理员，拥有所有权限', 1, 1, 0),
       ('普通用户', 'user', '普通用户，拥有基本访问权限', 2, 1, 1);

INSERT IGNORE INTO ruan.sys_permission (permission_name, permission_code, permission_type, description, sort_order, status)
VALUES ('账户-创建', 'system:account:create', 3, '账户-创建接口权限', 1, 1),
       ('账户-更新', 'system:account:update', 3, '账户-更新接口权限', 2, 1),
       ('账户-删除', 'system:account:delete', 3, '账户-删除接口权限', 3, 1),
       ('账户-查看', 'system:account:view', 3, '账户-查看接口权限', 4, 1),
       ('账户-导出', 'system:account:export', 3, '账户-导出接口权限', 5, 1),
       ('账户-统计', 'system:account:count', 3, '账户-统计接口权限', 6, 1),
       ('角色-创建', 'system:role:create', 3, '角色-创建接口权限', 7, 1),
       ('角色-更新', 'system:role:update', 3, '角色-更新接口权限', 8, 1),
       ('角色-删除', 'system:role:delete', 3, '角色-删除接口权限', 9, 1),
       ('角色-查看', 'system:role:view', 3, '角色-查看接口权限', 10, 1),
       ('角色-导出', 'system:role:export', 3, '角色-导出接口权限', 11, 1),
       ('角色-统计', 'system:role:count', 3, '角色-统计接口权限', 12, 1),
       ('部门-创建', 'system:dept:create', 3, '部门-创建接口权限', 13, 1),
       ('部门-更新', 'system:dept:update', 3, '部门-更新接口权限', 14, 1),
       ('部门-删除', 'system:dept:delete', 3, '部门-删除接口权限', 15, 1),
       ('部门-查看', 'system:dept:view', 3, '部门-查看接口权限', 16, 1),
       ('部门-导出', 'system:dept:export', 3, '部门-导出接口权限', 17, 1),
       ('部门-统计', 'system:dept:count', 3, '部门-统计接口权限', 18, 1),
       ('菜单-创建', 'system:menu:create', 3, '菜单-创建接口权限', 19, 1),
       ('菜单-更新', 'system:menu:update', 3, '菜单-更新接口权限', 20, 1),
       ('菜单-删除', 'system:menu:delete', 3, '菜单-删除接口权限', 21, 1),
       ('菜单-查看', 'system:menu:view', 3, '菜单-查看接口权限', 22, 1),
       ('菜单-导出', 'system:menu:export', 3, '菜单-导出接口权限', 23, 1),
       ('菜单-统计', 'system:menu:count', 3, '菜单-统计接口权限', 24, 1),
       ('字典-创建', 'system:dict:create', 3, '字典-创建接口权限', 25, 1),
       ('字典-更新', 'system:dict:update', 3, '字典-更新接口权限', 26, 1),
       ('字典-删除', 'system:dict:delete', 3, '字典-删除接口权限', 27, 1),
       ('字典-查看', 'system:dict:view', 3, '字典-查看接口权限', 28, 1),
       ('字典-导出', 'system:dict:export', 3, '字典-导出接口权限', 29, 1),
       ('字典-统计', 'system:dict:count', 3, '字典-统计接口权限', 30, 1),
       ('字典数据-创建', 'system:dictData:create', 3, '字典数据-创建接口权限', 31, 1),
       ('字典数据-更新', 'system:dictData:update', 3, '字典数据-更新接口权限', 32, 1),
       ('字典数据-删除', 'system:dictData:delete', 3, '字典数据-删除接口权限', 33, 1),
       ('字典数据-查看', 'system:dictData:view', 3, '字典数据-查看接口权限', 34, 1),
       ('字典数据-导出', 'system:dictData:export', 3, '字典数据-导出接口权限', 35, 1),
       ('字典数据-统计', 'system:dictData:count', 3, '字典数据-统计接口权限', 36, 1),
       ('系统配置-创建', 'system:config:create', 3, '系统配置-创建接口权限', 37, 1),
       ('系统配置-更新', 'system:config:update', 3, '系统配置-更新接口权限', 38, 1),
       ('系统配置-删除', 'system:config:delete', 3, '系统配置-删除接口权限', 39, 1),
       ('系统配置-查看', 'system:config:view', 3, '系统配置-查看接口权限', 40, 1),
       ('系统配置-导出', 'system:config:export', 3, '系统配置-导出接口权限', 41, 1),
       ('系统配置-统计', 'system:config:count', 3, '系统配置-统计接口权限', 42, 1),
       ('职位-创建', 'system:position:create', 3, '职位-创建接口权限', 43, 1),
       ('职位-更新', 'system:position:update', 3, '职位-更新接口权限', 44, 1),
       ('职位-删除', 'system:position:delete', 3, '职位-删除接口权限', 45, 1),
       ('职位-查看', 'system:position:view', 3, '职位-查看接口权限', 46, 1),
       ('职位-导出', 'system:position:export', 3, '职位-导出接口权限', 47, 1),
       ('职位-统计', 'system:position:count', 3, '职位-统计接口权限', 48, 1),
       ('权限-创建', 'system:permission:create', 3, '权限-创建接口权限', 49, 1),
       ('权限-更新', 'system:permission:update', 3, '权限-更新接口权限', 50, 1),
       ('权限-删除', 'system:permission:delete', 3, '权限-删除接口权限', 51, 1),
       ('权限-查看', 'system:permission:view', 3, '权限-查看接口权限', 52, 1),
       ('权限-导出', 'system:permission:export', 3, '权限-导出接口权限', 53, 1),
       ('权限-统计', 'system:permission:count', 3, '权限-统计接口权限', 54, 1),
       ('登录日志-创建', 'system:loginLog:create', 3, '登录日志-创建接口权限', 55, 1),
       ('登录日志-更新', 'system:loginLog:update', 3, '登录日志-更新接口权限', 56, 1),
       ('登录日志-删除', 'system:loginLog:delete', 3, '登录日志-删除接口权限', 57, 1),
       ('登录日志-查看', 'system:loginLog:view', 3, '登录日志-查看接口权限', 58, 1),
       ('登录日志-导出', 'system:loginLog:export', 3, '登录日志-导出接口权限', 59, 1),
       ('登录日志-统计', 'system:loginLog:count', 3, '登录日志-统计接口权限', 60, 1),
       ('角色权限关联-创建', 'system:rolePermission:create', 3, '角色权限关联-创建接口权限', 61, 1),
       ('角色权限关联-更新', 'system:rolePermission:update', 3, '角色权限关联-更新接口权限', 62, 1),
       ('角色权限关联-删除', 'system:rolePermission:delete', 3, '角色权限关联-删除接口权限', 63, 1),
       ('角色权限关联-查看', 'system:rolePermission:view', 3, '角色权限关联-查看接口权限', 64, 1),
       ('角色菜单关联-创建', 'system:roleMenu:create', 3, '角色菜单关联-创建接口权限', 65, 1),
       ('角色菜单关联-更新', 'system:roleMenu:update', 3, '角色菜单关联-更新接口权限', 66, 1),
       ('角色菜单关联-删除', 'system:roleMenu:delete', 3, '角色菜单关联-删除接口权限', 67, 1),
       ('角色菜单关联-查看', 'system:roleMenu:view', 3, '角色菜单关联-查看接口权限', 68, 1),
       ('账户角色关联-创建', 'system:accountRole:create', 3, '账户角色关联-创建接口权限', 69, 1),
       ('账户角色关联-更新', 'system:accountRole:update', 3, '账户角色关联-更新接口权限', 70, 1),
       ('账户角色关联-删除', 'system:accountRole:delete', 3, '账户角色关联-删除接口权限', 71, 1),
       ('账户角色关联-查看', 'system:accountRole:view', 3, '账户角色关联-查看接口权限', 72, 1),
       ('数据权限-创建', 'system:dataPermission:create', 3, '数据权限-创建接口权限', 73, 1),
       ('数据权限-更新', 'system:dataPermission:update', 3, '数据权限-更新接口权限', 74, 1),
       ('数据权限-删除', 'system:dataPermission:delete', 3, '数据权限-删除接口权限', 75, 1),
       ('数据权限-查看', 'system:dataPermission:view', 3, '数据权限-查看接口权限', 76, 1),
       ('任务信息-创建', 'job:jobInfo:create', 3, '任务信息-创建接口权限', 77, 1),
       ('任务信息-更新', 'job:jobInfo:update', 3, '任务信息-更新接口权限', 78, 1),
       ('任务信息-删除', 'job:jobInfo:delete', 3, '任务信息-删除接口权限', 79, 1),
       ('任务信息-查看', 'job:jobInfo:view', 3, '任务信息-查看接口权限', 80, 1),
       ('任务信息-导出', 'job:jobInfo:export', 3, '任务信息-导出接口权限', 81, 1),
       ('任务信息-统计', 'job:jobInfo:count', 3, '任务信息-统计接口权限', 82, 1),
       ('任务日志-创建', 'job:jobLog:create', 3, '任务日志-创建接口权限', 83, 1),
       ('任务日志-更新', 'job:jobLog:update', 3, '任务日志-更新接口权限', 84, 1),
       ('任务日志-删除', 'job:jobLog:delete', 3, '任务日志-删除接口权限', 85, 1),
       ('任务日志-查看', 'job:jobLog:view', 3, '任务日志-查看接口权限', 86, 1),
       ('任务日志-导出', 'job:jobLog:export', 3, '任务日志-导出接口权限', 87, 1),
       ('任务日志-统计', 'job:jobLog:count', 3, '任务日志-统计接口权限', 88, 1),
       ('我的文件-创建', 'file:my:create', 3, '我的文件-创建接口权限', 89, 1),
       ('我的文件-更新', 'file:my:update', 3, '我的文件-更新接口权限', 90, 1),
       ('我的文件-删除', 'file:my:delete', 3, '我的文件-删除接口权限', 91, 1),
       ('我的文件-查看', 'file:my:view', 3, '我的文件-查看接口权限', 92, 1),
       ('文件配置-创建', 'file:config:create', 3, '文件配置-创建接口权限', 93, 1),
       ('文件配置-更新', 'file:config:update', 3, '文件配置-更新接口权限', 94, 1),
       ('文件配置-删除', 'file:config:delete', 3, '文件配置-删除接口权限', 95, 1),
       ('文件配置-查看', 'file:config:view', 3, '文件配置-查看接口权限', 96, 1);

-- 超级管理员（role_code = admin）授予全部 96 个权限码
INSERT IGNORE INTO ruan.sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM ruan.sys_role r
JOIN ruan.sys_permission p ON p.permission_code IN (
    'system:account:create',
    'system:account:update',
    'system:account:delete',
    'system:account:view',
    'system:account:export',
    'system:account:count',
    'system:role:create',
    'system:role:update',
    'system:role:delete',
    'system:role:view',
    'system:role:export',
    'system:role:count',
    'system:dept:create',
    'system:dept:update',
    'system:dept:delete',
    'system:dept:view',
    'system:dept:export',
    'system:dept:count',
    'system:menu:create',
    'system:menu:update',
    'system:menu:delete',
    'system:menu:view',
    'system:menu:export',
    'system:menu:count',
    'system:dict:create',
    'system:dict:update',
    'system:dict:delete',
    'system:dict:view',
    'system:dict:export',
    'system:dict:count',
    'system:dictData:create',
    'system:dictData:update',
    'system:dictData:delete',
    'system:dictData:view',
    'system:dictData:export',
    'system:dictData:count',
    'system:config:create',
    'system:config:update',
    'system:config:delete',
    'system:config:view',
    'system:config:export',
    'system:config:count',
    'system:position:create',
    'system:position:update',
    'system:position:delete',
    'system:position:view',
    'system:position:export',
    'system:position:count',
    'system:permission:create',
    'system:permission:update',
    'system:permission:delete',
    'system:permission:view',
    'system:permission:export',
    'system:permission:count',
    'system:loginLog:create',
    'system:loginLog:update',
    'system:loginLog:delete',
    'system:loginLog:view',
    'system:loginLog:export',
    'system:loginLog:count',
    'system:rolePermission:create',
    'system:rolePermission:update',
    'system:rolePermission:delete',
    'system:rolePermission:view',
    'system:roleMenu:create',
    'system:roleMenu:update',
    'system:roleMenu:delete',
    'system:roleMenu:view',
    'system:accountRole:create',
    'system:accountRole:update',
    'system:accountRole:delete',
    'system:accountRole:view',
    'system:dataPermission:create',
    'system:dataPermission:update',
    'system:dataPermission:delete',
    'system:dataPermission:view',
    'job:jobInfo:create',
    'job:jobInfo:update',
    'job:jobInfo:delete',
    'job:jobInfo:view',
    'job:jobInfo:export',
    'job:jobInfo:count',
    'job:jobLog:create',
    'job:jobLog:update',
    'job:jobLog:delete',
    'job:jobLog:view',
    'job:jobLog:export',
    'job:jobLog:count',
    'file:my:create',
    'file:my:update',
    'file:my:delete',
    'file:my:view',
    'file:config:create',
    'file:config:update',
    'file:config:delete',
    'file:config:view'
)
WHERE r.role_code = 'admin';

-- 普通用户（role_code = user）授予全部 18 个 :view 只读权限码
INSERT IGNORE INTO ruan.sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM ruan.sys_role r
JOIN ruan.sys_permission p ON p.permission_code IN (
    'system:account:view',
    'system:role:view',
    'system:dept:view',
    'system:menu:view',
    'system:dict:view',
    'system:dictData:view',
    'system:config:view',
    'system:position:view',
    'system:permission:view',
    'system:loginLog:view',
    'system:rolePermission:view',
    'system:roleMenu:view',
    'system:accountRole:view',
    'system:dataPermission:view',
    'job:jobInfo:view',
    'job:jobLog:view',
    'file:my:view',
    'file:config:view'
)
WHERE r.role_code = 'user';

-- ============================================================================
-- 方案B：账户多部门 + 会话级数据权限（与 Flyway V4 语义一致）
-- 注：本脚本为 bigint 主键的历史初始化脚本，ID 类型与原表保持一致。
-- ============================================================================

alter table ruan.sys_position
    add column dept_id bigint null comment '职位归属部门ID' after position_level,
    add column data_scope tinyint null comment '职位携带的数据权限范围：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=不指定' after dept_id;

create index idx_position_dept
    on ruan.sys_position (dept_id);

create table ruan.sys_account_dept
(
    id          bigint auto_increment comment '主键'
        primary key,
    account_id  bigint  not null comment '账户ID',
    dept_id     bigint  not null comment '部门ID',
    position_id bigint  null comment '在该部门担任的职位ID',
    data_scope  tinyint null comment '该部门数据权限覆盖：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=继承角色/职位',
    is_primary  tinyint default 0 null comment '是否主部门：1是，0否（登录默认选中）',
    status      tinyint default 1 null comment '状态：1正常，0停用',
    created     datetime null comment '创建时间',
    created_by  bigint  null comment '创建人ID',
    updated     datetime null comment '更新时间',
    updated_by  bigint  null comment '更新人ID',
    version     int     default 0 null comment '乐观锁',
    constraint uk_account_dept
        unique (account_id, dept_id),
    constraint fk_ad_account
        foreign key (account_id) references ruan.sys_account (id) on delete cascade,
    constraint fk_ad_dept
        foreign key (dept_id) references ruan.sys_dept (id),
    constraint fk_ad_position
        foreign key (position_id) references ruan.sys_position (id)
)
    comment '账户-部门关联表（多部门数据权限）';

-- 不建 idx_ad_account：uk_account_dept(account_id, dept_id) 的最左前缀已覆盖 account_id 查询。
create index idx_ad_dept
    on ruan.sys_account_dept (dept_id);

-- 存量回填（与 V4 精确一致）：只迁移显式配置过的 2~5 档；DEFAULT 1(ALL)/NULL 落成 NULL 走继承，
-- 避免权限放大。旧列 dept_id / position_id 可能指向已删除的部门或职位（遗留脏数据），
-- 必须用 EXISTS 跳过悬空引用，否则违反外键约束导致整个脚本失败。
insert into ruan.sys_account_dept
    (account_id, dept_id, position_id, data_scope, is_primary, status)
select a.id, a.dept_id, a.position_id,
       case when a.data_scope between 2 and 5 then a.data_scope else null end, 1, 1
from ruan.sys_account a
where a.dept_id is not null
  and exists (select 1 from ruan.sys_dept d where d.id = a.dept_id)
  and (a.position_id is null or exists (select 1 from ruan.sys_position p where p.id = a.position_id));
