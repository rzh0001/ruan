
create table ruan.dev_table_config
(
    id              bigint auto_increment comment '涓婚敭ID'
        primary key,
    table_name      varchar(100)                       not null comment '琛ㄥ悕',
    table_comment   varchar(500)                       null comment '琛ㄦ敞閲?,
    module_name     varchar(50)                        not null comment '妯″潡鍚嶇О',
    package_name    varchar(200)                       not null comment '鍖呭悕',
    class_name      varchar(100)                       not null comment '绫诲悕',
    function_name   varchar(100)                       not null comment '鍔熻兘鍚嶇О',
    is_tree         tinyint  default 0                 null comment '鏄惁鏍戝舰缁撴瀯锛?-鍚?1-鏄?,
    tree_node_field varchar(100)                       null comment '鏍戣妭鐐瑰瓧娈靛悕',
    tree_name_field varchar(100)                       null comment '鏍戣妭鐐瑰悕绉板瓧娈?,
    tree_code_field varchar(100)                       null comment '鏍戣妭鐐圭紪鐮佸瓧娈?,
    created         datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    created_by      bigint                             null comment '鍒涘缓浜篒D',
    updated         datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    updated_by      bigint                             null comment '鏇存柊浜篒D',
    version         bigint   default 0                 not null comment '涔愯閿佺増鏈彿',
    constraint uk_table_name
        unique (table_name)
)
    comment '寮€鍙戝伐鍏疯〃閰嶇疆琛? collate = utf8mb4_unicode_ci;

create table ruan.dev_column_config
(
    id                 bigint auto_increment comment '涓婚敭ID'
        primary key,
    config_id          bigint                                not null comment '閰嶇疆ID',
    column_name        varchar(100)                          not null comment '鏁版嵁搴撳瓧娈靛悕',
    column_type        varchar(100)                          not null comment '鏁版嵁搴撳瓧娈电被鍨?,
    column_length      int                                   null comment '瀛楁闀垮害',
    is_nullable        tinyint                               not null comment '鏄惁鍙负绌猴細0-鍚?1-鏄?,
    column_default     varchar(50)                           null comment '榛樿鍊?,
    column_comment     varchar(100)                          null comment '瀛楁娉ㄩ噴',
    is_primary_key     tinyint     default 0                 null comment '鏄惁涓婚敭锛?-鍚?1-鏄?,
    java_field_name    varchar(100)                          not null comment 'Java瀛楁鍚?,
    java_type          varchar(100)                          not null comment 'Java绫诲瀷',
    field_label        varchar(100)                          not null comment '瀛楁鏄剧ず鍚嶇О',
    field_description  varchar(100)                          null comment '瀛楁鎻忚堪',
    sort_order         int         default 0                 null comment '鎺掑簭',
    form_type          varchar(50) default 'input'           null comment '琛ㄥ崟绫诲瀷锛歩nput,select,textarea,date,datetime,number,switch,radio,checkbox',
    is_default_show    tinyint     default 1                 null comment '榛樿鏄剧ず閰嶇疆锛?-鍚?1-鏄?,
    is_editable        tinyint     default 1                 null comment '鏄惁鍙紪杈戯細0-涓嶅彲缂栬緫锛堝垱寤烘椂涓嶆樉绀猴紝鏌ョ湅鏃舵樉绀猴紝缂栬緫鏃朵笉鍙紪杈戯級 1-鍙紪杈?,
    is_required        tinyint     default 0                 null comment '鏄惁蹇呭～锛?-鍚?1-鏄?,
    is_readonly        tinyint     default 0                 null comment '鏄惁鍙锛?-鍚?1-鏄?,
    is_ignored         tinyint     default 0                 null comment '鏄惁蹇界暐锛?-鍚?1-鏄紙鐢ㄤ簬@JsonIgnore锛?,
    min_length         int                                   null comment '鏈€灏忛暱搴?,
    max_length         int                                   null comment '鏈€澶ч暱搴?,
    min_value          decimal(10, 2)                        null comment '鏈€灏忓€?,
    max_value          decimal(10, 2)                        null comment '鏈€澶у€?,
    regex_pattern      varchar(500)                          null comment '姝ｅ垯琛ㄨ揪寮?,
    validation_message varchar(200)                          null comment '楠岃瘉澶辫触娑堟伅',
    is_query_field     tinyint     default 0                 null comment '鏄惁鏌ヨ瀛楁锛?-鍚?1-鏄?,
    query_type         varchar(50) default 'eq'              null comment '鏌ヨ绫诲瀷锛歟q,ne,like,gt,ge,lt,le,in,between',
    is_list_show       tinyint     default 1                 null comment '鏄惁鍦ㄥ垪琛ㄦ樉绀猴細0-鍚?1-鏄?,
    list_width         int                                   null comment '鍒楄〃鍒楀搴?,
    is_sortable        tinyint     default 0                 null comment '鏄惁鍙帓搴忥細0-鍚?1-鏄?,
    dict_code          varchar(100)                          null comment '鏁版嵁瀛楀吀缂栫爜',
    custom_options     text                                  null comment '鑷畾涔夐€夐」JSON',
    options_api_url    varchar(500)                          null comment '閫夐」鏁版嵁API鍦板潃',
    option_label_field varchar(100)                          null comment '閫夐」鏍囩瀛楁',
    option_value_field varchar(100)                          null comment '閫夐」鍊煎瓧娈?,
    created            datetime    default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    created_by         bigint                                null comment '鍒涘缓浜篒D',
    updated            datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    updated_by         bigint                                null comment '鏇存柊浜篒D',
    version            bigint      default 0                 not null comment '涔愯閿佺増鏈彿',
    constraint fk_dev_column_config_id
        foreign key (config_id) references ruan.dev_table_config (id)
            on delete cascade
)
    comment '寮€鍙戝伐鍏峰瓧娈甸厤缃〃' collate = utf8mb4_unicode_ci;

create index idx_column_name
    on ruan.dev_column_config (column_name);

create index idx_config_id
    on ruan.dev_column_config (config_id);

create index idx_sort_order
    on ruan.dev_column_config (sort_order);

create index idx_module_name
    on ruan.dev_table_config (module_name);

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

INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
        null, null, null, '2026-01-04 18:46:09', 31, '2026-01-04 18:46:09', null, 0);
INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
VALUES (3, 'sys_menu', '鑿滃崟琛?, 'system', 'com.ruanzh.sys', 'SysMenu', '鑿滃崟绠＄悊', 1, 'parent_id', 'menu_name', 'id',
        '2026-01-19 10:56:48', 31, '2026-01-19 13:42:51', 31, 2);
INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
VALUES (4, 'sys_dept', '閮ㄩ棬琛?, 'system', 'com.ruanzh.sys', 'SysDept', '閮ㄩ棬绠＄悊', 1, 'parent_id', 'dept_name', 'id',
        '2026-01-28 13:38:59', 31, '2026-01-28 13:42:16', 31, 2);
INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
VALUES (5, 'sys_account', '璐︽埛', 'system', 'com.ruanzh.sys', 'SysAccount', '璐︽埛', 0, '', '', '',
        '2026-01-28 22:38:58', 31, '2026-01-28 22:39:08', 31, 1);

INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (14, 2, 'id', 'BIGINT', 19, 0, null, '涓婚敭', 1, 'id', 'Long', '涓婚敭', '涓婚敭', 1, 'number', 1, 0, 1, 1, 0, null,
        null, null, null, null, null, 0, 'eq', 1, 80, 1, null, null, null, null, null, '2026-01-04 18:46:09', 31,
        '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (15, 2, 'account_name', 'VARCHAR', 50, 0, null, '璐︽埛鍚嶇О', 0, 'accountName', 'String', '璐︽埛鍚嶇О', '璐︽埛鍚嶇О',
        2, 'input', 1, 1, 1, 0, 0, null, 50, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-04 18:46:09', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (16, 2, 'mobile', 'VARCHAR', 20, 1, null, '缁戝畾鎵嬫満鍙?, 0, 'mobile', 'String', '缁戝畾鎵嬫満鍙?, '缁戝畾鎵嬫満鍙?, 3,
        'mobile', 1, 1, 0, 0, 0, null, 20, null, null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-04 21:23:21', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (17, 2, 'email', 'VARCHAR', 100, 1, null, '缁戝畾閭', 0, 'email', 'String', '缁戝畾閭', '缁戝畾閭', 4, 'email',
        1, 1, 0, 0, 0, null, 100, null, null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-04 18:46:09', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (20, 2, 'is_active', 'TINYINT', 3, 0, '1', '鏄惁鍚敤', 0, 'isActive', 'Integer', '鏄惁鍚敤', '鏄惁鍚敤', 7,
        'number', 1, 1, 1, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-04 18:46:09', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (21, 2, 'remark', 'VARCHAR', 500, 1, null, '澶囨敞', 0, 'remark', 'String', '澶囨敞', '澶囨敞', 8, 'input', 1, 1, 0, 0,
        0, null, 500, null, null, null, null, 0, 'like', 0, 200, 0, null, null, null, null, null, '2026-01-04 18:46:09',
        31, '2026-01-04 18:46:09', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (22, 2, 'created', 'DATETIME', 19, 0, 'CURRENT_TIMESTAMP', '鍒涘缓鏃堕棿', 0, 'created', 'LocalDateTime', '鍒涘缓鏃堕棿',
        '鍒涘缓鏃堕棿', 9, 'datetime', 1, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, null,
        null, null, null, null, '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (23, 2, 'created_by', 'BIGINT', 19, 1, null, '鍒涘缓浜篒D', 0, 'createdBy', 'Long', '鍒涘缓浜篒D', '鍒涘缓浜篒D', 10,
        'number', 1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (24, 2, 'updated', 'DATETIME', 19, 0, 'CURRENT_TIMESTAMP', '鏇存柊鏃堕棿', 0, 'updated', 'LocalDateTime', '鏇存柊鏃堕棿',
        '鏇存柊鏃堕棿', 11, 'datetime', 1, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, null,
        null, null, null, null, '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (25, 2, 'updated_by', 'BIGINT', 19, 1, null, '鏇存柊浜篒D', 0, 'updatedBy', 'Long', '鏇存柊浜篒D', '鏇存柊浜篒D', 12,
        'number', 1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (26, 2, 'version', 'BIGINT', 19, 0, '0', '涔愯閿佺増鏈彿', 0, 'version', 'Long', '鐗堟湰鍙?, '涔愯閿佺増鏈彿', 13,
        'number', 1, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (27, 3, 'id', 'BIGINT', 19, 0, '', '鑿滃崟ID', 1, 'id', 'Long', '鑿滃崟ID', '鑿滃崟ID', 1, 'number', 1, 0, 1, 1, 0,
        null, null, null, null, null, null, 0, 'eq', 1, 80, 1, '', null, null, null, null, '2026-01-19 10:56:48', 31,
        '2026-01-28 17:49:31', 31, 2);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (28, 3, 'menu_name', 'VARCHAR', 50, 0, null, '鑿滃崟鍚嶇О', 0, 'menuName', 'String', '鑿滃崟鍚嶇О', '鑿滃崟鍚嶇О', 2,
        'input', 1, 1, 1, 0, 0, null, 50, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-19 10:56:48', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (29, 3, 'menu_code', 'VARCHAR', 100, 1, null, '鑿滃崟缂栫爜', 0, 'menuCode', 'String', '鑿滃崟缂栫爜', '鑿滃崟缂栫爜', 3,
        'input', 1, 1, 0, 0, 0, null, 100, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-19 10:56:48', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (30, 3, 'parent_id', 'BIGINT', 19, 1, '0', '鐖惰彍鍗旾D:0琛ㄧず椤剁骇鑿滃崟', 0, 'parentId', 'Long', '涓婄骇鑿滃崟',
        '鐖惰彍鍗旾D:0琛ㄧず椤剁骇鑿滃崟', 4, 'tree-select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 150,
        0, '', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-28 13:24:26', 31, 3);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (31, 3, 'menu_type', 'TINYINT', 3, 1, '2', '鑿滃崟绫诲瀷锛?鐩綍锛?鑿滃崟锛?鎸夐挳', 0, 'menuType', 'Integer', '鑿滃崟绫诲瀷',
        '鑿滃崟绫诲瀷锛?鐩綍锛?鑿滃崟锛?鎸夐挳', 5, 'select', 1, 1, 1, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 100,
        0, 'sys_menu_menu_type', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-28 12:15:50', 31, 4);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (32, 3, 'path', 'VARCHAR', 200, 1, '', '璺敱璺緞', 0, 'path', 'String', '璺敱璺緞', '璺敱璺緞', 6, 'input', 0, 1,
        0, 0, 0, null, 200, null, null, null, null, 0, 'like', 1, 151, 0, '', null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-24 10:44:43', 31, 5);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (33, 3, 'component', 'VARCHAR', 200, 1, '', '缁勪欢璺緞', 0, 'component', 'String', '缁勪欢璺緞', '缁勪欢璺緞', 7,
        'input', 0, 1, 0, 0, 0, null, 200, null, null, null, null, 0, 'like', 1, 150, 0, '', null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-24 10:50:21', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (34, 3, 'redirect', 'VARCHAR', 200, 1, '', '閲嶅畾鍚戣矾寰?, 0, 'redirect', 'String', '閲嶅畾鍚戣矾寰?, '閲嶅畾鍚戣矾寰?, 8,
        'input', 0, 1, 0, 0, 0, null, 200, null, null, null, null, 0, 'like', 1, 150, 0, '', null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-24 10:50:28', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (35, 3, 'icon', 'VARCHAR', 50, 1, '', '鍥炬爣', 0, 'icon', 'String', '鍥炬爣', '鍥炬爣', 9, 'icon', 1, 1, 1, 0, 0,
        null, 50, null, null, null, null, 0, 'like', 1, 50, 0, '', null, null, null, null, '2026-01-19 10:56:48', 31,
        '2026-01-27 14:23:54', 31, 3);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (37, 3, 'is_hidden', 'TINYINT', 3, 1, '0', '鏄惁闅愯棌锛?闅愯棌锛?鏄剧ず', 0, 'isHidden', 'Integer', '鏄惁闅愯棌',
        '鏄惁闅愯棌锛?闅愯棌锛?鏄剧ず', 11, 'select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0,
        'YES_NO', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-27 14:24:21', 31, 3);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (38, 3, 'is_cache', 'TINYINT', 3, 1, '0', '鏄惁缂撳瓨锛?缂撳瓨锛?涓嶇紦瀛?, 0, 'isCache', 'Integer', '鏄惁缂撳瓨',
        '鏄惁缂撳瓨锛?缂撳瓨锛?涓嶇紦瀛?, 12, 'select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0,
        'YES_NO', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-28 12:16:30', 31, 4);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (40, 3, 'permission_code', 'VARCHAR', 100, 1, '', '鏉冮檺鏍囪瘑', 0, 'permissionCode', 'String', '鏉冮檺鏍囪瘑',
        '鏉冮檺鏍囪瘑', 14, 'input', 0, 1, 0, 0, 0, null, 100, null, null, null, null, 1, 'like', 1, 150, 0, '', null, null,
        null, null, '2026-01-19 10:56:48', 31, '2026-01-24 11:55:25', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (41, 3, 'sort_order', 'INT', 10, 1, '0', '鏄剧ず椤哄簭', 0, 'sortOrder', 'Integer', '鏄剧ず椤哄簭', '鏄剧ず椤哄簭', 15,
        'number', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 1, null, null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-19 10:56:48', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (43, 3, 'created', 'DATETIME', 19, 1, '', '鍒涘缓鏃堕棿', 0, 'created', 'LocalDateTime', '鍒涘缓鏃堕棿', '鍒涘缓鏃堕棿', 17,
        'datetime', 1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 0, 160, 1, '', null, null, null,
        null, '2026-01-19 10:56:48', 31, '2026-01-28 17:49:31', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (44, 3, 'created_by', 'BIGINT', 19, 1, null, '鍒涘缓浜?, 0, 'createdBy', 'Long', '鍒涘缓浜?, '鍒涘缓浜?, 18, 'number',
        1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (45, 3, 'updated', 'DATETIME', 19, 1, '', '鏇存柊鏃堕棿', 0, 'updated', 'LocalDateTime', '鏇存柊鏃堕棿', '鏇存柊鏃堕棿', 19,
        'datetime', 1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 0, 160, 1, '', null, null, null,
        null, '2026-01-19 10:56:48', 31, '2026-01-28 17:49:31', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (46, 3, 'updated_by', 'BIGINT', 19, 1, null, '鏇存柊浜?, 0, 'updatedBy', 'Long', '鏇存柊浜?, '鏇存柊浜?, 20, 'number',
        1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (47, 3, 'version', 'INT', 10, 1, '0', '鐗堟湰鍙?, 0, 'version', 'Integer', '鐗堟湰鍙?, '鐗堟湰鍙?, 21, 'number', 1, 0,
        0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-19 10:56:48', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (48, 4, 'id', 'BIGINT', 19, 0, null, '閮ㄩ棬ID', 1, 'id', 'Long', '閮ㄩ棬ID', '閮ㄩ棬ID', 1, 'number', null, 0, 1, 1,
        0, null, null, null, null, null, null, 0, 'eq', 1, 80, 1, null, null, null, null, null, '2026-01-28 13:38:59',
        31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (49, 4, 'dept_name', 'VARCHAR', 50, 0, null, '閮ㄩ棬鍚嶇О', 0, 'deptName', 'String', '閮ㄩ棬鍚嶇О', '閮ㄩ棬鍚嶇О', 2,
        'input', null, 1, 1, 0, 0, null, 50, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-28 13:38:59', 31, '2026-01-28 13:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (50, 4, 'parent_id', 'BIGINT', 19, 1, '0', '鐖堕儴闂↖D锛?琛ㄧず椤剁骇閮ㄩ棬', 0, 'parentId', 'Long', '涓婄骇閮ㄩ棬',
        '鐖堕儴闂↖D锛?琛ㄧず椤剁骇閮ㄩ棬', 3, 'tree-select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150,
        0, '', null, null, null, null, '2026-01-28 13:38:59', 31, '2026-01-28 13:40:07', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (51, 4, 'dept_code', 'VARCHAR', 50, 1, '', '閮ㄩ棬缂栫爜', 0, 'deptCode', 'String', '閮ㄩ棬缂栫爜', '閮ㄩ棬缂栫爜', 4,
        'select', 1, 1, 0, 0, 0, null, 50, null, null, null, null, 1, 'like', 1, 150, 0, '', null, null, null, null,
        '2026-01-28 13:38:59', 31, '2026-01-28 18:00:43', 31, 2);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (52, 4, 'dept_level', 'INT', 10, 1, '1', '閮ㄩ棬灞傜骇锛?涓洪《绾?, 0, 'deptLevel', 'Integer', '閮ㄩ棬灞傜骇',
        '閮ㄩ棬灞傜骇锛?涓洪《绾?, 5, 'number', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, '',
        null, null, null, null, '2026-01-28 13:38:59', 31, '2026-01-28 18:00:37', 31, 2);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (53, 4, 'dept_path', 'VARCHAR', 500, 1, '', '閮ㄩ棬璺緞锛氬锛?,2,3', 0, 'deptPath', 'String', '閮ㄩ棬璺緞',
        '閮ㄩ棬璺緞锛氬锛?,2,3', 6, 'input', 1, 1, 0, 0, 0, null, 500, null, null, null, null, 0, 'like', 1, 200, 0, '',
        null, null, null, null, '2026-01-28 13:38:59', 31, '2026-01-28 13:40:30', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (54, 4, 'leader_account_id', 'BIGINT', 19, 1, '', '閮ㄩ棬涓荤璐︽埛ID', 0, 'leaderAccountId', 'Long', '閮ㄩ棬涓荤',
        '閮ㄩ棬涓荤', 7, 'number', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, '', null, null,
        null, null, '2026-01-28 13:38:59', 31, '2026-01-28 13:40:42', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (55, 4, 'phone', 'VARCHAR', 20, 1, null, '鑱旂郴鐢佃瘽', 0, 'phone', 'String', '鑱旂郴鐢佃瘽', '鑱旂郴鐢佃瘽', 8, 'phone',
        null, 1, 0, 0, 0, null, 20, null, null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-28 13:38:59', 31, '2026-01-28 13:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (56, 4, 'email', 'VARCHAR', 50, 1, null, '閭', 0, 'email', 'String', '閭', '閭', 9, 'email', null, 1, 0, 0,
        0, null, 50, null, null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null, '2026-01-28 13:38:59',
        31, '2026-01-28 13:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (57, 4, 'status', 'TINYINT', 3, 1, '1', '鐘舵€侊細1姝ｅ父锛?鍋滅敤', 0, 'status', 'Integer', '鐘舵€?, '鐘舵€侊細1姝ｅ父锛?鍋滅敤',
        10, 'select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 100, 0, 'YES_NO', null, null, null,
        null, '2026-01-28 13:38:59', 31, '2026-01-28 13:55:45', 31, 3);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (58, 4, 'sort_order', 'INT', 10, 1, '0', '鏄剧ず椤哄簭', 0, 'sortOrder', 'Integer', '鏄剧ず椤哄簭', '鏄剧ず椤哄簭', 11,
        'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 1, null, null, null, null,
        null, '2026-01-28 13:38:59', 31, '2026-01-28 13:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (59, 4, 'created', 'DATETIME', 19, 1, '', '鍒涘缓鏃堕棿', 0, 'created', 'LocalDateTime', '鍒涘缓鏃堕棿', '鍒涘缓鏃堕棿', 12,
        'datetime', 1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, '', null, null, null,
        null, '2026-01-28 13:38:59', 31, '2026-01-28 17:59:49', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (60, 4, 'created_by', 'BIGINT', 19, 1, '', '鍒涘缓浜?, 0, 'createdBy', 'Long', '鍒涘缓浜?, '鍒涘缓浜?, 13, 'number', 1,
        0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, '', null, null, null, null,
        '2026-01-28 13:38:59', 31, '2026-01-28 17:59:56', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (61, 4, 'updated', 'DATETIME', 19, 1, '', '鏇存柊鏃堕棿', 0, 'updated', 'LocalDateTime', '鏇存柊鏃堕棿', '鏇存柊鏃堕棿', 14,
        'datetime', 1, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, '', null, null, null,
        null, '2026-01-28 13:38:59', 31, '2026-01-28 18:00:00', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (62, 4, 'updated_by', 'BIGINT', 19, 1, '', '鏇存柊浜?, 0, 'updatedBy', 'Long', '鏇存柊浜?, '鏇存柊浜?, 15, 'number', 1,
        0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, '', null, null, null, null,
        '2026-01-28 13:38:59', 31, '2026-01-28 18:00:04', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (63, 4, 'version', 'INT', 10, 1, '0', '鐗堟湰鍙?, 0, 'version', 'Integer', '鐗堟湰鍙?, '鐗堟湰鍙?, 16, 'number', 1, 0,
        0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, '', null, null, null, null,
        '2026-01-28 13:38:59', 31, '2026-01-28 18:00:08', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (64, 5, 'id', 'BIGINT', 19, 0, null, '涓婚敭', 1, 'id', 'Long', '涓婚敭', '涓婚敭', 1, 'number', null, 0, 1, 1, 0,
        null, null, null, null, null, null, 0, 'eq', 1, 80, 1, null, null, null, null, null, '2026-01-28 22:38:58', 31,
        '2026-01-28 22:38:58', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (65, 5, 'login_name', 'VARCHAR', 64, 0, null, '鐧诲綍璐﹀彿', 0, 'loginName', 'String', '鐧诲綍璐﹀彿', '鐧诲綍璐﹀彿', 2,
        'input', null, 1, 1, 0, 0, null, 64, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:58', 31, '2026-01-28 22:38:58', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (66, 5, 'password', 'VARCHAR', 128, 1, null, '瀵嗙爜', 0, 'password', 'String', '瀵嗙爜', '瀵嗙爜', 3, 'password',
        null, 1, 0, 0, 0, null, 128, null, null, null, null, 0, 'like', 0, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (67, 5, 'account_type', 'TINYINT', 3, 0, '0', '璐︽埛绫诲瀷', 0, 'accountType', 'Integer', '璐︽埛绫诲瀷', '璐︽埛绫诲瀷', 4,
        'select', null, 1, 1, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 100, 0, null, null, null, null,
        null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (68, 5, 'nickname', 'VARCHAR', 128, 1, '', '鏄电О', 0, 'nickname', 'String', '鏄电О', '鏄电О', 5, 'input', null, 1,
        0, 0, 0, null, 128, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (69, 5, 'mobile', 'VARCHAR', 32, 1, '', '鎵嬫満鐢佃瘽', 0, 'mobile', 'String', '鎵嬫満鐢佃瘽', '鎵嬫満鐢佃瘽', 6, 'phone',
        null, 1, 0, 0, 0, null, 32, null, null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (70, 5, 'email', 'VARCHAR', 64, 1, '', '閭欢', 0, 'email', 'String', '閭欢', '閭欢', 7, 'email', null, 1, 0, 0,
        0, null, 64, null, null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null, '2026-01-28 22:38:59',
        31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (71, 5, 'avatar', 'VARCHAR', 256, 1, '', '璐︽埛澶村儚', 0, 'avatar', 'String', '璐︽埛澶村儚', '璐︽埛澶村儚', 8, 'input',
        null, 1, 0, 0, 0, null, 256, null, null, null, null, 0, 'like', 1, 200, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (72, 5, 'data_scope', 'INT', 10, 1, '1', '鏁版嵁鏉冮檺绫诲瀷', 0, 'dataScope', 'Integer', '鏁版嵁鏉冮檺绫诲瀷',
        '鏁版嵁鏉冮檺绫诲瀷', 9, 'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, null,
        null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (73, 5, 'status', 'TINYINT', 3, 0, '0', '鏁版嵁鐘舵€?, 0, 'status', 'Integer', '鏁版嵁鐘舵€?, '鏁版嵁鐘舵€?, 10, 'select',
        null, 1, 1, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 100, 0, 'ENABLE_STATUS', null, null, null,
        null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (74, 5, 'remark', 'VARCHAR', 255, 1, '', '澶囨敞', 0, 'remark', 'String', '澶囨敞', '澶囨敞', 11, 'input', null, 1, 0,
        0, 0, null, 255, null, null, null, null, 0, 'like', 0, 200, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (75, 5, 'activation_token', 'VARCHAR', 64, 1, null, '婵€娲婚摼鎺?, 0, 'activationToken', 'String', '婵€娲婚摼鎺?,
        '婵€娲婚摼鎺?, 12, 'input', null, 1, 0, 0, 0, null, 64, null, null, null, null, 0, 'like', 1, 150, 0, null, null,
        null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (76, 5, 'activation_expired', 'DATETIME', 19, 1, null, '杩囨湡鏃堕棿', 0, 'activationExpired', 'LocalDateTime',
        '杩囨湡鏃堕棿', '杩囨湡鏃堕棿', 13, 'datetime', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1,
        160, 0, null, null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (77, 5, 'activation_date', 'DATETIME', 19, 1, null, '婵€娲绘椂闂?, 0, 'activationDate', 'LocalDateTime', '婵€娲绘椂闂?,
        '婵€娲绘椂闂?, 14, 'datetime', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 0, null,
        null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (78, 5, 'created', 'DATETIME', 19, 0, null, '鍒涘缓鏃堕棿', 0, 'created', 'LocalDateTime', '鍒涘缓鏃堕棿', '鍒涘缓鏃堕棿',
        15, 'datetime', null, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, null, null, null,
        null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (79, 5, 'created_by', 'BIGINT', 19, 0, null, '鍒涘缓鑰?, 0, 'createdBy', 'Long', '鍒涘缓鑰?, '鍒涘缓鑰?, 16, 'number',
        null, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (80, 5, 'updated', 'DATETIME', 19, 1, null, '淇敼鏃堕棿', 0, 'updated', 'LocalDateTime', '淇敼鏃堕棿', '淇敼鏃堕棿',
        17, 'datetime', null, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, null, null, null,
        null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (81, 5, 'updated_by', 'BIGINT', 19, 1, null, '淇敼鑰?, 0, 'updatedBy', 'Long', '淇敼鑰?, '淇敼鑰?, 18, 'number',
        null, 0, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (82, 5, 'version', 'BIGINT', 19, 0, null, '涔愯閿?, 0, 'version', 'Long', '涔愯閿?, '涔愯閿?, 19, 'number', null,
        0, 1, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (83, 5, 'dept_id', 'BIGINT', 19, 1, null, '鎵€灞為儴闂↖D', 0, 'deptId', 'Long', '鎵€灞為儴闂↖D', '鎵€灞為儴闂↖D', 20,
        'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, null, null, null, null,
        null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (84, 5, 'position_id', 'BIGINT', 19, 1, null, '鑱屼綅ID', 0, 'positionId', 'Long', '鑱屼綅ID', '鑱屼綅ID', 21,
        'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, null, null, null, null,
        null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (85, 5, 'real_name', 'VARCHAR', 50, 1, null, '鐪熷疄濮撳悕', 0, 'realName', 'String', '鐪熷疄濮撳悕', '鐪熷疄濮撳悕', 22,
        'input', null, 1, 0, 0, 0, null, 50, null, null, null, null, 1, 'like', 1, 150, 0, null, null, null, null, null,
        '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (86, 5, 'is_dept_leader', 'TINYINT', 3, 1, '0', '鏄惁閮ㄩ棬涓荤锛?鏄紝0鍚?, 0, 'isDeptLeader', 'Integer',
        '鏄惁閮ㄩ棬涓荤', '鏄惁閮ㄩ棬涓荤锛?鏄紝0鍚?, 23, 'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0,
        'eq', 1, 150, 0, null, null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);

INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (62, 'dev', 'code-generator', 'author', 'ruanzh', '浠ｇ爜鐢熸垚鍣ㄤ綔鑰?, '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (63, 'dev', 'code-generator', 'packageName', 'com.ruanzh', '鍖呭悕', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (64, 'dev', 'code-generator', 'entityBase', 'com.ruanzh.commons.entity.BaseEntity', '瀹炰綋鍩虹被',
        '2026-01-08 02:48:14', 31, '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (65, 'dev', 'code-generator', 'backendRootDir', 'ruan-modules', '鍚庣鏍圭洰褰?, '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (66, 'dev', 'code-generator', 'entityPath', 'entity', '瀹炰綋绫昏矾寰?, '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (67, 'dev', 'code-generator', 'mapperPath', 'dao', 'Mapper璺緞', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (68, 'dev', 'code-generator', 'servicePath', 'service', 'Service璺緞', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (69, 'dev', 'code-generator', 'controllerPath', 'controller', 'Controller璺緞', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (70, 'dev', 'code-generator', 'frontendRootDir', 'ruan-frontend/src/modules', '鍓嶇鏍圭洰褰?,
        '2026-01-08 02:48:14', 31, '2026-01-08 02:48:14', null, 0);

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
VALUES (76, 'system_module', '寮€鍙戞ā鍧?, 'dev', 0, 3, '', '', '2025-12-29 16:04:04', 31, '2025-12-29 16:04:04', null,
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
VALUES (3, '寮€鍙戝伐鍏?, 'dev', 0, 1, '/dev', null, '/dev/tableConfig', 'Code', '寮€鍙戝伐鍏?, 0, 1, 0, 'dev:view', 3, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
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
VALUES (21, '鐢熸垚閰嶇疆', 'dev:tableConfig', 3, 2, '/dev/tableConfig', '/dev/tableConfig/page', '', 'Settings',
        '琛ㄦ牸閰嶇疆', 0, 1, 0, 'dev:tableConfig:view', 1, 1, '2026-01-19 10:34:37', 1, '2026-01-28 13:38:34', 31, 1);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (102, '缁勪欢灞曠ず', 'dev:components', 100, 2, '/dev/components', 'dev/components/index', null, 'component',
        '缁勪欢灞曠ず', 0, 1, 0, 'dev:components:view', 2, 1, '2026-01-27 11:44:35', 1, null, null, 0);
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
VALUES (148, '妗嗘灦缁勪欢', '', 3, 2, '/dev/components', '/dev/components/page', '', 'Package', null, 0, 0, 0, '', 1, 1,
        '2026-01-27 11:46:37', 31, '2026-01-27 12:07:05', 31, 2);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (149, '閮ㄩ棬绠＄悊', 'system:sys_dept', 2, 2, '/system/sysDept', '/system/sysDept/page', null, 'Folder', null, 0,
        null, null, 'system:sys_dept:view', 100, 1, '2026-01-28 13:41:34', 31, '2026-01-28 13:41:34', null, 0);

