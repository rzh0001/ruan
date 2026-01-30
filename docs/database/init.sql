create table ruan.binance_account
(
    id           bigint auto_increment comment '主键'
        primary key,
    account_name varchar(50)                        not null comment '账户名称',
    mobile       varchar(20)                        null comment '绑定手机号',
    email        varchar(100)                       null comment '绑定邮箱',
    api_key      varchar(200)                       not null comment 'Binance API Key',
    secret_key   varchar(200)                       not null comment 'Binance Secret Key(加密存储)',
    is_active    tinyint  default 1                 not null comment '是否启用',
    remark       varchar(500)                       null comment '备注',
    created      datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by   bigint                             null comment '创建人ID',
    updated      datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by   bigint                             null comment '更新人ID',
    version      bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_api_key
        unique (api_key)
)
    comment 'Binance账户表';

create index idx_account_name
    on ruan.binance_account (account_name);

create index idx_is_active
    on ruan.binance_account (is_active);

create table ruan.binance_account_balance
(
    id            bigint auto_increment comment '主键'
        primary key,
    account_id    bigint                             not null comment 'Binance账户ID',
    account_type  varchar(20)                        not null comment '账户类型(SPOT/MARGIN/FUTURES/EARN)',
    asset         varchar(10)                        not null comment '资产名称',
    free          decimal(20, 8)                     not null comment '可用余额',
    locked        decimal(20, 8)                     not null comment '冻结余额',
    snapshot_time datetime                           not null comment '快照时间',
    created       datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by    bigint                             null comment '创建人ID',
    updated       datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by    bigint                             null comment '更新人ID',
    version       bigint   default 0                 not null comment '乐观锁版本号',
    borrowed      decimal(20, 8)                     null comment '借款金额(仅MARGIN账户)',
    interest      decimal(20, 8)                     null comment '利息(仅MARGIN账户)',
    net_asset     decimal(20, 8)                     null comment '净资产(仅MARGIN账户)',
    constraint fk_balance_account
        foreign key (account_id) references ruan.binance_account (id)
)
    comment '账户余额表';

create index idx_account_id
    on ruan.binance_account_balance (account_id);

create index idx_asset_time
    on ruan.binance_account_balance (asset, snapshot_time);

create index idx_snapshot_time
    on ruan.binance_account_balance (snapshot_time);

create table ruan.binance_earn_balance
(
    id                bigint auto_increment comment '主键'
        primary key,
    account_id        bigint                                   not null comment 'Binance账户ID',
    asset             varchar(20)                              not null comment '资产名称',
    total_amount      decimal(30, 8)                           not null comment '总持有数量',
    collateral_amount decimal(30, 8) default 0.00000000        null comment '抵押数量',
    locked_amount     decimal(30, 8) default 0.00000000        null comment '锁定数量',
    flexible_amount   decimal(30, 8) default 0.00000000        null comment '活期数量',
    product_type      varchar(20)                              null comment '产品类型',
    snapshot_time     datetime                                 not null comment '快照时间',
    created           datetime       default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by        bigint                                   null comment '创建人ID',
    updated           datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by        bigint                                   null comment '更新人ID',
    version           bigint         default 0                 not null comment '乐观锁版本号'
)
    comment '理财余额表';

create index idx_earn_account_asset
    on ruan.binance_earn_balance (account_id, asset);

create index idx_earn_time
    on ruan.binance_earn_balance (snapshot_time);

create table ruan.binance_funding_balance
(
    id            bigint auto_increment comment '主键'
        primary key,
    account_id    bigint           not null comment 'Binance账户ID',
    asset         varchar(32)      not null comment '资产名称',
    free          decimal(30, 10)  null comment '可用余额',
    locked        decimal(30, 10)  null comment '冻结余额 (资金账户锁定)',
    freeze        decimal(30, 10)  null comment '冻结余额 (交易锁定)',
    withdrawing   decimal(30, 10)  null comment '提现中',
    btc_valuation decimal(30, 10)  null comment 'BTC估值',
    snapshot_time datetime         null comment '快照时间',
    created       datetime         null comment '创建时间',
    created_by    bigint           null comment '创建人',
    updated       datetime         null comment '更新时间',
    updated_by    bigint           null comment '更新人',
    version       bigint default 0 null comment '乐观锁'
)
    comment 'Binance资金账户余额表';

create index idx_account_asset
    on ruan.binance_funding_balance (account_id, asset);

create table ruan.binance_futures_balance
(
    id                   bigint auto_increment comment '主键'
        primary key,
    account_id           bigint                                   not null comment 'Binance账户ID',
    asset                varchar(20)                              not null comment '资产名称',
    balance              decimal(30, 8)                           not null comment '账户余额',
    cross_wallet_balance decimal(30, 8) default 0.00000000        null comment '全仓钱包余额',
    cross_un_pnl         decimal(30, 8) default 0.00000000        null comment '全仓未实现盈亏',
    available_balance    decimal(30, 8) default 0.00000000        null comment '下单可用余额',
    max_withdraw_amount  decimal(30, 8) default 0.00000000        null comment '最大可转出余额',
    futures_type         varchar(10)                              not null comment '合约类型(USDM/COINM)',
    snapshot_time        datetime                                 not null comment '快照时间',
    created              datetime       default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by           bigint                                   null comment '创建人ID',
    updated              datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by           bigint                                   null comment '更新人ID',
    version              bigint         default 0                 not null comment '乐观锁版本号'
)
    comment '合约余额表';

create index idx_futures_account_asset
    on ruan.binance_futures_balance (account_id, asset, futures_type);

create index idx_futures_time
    on ruan.binance_futures_balance (snapshot_time);

create table ruan.binance_kline
(
    id                     bigint auto_increment comment '主键'
        primary key,
    symbol                 varchar(20)                        not null comment '交易对符号',
    `interval`             varchar(10)                        not null comment 'K线周期(1m,5m,15m,1h,4h,1d等)',
    open_time              datetime                           not null comment '开盘时间',
    open_price             decimal(20, 8)                     not null comment '开盘价',
    high_price             decimal(20, 8)                     not null comment '最高价',
    low_price              decimal(20, 8)                     not null comment '最低价',
    close_price            decimal(20, 8)                     not null comment '收盘价',
    volume                 decimal(20, 8)                     not null comment '成交量(基础资产)',
    close_time             datetime                           not null comment '收盘时间',
    quote_volume           decimal(20, 8)                     not null comment '成交额(计价资产)',
    trade_count            int                                not null comment '成交笔数',
    taker_buy_base_volume  decimal(20, 8)                     null comment '主动买入成交量(基础资产)',
    taker_buy_quote_volume decimal(20, 8)                     null comment '主动买入成交额(计价资产)',
    created                datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by             bigint                             null comment '创建人ID',
    updated                datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by             bigint                             null comment '更新人ID',
    version                bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_symbol_interval_time
        unique (symbol, `interval`, open_time)
)
    comment 'K线数据表';

create index idx_close_time
    on ruan.binance_kline (close_time);

create index idx_open_time
    on ruan.binance_kline (open_time);

create index idx_symbol_interval
    on ruan.binance_kline (symbol, `interval`);

create table ruan.binance_kline_config
(
    id              bigint auto_increment comment '主键'
        primary key,
    symbol          varchar(20)      not null comment '交易对符号,如BTCUSDT',
    `interval`      varchar(10)      not null comment 'K线周期(1m,5m,1h,1d等)',
    start_time      datetime         not null comment '配置的同步起始时间',
    last_check_time datetime         null comment '上次完整性检查/同步完成的时间点',
    status          tinyint          not null comment '状态(1:启用, 0:暂停)',
    remark          varchar(256)     null comment '备注',
    created         datetime         not null comment '创建时间',
    created_by      bigint           not null comment '创建人ID',
    updated         datetime         null comment '更新时间',
    updated_by      bigint           null comment '更新人ID',
    version         bigint default 0 not null comment '乐观锁版本号',
    constraint uk_symbol_interval
        unique (symbol, `interval`)
)
    comment 'Binance K线同步配置表';

create index idx_status
    on ruan.binance_kline_config (status);

create table ruan.binance_margin_balance
(
    id            bigint auto_increment comment '主键'
        primary key,
    account_id    bigint                                   not null comment 'Binance账户ID',
    asset         varchar(20)                              not null comment '资产名称',
    free          decimal(30, 8)                           not null comment '可用余额',
    locked        decimal(30, 8)                           not null comment '冻结余额',
    borrowed      decimal(30, 8) default 0.00000000        not null comment '借款金额',
    interest      decimal(30, 8) default 0.00000000        not null comment '应还利息',
    net_asset     decimal(30, 8) default 0.00000000        not null comment '净资产',
    is_isolated   tinyint        default 0                 not null comment '是否逐仓(0:全仓, 1:逐仓)',
    snapshot_time datetime                                 not null comment '快照时间',
    created       datetime       default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by    bigint                                   null comment '创建人ID',
    updated       datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by    bigint                                   null comment '更新人ID',
    version       bigint         default 0                 not null comment '乐观锁版本号'
)
    comment '杠杆余额表';

create index idx_margin_account_asset
    on ruan.binance_margin_balance (account_id, asset, is_isolated);

create index idx_margin_time
    on ruan.binance_margin_balance (snapshot_time);

create table ruan.binance_order
(
    id                   bigint auto_increment comment '主键'
        primary key,
    account_id           bigint                                   not null comment 'Binance账户ID',
    symbol               varchar(20)                              not null comment '交易对符号',
    order_id             bigint                                   not null comment 'Binance订单ID',
    client_order_id      varchar(50)                              null comment '客户端订单ID',
    price                decimal(20, 8)                           not null comment '订单价格',
    orig_qty             decimal(20, 8)                           not null comment '原始下单数量',
    executed_qty         decimal(20, 8) default 0.00000000        not null comment '已成交数量',
    cumulative_quote_qty decimal(20, 8) default 0.00000000        not null comment '累计成交金额',
    status               varchar(20)                              not null comment '订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等)',
    time_in_force        varchar(10)                              not null comment '有效方式(GTC,IOC,FOK)',
    type                 varchar(30)                              not null comment '订单类型(LIMIT,MARKET,STOP_LOSS等)',
    side                 varchar(10)                              not null comment '订单方向(BUY,SELL)',
    stop_price           decimal(20, 8)                           null comment '止损价格',
    iceberg_qty          decimal(20, 8)                           null comment '冰山订单数量',
    order_time           datetime                                 not null comment '订单创建时间',
    update_time          datetime                                 not null comment '订单更新时间',
    is_working           tinyint        default 1                 not null comment '订单是否有效',
    orig_quote_order_qty decimal(20, 8)                           null comment '原始下单金额(市价单)',
    order_list_id        bigint                                   null comment 'OCO订单列表ID(-1表示非OCO)',
    created              datetime       default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by           bigint                                   null comment '创建人ID',
    updated              datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by           bigint                                   null comment '更新人ID',
    version              bigint         default 0                 not null comment '乐观锁版本号',
    constraint uk_order_id
        unique (order_id),
    constraint fk_order_account
        foreign key (account_id) references ruan.binance_account (id)
)
    comment '订单表';

create index idx_account_id
    on ruan.binance_order (account_id);

create index idx_client_order_id
    on ruan.binance_order (client_order_id);

create index idx_order_time
    on ruan.binance_order (order_time);

create index idx_status
    on ruan.binance_order (status);

create index idx_symbol
    on ruan.binance_order (symbol);

create index idx_symbol_status
    on ruan.binance_order (symbol, status);

create table ruan.binance_spot_balance
(
    id            bigint auto_increment comment '主键'
        primary key,
    account_id    bigint                             not null comment 'Binance账户ID',
    asset         varchar(20)                        not null comment '资产名称',
    free          decimal(30, 8)                     not null comment '可用余额',
    locked        decimal(30, 8)                     not null comment '冻结余额',
    snapshot_time datetime                           not null comment '快照时间',
    created       datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by    bigint                             null comment '创建人ID',
    updated       datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by    bigint                             null comment '更新人ID',
    version       bigint   default 0                 not null comment '乐观锁版本号'
)
    comment '现货余额表';

create index idx_spot_account_asset
    on ruan.binance_spot_balance (account_id, asset);

create index idx_spot_time
    on ruan.binance_spot_balance (snapshot_time);

create table ruan.binance_symbol
(
    id          bigint auto_increment comment '主键'
        primary key,
    symbol      varchar(20)                        not null comment '交易对符号,如BTCUSDT',
    base_asset  varchar(20)                        not null comment '基础资产,如BTC',
    quote_asset varchar(20)                        not null comment '计价资产,如USDT',
    status      varchar(20)                        not null comment '交易对状态(TRADING,BREAK等)',
    is_active   tinyint  default 1                 not null comment '是否启用监控',
    created     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by  bigint                             null comment '创建人ID',
    updated     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by  bigint                             null comment '更新人ID',
    version     bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_symbol
        unique (symbol)
)
    comment '交易对信息表';

create index idx_base_asset
    on ruan.binance_symbol (base_asset);

create index idx_quote_asset
    on ruan.binance_symbol (quote_asset);

create table ruan.binance_trade
(
    id               bigint auto_increment comment '主键'
        primary key,
    account_id       bigint                             not null comment 'Binance账户ID',
    symbol           varchar(20)                        not null comment '交易对符号',
    trade_id         bigint                             not null comment 'Binance成交ID',
    order_id         bigint                             not null comment '订单ID',
    price            decimal(20, 8)                     not null comment '成交价格',
    qty              decimal(20, 8)                     not null comment '成交数量',
    quote_qty        decimal(20, 8)                     not null comment '成交金额',
    commission       decimal(20, 8)                     not null comment '手续费',
    commission_asset varchar(10)                        not null comment '手续费资产',
    trade_time       datetime                           not null comment '成交时间',
    is_buyer         tinyint                            not null comment '是否为买方',
    is_maker         tinyint                            not null comment '是否为挂单方',
    is_best_match    tinyint                            null comment '是否为最优匹配',
    created          datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by       bigint                             null comment '创建人ID',
    updated          datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by       bigint                             null comment '更新人ID',
    version          bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_trade_id
        unique (trade_id),
    constraint fk_trade_account
        foreign key (account_id) references ruan.binance_account (id)
)
    comment '成交记录表';

create index idx_account_id
    on ruan.binance_trade (account_id);

create index idx_order_id
    on ruan.binance_trade (order_id);

create index idx_symbol
    on ruan.binance_trade (symbol);

create index idx_trade_time
    on ruan.binance_trade (trade_time);

create table ruan.dev_table_config
(
    id              bigint auto_increment comment '主键ID'
        primary key,
    table_name      varchar(100)                       not null comment '表名',
    table_comment   varchar(500)                       null comment '表注释',
    module_name     varchar(50)                        not null comment '模块名称',
    package_name    varchar(200)                       not null comment '包名',
    class_name      varchar(100)                       not null comment '类名',
    function_name   varchar(100)                       not null comment '功能名称',
    is_tree         tinyint  default 0                 null comment '是否树形结构：0-否 1-是',
    tree_node_field varchar(100)                       null comment '树节点字段名',
    tree_name_field varchar(100)                       null comment '树节点名称字段',
    tree_code_field varchar(100)                       null comment '树节点编码字段',
    created         datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by      bigint                             null comment '创建人ID',
    updated         datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by      bigint                             null comment '更新人ID',
    version         bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_table_name
        unique (table_name)
)
    comment '开发工具表配置表' collate = utf8mb4_unicode_ci;

create table ruan.dev_column_config
(
    id                 bigint auto_increment comment '主键ID'
        primary key,
    config_id          bigint                                not null comment '配置ID',
    column_name        varchar(100)                          not null comment '数据库字段名',
    column_type        varchar(100)                          not null comment '数据库字段类型',
    column_length      int                                   null comment '字段长度',
    is_nullable        tinyint                               not null comment '是否可为空：0-否 1-是',
    column_default     varchar(50)                           null comment '默认值',
    column_comment     varchar(100)                          null comment '字段注释',
    is_primary_key     tinyint     default 0                 null comment '是否主键：0-否 1-是',
    java_field_name    varchar(100)                          not null comment 'Java字段名',
    java_type          varchar(100)                          not null comment 'Java类型',
    field_label        varchar(100)                          not null comment '字段显示名称',
    field_description  varchar(100)                          null comment '字段描述',
    sort_order         int         default 0                 null comment '排序',
    form_type          varchar(50) default 'input'           null comment '表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox',
    is_default_show    tinyint     default 1                 null comment '默认显示配置：0-否 1-是',
    is_editable        tinyint     default 1                 null comment '是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑',
    is_required        tinyint     default 0                 null comment '是否必填：0-否 1-是',
    is_readonly        tinyint     default 0                 null comment '是否只读：0-否 1-是',
    is_ignored         tinyint     default 0                 null comment '是否忽略：0-否 1-是（用于@JsonIgnore）',
    min_length         int                                   null comment '最小长度',
    max_length         int                                   null comment '最大长度',
    min_value          decimal(10, 2)                        null comment '最小值',
    max_value          decimal(10, 2)                        null comment '最大值',
    regex_pattern      varchar(500)                          null comment '正则表达式',
    validation_message varchar(200)                          null comment '验证失败消息',
    is_query_field     tinyint     default 0                 null comment '是否查询字段：0-否 1-是',
    query_type         varchar(50) default 'eq'              null comment '查询类型：eq,ne,like,gt,ge,lt,le,in,between',
    is_list_show       tinyint     default 1                 null comment '是否在列表显示：0-否 1-是',
    list_width         int                                   null comment '列表列宽度',
    is_sortable        tinyint     default 0                 null comment '是否可排序：0-否 1-是',
    dict_code          varchar(100)                          null comment '数据字典编码',
    custom_options     text                                  null comment '自定义选项JSON',
    options_api_url    varchar(500)                          null comment '选项数据API地址',
    option_label_field varchar(100)                          null comment '选项标签字段',
    option_value_field varchar(100)                          null comment '选项值字段',
    created            datetime    default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by         bigint                                null comment '创建人ID',
    updated            datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by         bigint                                null comment '更新人ID',
    version            bigint      default 0                 not null comment '乐观锁版本号',
    constraint fk_dev_column_config_id
        foreign key (config_id) references ruan.dev_table_config (id)
            on delete cascade
)
    comment '开发工具字段配置表' collate = utf8mb4_unicode_ci;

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
    id              int auto_increment comment '任务ID'
        primary key,
    job_name        varchar(64)                            not null comment '任务名称',
    job_group       varchar(64)  default 'DEFAULT'         not null comment '任务组名',
    invoke_target   varchar(256)                           not null comment '调用目标',
    job_params      varchar(500) default ''                null comment '任务参数',
    cron_expression varchar(255) default ''                null comment 'cron执行表达式',
    misfire_policy  tinyint      default 3                 null comment '计划执行错误策略（1立即执行 2执行一次 3放弃执行）',
    concurrent      tinyint      default 1                 null comment '是否并发执行（0允许 1禁止）',
    status          tinyint      default 0                 null comment '状态（0正常 1暂停）',
    remark          varchar(500) default ''                null comment '备注信息',
    created         datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by      bigint       default 0                 not null comment '创建者',
    updated         datetime     default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by      bigint       default 0                 null comment '更新者',
    version         bigint       default 0                 not null comment '乐观锁'
)
    comment '定时任务调度表';

create table ruan.job_log
(
    id             bigint auto_increment comment '任务日志ID'
        primary key,
    job_name       varchar(64)              not null comment '任务名称',
    job_group      varchar(64)              not null comment '任务组名',
    invoke_target  varchar(256)             not null comment '调用目标',
    job_params     varchar(500)  default '' null comment '任务参数',
    job_message    varchar(500)             null comment '日志信息',
    status         tinyint       default 0  null comment '执行状态（0正常 1失败）',
    exception_info varchar(2000) default '' null comment '异常信息',
    start_time     datetime                 null comment '开始时间',
    stop_time      datetime                 null comment '结束时间',
    cost_time      bigint        default 0  null comment '耗时(毫秒)',
    created        datetime                 not null comment '创建时间',
    created_by     bigint                   not null comment '创建者',
    updated        datetime                 null comment '更新时间',
    updated_by     bigint                   null comment '更新者',
    version        bigint        default 0  not null comment '乐观锁'
)
    comment '定时任务调度日志表';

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
    dept_id            bigint                  null comment '所属部门ID',
    position_id        bigint                  null comment '职位ID',
    real_name          varchar(50)             null comment '真实姓名',
    is_dept_leader     tinyint      default 0  null comment '是否部门主管：1是，0否',
    constraint uni_login_name
        unique (login_name)
)
    comment '账户' row_format = DYNAMIC;

create index idx_dept_id
    on ruan.sys_account (dept_id);

create index idx_position_id
    on ruan.sys_account (position_id);

create table ruan.sys_config
(
    id         bigint auto_increment comment '主键ID'
        primary key,
    module     varchar(50)      not null comment '模块',
    `group`    varchar(30)      null comment '配置组',
    code       varchar(50)      not null comment '键',
    value      varchar(100)     not null comment '值',
    remark     varchar(200)     null comment '描述',
    created    datetime         not null comment '创建时间',
    created_by bigint           null comment '创建人ID',
    updated    datetime         not null comment '更新时间',
    updated_by bigint           null comment '更新人ID',
    version    bigint default 0 not null comment '版本号',
    constraint uk_key
        unique (code)
)
    comment '系统配置表' collate = utf8mb4_unicode_ci;

create index idx_created
    on ruan.sys_config (created);

create table ruan.sys_data_permission
(
    id              bigint auto_increment comment 'ID'
        primary key,
    account_id      bigint            not null comment '账户ID',
    data_type       varchar(50)       not null comment '数据类型（如：order, task等）',
    data_id         bigint            not null comment '数据ID',
    permission_type tinyint default 1 null comment '权限类型：1查看，2编辑，3删除',
    assigned_by     bigint            null comment '分配人ID',
    assigned_time   datetime          null comment '分配时间',
    expire_time     datetime          null comment '过期时间',
    status          tinyint default 1 null comment '状态：1有效，0无效',
    created         datetime          null comment '创建时间',
    created_by      bigint            null comment '创建人',
    updated         datetime          null comment '更新时间',
    updated_by      bigint            null comment '更新人',
    version         int     default 0 null comment '版本号',
    constraint sys_data_permission_ibfk_1
        foreign key (account_id) references ruan.sys_account (id)
            on delete cascade
)
    comment '数据权限表';

create index idx_account_data
    on ruan.sys_data_permission (account_id, data_type, data_id);

create index idx_assigned_by
    on ruan.sys_data_permission (assigned_by);

create table ruan.sys_dept
(
    id                bigint auto_increment comment '部门ID'
        primary key,
    dept_name         varchar(50)       not null comment '部门名称',
    parent_id         bigint  default 0 null comment '父部门ID：0表示顶级部门',
    dept_code         varchar(50)       null comment '部门编码',
    dept_level        int     default 1 null comment '部门层级：1为顶级',
    dept_path         varchar(500)      null comment '部门路径：如：1,2,3',
    leader_account_id bigint            null comment '部门主管账户ID',
    phone             varchar(20)       null comment '联系电话',
    email             varchar(50)       null comment '邮箱',
    status            tinyint default 1 null comment '状态：1正常，0停用',
    sort_order        int     default 0 null comment '显示顺序',
    created           datetime          null comment '创建时间',
    created_by        bigint            null comment '创建人',
    updated           datetime          null comment '更新时间',
    updated_by        bigint            null comment '更新人',
    version           int     default 0 null comment '版本号',
    constraint dept_code
        unique (dept_code)
)
    comment '部门表';

create index idx_dept_code
    on ruan.sys_dept (dept_code);

create index idx_leader_account_id
    on ruan.sys_dept (leader_account_id);

create index idx_parent_id
    on ruan.sys_dept (parent_id);

create table ruan.sys_dict
(
    id          bigint auto_increment comment '字典ID'
        primary key,
    dict_name   varchar(100)                       not null comment '字典名称',
    dict_code   varchar(40)                        not null comment '字典标识',
    description varchar(500)                       null comment '字典描述',
    created     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by  bigint                             null comment '创建人ID',
    updated     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by  bigint                             null comment '更新人ID',
    version     bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_dict_type
        unique (dict_code)
)
    comment '字典表' collate = utf8mb4_unicode_ci;

create index idx_dict_type
    on ruan.sys_dict (dict_code);

create table ruan.sys_dict_data
(
    id         bigint auto_increment comment '字典数据ID'
        primary key,
    dict_code  varchar(100)                       not null comment '字典标识',
    dict_label varchar(100)                       not null comment '字典标签',
    dict_value varchar(100)                       not null comment '字典键值',
    parent_id  bigint   default 0                 null comment '上级ID：0表示顶级',
    sort_order int      default 0                 not null comment '显示顺序',
    tag_color  varchar(100)                       null comment '标签颜色',
    remark     varchar(500)                       null comment '备注',
    created    datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    created_by bigint                             null comment '创建人ID',
    updated    datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    updated_by bigint                             null comment '更新人ID',
    version    bigint   default 0                 not null comment '乐观锁版本号',
    constraint uk_dict_type_value
        unique (dict_code, dict_value)
)
    comment '字典数据表' collate = utf8mb4_unicode_ci;

create index idx_dict_type
    on ruan.sys_dict_data (dict_code);

create index idx_parent_id
    on ruan.sys_dict_data (parent_id);

create index idx_sort_order
    on ruan.sys_dict_data (sort_order);

create table ruan.sys_login_log
(
    id         bigint auto_increment comment '主键'
        primary key,
    account_id bigint          null comment '账号ID',
    login_name varchar(64)     not null comment '登录账号',
    login_ip   varchar(50)     null comment '登录IP',
    login_time datetime        not null comment '登录时间',
    status     int             not null comment '登录状态',
    message    varchar(126)    null comment '描述信息',
    user_agent varchar(500)    null comment '用户代理',
    created    datetime        not null comment '创建时间',
    created_by bigint          not null comment '创建者',
    updated    datetime        null comment '修改时间',
    updated_by bigint          null comment '修改者',
    version    bigint unsigned not null comment '乐观锁'
)
    comment '登录日志表';

create table ruan.sys_menu
(
    id              bigint auto_increment comment '菜单ID'
        primary key,
    menu_name       varchar(50)       not null comment '菜单名称',
    menu_code       varchar(100)      null comment '菜单编码',
    parent_id       bigint  default 0 null comment '父菜单ID:0表示顶级菜单',
    menu_type       tinyint default 1 null comment '菜单类型：1目录，2菜单，3按钮',
    path            varchar(200)      null comment '路由路径',
    component       varchar(200)      null comment '组件路径',
    redirect        varchar(200)      null comment '重定向路径',
    icon            varchar(50)       null comment '图标',
    title           varchar(50)       null comment '菜单标题',
    is_hidden       tinyint default 0 null comment '是否隐藏：1隐藏，0显示',
    is_cache        tinyint default 1 null comment '是否缓存：1缓存，0不缓存',
    is_affix        tinyint default 0 null comment '是否固定：1固定，0不固定',
    permission_code varchar(100)      null comment '权限标识',
    sort_order      int     default 0 null comment '显示顺序',
    status          tinyint default 1 null comment '状态：1正常，0停用',
    created         datetime          null comment '创建时间',
    created_by      bigint            null comment '创建人',
    updated         datetime          null comment '更新时间',
    updated_by      bigint            null comment '更新人',
    version         int     default 0 null comment '版本号',
    constraint menu_code
        unique (menu_code)
)
    comment '菜单表';

create index idx_menu_code
    on ruan.sys_menu (menu_code);

create index idx_parent_id
    on ruan.sys_menu (parent_id);

create index idx_permission_code
    on ruan.sys_menu (permission_code);

create table ruan.sys_permission
(
    id              bigint auto_increment comment '权限ID'
        primary key,
    permission_name varchar(50)       not null comment '权限名称',
    permission_code varchar(100)      null comment '权限编码',
    permission_type tinyint default 3 null comment '权限类型：3接口权限',
    resource_url    varchar(200)      null comment '资源URL',
    request_method  varchar(10)       null comment '请求方法：GET,POST,PUT,DELETE等',
    description     varchar(200)      null comment '权限描述',
    sort_order      int     default 0 null comment '显示顺序',
    status          tinyint default 1 null comment '状态：1正常，0停用',
    created         datetime          null comment '创建时间',
    created_by      bigint            null comment '创建人',
    updated         datetime          null comment '更新时间',
    updated_by      bigint            null comment '更新人',
    version         int     default 0 null comment '版本号',
    constraint permission_code
        unique (permission_code)
)
    comment '权限表';

create index idx_permission_code
    on ruan.sys_permission (permission_code);

create index idx_resource_url
    on ruan.sys_permission (resource_url);

create table ruan.sys_position
(
    id             bigint auto_increment comment '职位ID'
        primary key,
    position_name  varchar(50)       not null comment '职位名称',
    position_code  varchar(50)       null comment '职位编码',
    position_level int     default 1 null comment '职位级别，数字越大级别越高',
    description    varchar(200)      null comment '职位描述',
    status         tinyint default 1 null comment '状态：1正常，0停用',
    sort_order     int     default 0 null comment '显示顺序',
    created        datetime          null comment '创建时间',
    created_by     bigint            null comment '创建人',
    updated        datetime          null comment '更新时间',
    updated_by     bigint            null comment '更新人',
    version        int     default 0 null comment '版本号',
    constraint position_code
        unique (position_code)
)
    comment '职位表';

create index idx_position_code
    on ruan.sys_position (position_code);

create table ruan.sys_role
(
    id          bigint auto_increment comment '角色ID'
        primary key,
    role_name   varchar(50)       not null comment '角色名称',
    role_code   varchar(50)       null comment '角色编码',
    description varchar(200)      null comment '角色描述',
    data_scope  tinyint default 1 null comment '数据权限范围：1全部，2本部门及下级，3本部门，4仅本人',
    status      tinyint default 1 null comment '状态：1正常，0停用',
    sort_order  int     default 0 null comment '显示顺序',
    created     datetime          null comment '创建时间',
    created_by  bigint            null comment '创建人',
    updated     datetime          null comment '更新时间',
    updated_by  bigint            null comment '更新人',
    version     int     default 0 null comment '版本号',
    constraint role_code
        unique (role_code)
)
    comment '角色表';

create table ruan.sys_account_role
(
    id         bigint auto_increment comment 'ID'
        primary key,
    account_id bigint        not null comment '账户ID',
    role_id    bigint        not null comment '角色ID',
    created    datetime      null comment '创建时间',
    created_by bigint        null comment '创建人',
    updated    datetime      null comment '更新时间',
    updated_by bigint        null comment '更新人',
    version    int default 0 null comment '版本号',
    constraint uk_account_role
        unique (account_id, role_id),
    constraint sys_account_role_ibfk_1
        foreign key (account_id) references ruan.sys_account (id)
            on delete cascade,
    constraint sys_account_role_ibfk_2
        foreign key (role_id) references ruan.sys_role (id)
            on delete cascade
)
    comment '账户角色关联表';

create index role_id
    on ruan.sys_account_role (role_id);

create index idx_role_code
    on ruan.sys_role (role_code);

create table ruan.sys_role_menu
(
    id         bigint auto_increment comment 'ID'
        primary key,
    role_id    bigint        not null comment '角色ID',
    menu_id    bigint        not null comment '菜单ID',
    created    datetime      null comment '创建时间',
    created_by bigint        null comment '创建人',
    updated    datetime      null comment '更新时间',
    updated_by bigint        null comment '更新人',
    version    int default 0 null comment '版本号',
    constraint uk_role_menu
        unique (role_id, menu_id),
    constraint sys_role_menu_ibfk_1
        foreign key (role_id) references ruan.sys_role (id)
            on delete cascade,
    constraint sys_role_menu_ibfk_2
        foreign key (menu_id) references ruan.sys_menu (id)
            on delete cascade
)
    comment '角色菜单关联表';

create index menu_id
    on ruan.sys_role_menu (menu_id);

create table ruan.sys_role_permission
(
    id            bigint auto_increment comment 'ID'
        primary key,
    role_id       bigint        not null comment '角色ID',
    permission_id bigint        not null comment '权限ID',
    created       datetime      null comment '创建时间',
    created_by    bigint        null comment '创建人',
    updated       datetime      null comment '更新时间',
    updated_by    bigint        null comment '更新人',
    version       int default 0 null comment '版本号',
    constraint uk_role_permission
        unique (role_id, permission_id),
    constraint sys_role_permission_ibfk_1
        foreign key (role_id) references ruan.sys_role (id)
            on delete cascade,
    constraint sys_role_permission_ibfk_2
        foreign key (permission_id) references ruan.sys_permission (id)
            on delete cascade
)
    comment '角色权限关联表';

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
VALUES (2, 'binance_account', 'Binance账户表', 'business', 'com.ruanzh.business', 'BinanceAccount', 'Binance账户表', 0,
        null, null, null, '2026-01-04 18:46:09', 31, '2026-01-04 18:46:09', null, 0);
INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
VALUES (3, 'sys_menu', '菜单表', 'system', 'com.ruanzh.sys', 'SysMenu', '菜单管理', 1, 'parent_id', 'menu_name', 'id',
        '2026-01-19 10:56:48', 31, '2026-01-19 13:42:51', 31, 2);
INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
VALUES (4, 'sys_dept', '部门表', 'system', 'com.ruanzh.sys', 'SysDept', '部门管理', 1, 'parent_id', 'dept_name', 'id',
        '2026-01-28 13:38:59', 31, '2026-01-28 13:42:16', 31, 2);
INSERT INTO ruan.dev_table_config (id, table_name, table_comment, module_name, package_name, class_name, function_name,
                                   is_tree, tree_node_field, tree_name_field, tree_code_field, created, created_by,
                                   updated, updated_by, version)
VALUES (5, 'sys_account', '账户', 'system', 'com.ruanzh.sys', 'SysAccount', '账户', 0, '', '', '',
        '2026-01-28 22:38:58', 31, '2026-01-28 22:39:08', 31, 1);

INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (14, 2, 'id', 'BIGINT', 19, 0, null, '主键', 1, 'id', 'Long', '主键', '主键', 1, 'number', 1, 0, 1, 1, 0, null,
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
VALUES (15, 2, 'account_name', 'VARCHAR', 50, 0, null, '账户名称', 0, 'accountName', 'String', '账户名称', '账户名称',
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
VALUES (16, 2, 'mobile', 'VARCHAR', 20, 1, null, '绑定手机号', 0, 'mobile', 'String', '绑定手机号', '绑定手机号', 3,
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
VALUES (17, 2, 'email', 'VARCHAR', 100, 1, null, '绑定邮箱', 0, 'email', 'String', '绑定邮箱', '绑定邮箱', 4, 'email',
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
VALUES (18, 2, 'api_key', 'VARCHAR', 200, 0, null, 'Binance API Key', 0, 'apiKey', 'String', 'Binance API Key',
        'Binance API Key', 5, 'input', 1, 1, 1, 0, 1, null, 200, null, null, null, null, 0, 'like', 1, 150, 0, null,
        null, null, null, null, '2026-01-04 18:46:09', 31, '2026-01-04 21:24:53', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (19, 2, 'secret_key', 'VARCHAR', 200, 0, null, 'Binance Secret Key(加密存储)', 0, 'secretKey', 'String',
        'Binance Secret Key(加密存储)', 'Binance Secret Key(加密存储)', 6, 'input', 1, 1, 1, 0, 1, null, 200, null,
        null, null, null, 0, 'like', 1, 150, 0, null, null, null, null, null, '2026-01-04 18:46:09', 31,
        '2026-01-04 21:24:55', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (20, 2, 'is_active', 'TINYINT', 3, 0, '1', '是否启用', 0, 'isActive', 'Integer', '是否启用', '是否启用', 7,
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
VALUES (21, 2, 'remark', 'VARCHAR', 500, 1, null, '备注', 0, 'remark', 'String', '备注', '备注', 8, 'input', 1, 1, 0, 0,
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
VALUES (22, 2, 'created', 'DATETIME', 19, 0, 'CURRENT_TIMESTAMP', '创建时间', 0, 'created', 'LocalDateTime', '创建时间',
        '创建时间', 9, 'datetime', 1, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, null,
        null, null, null, null, '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (23, 2, 'created_by', 'BIGINT', 19, 1, null, '创建人ID', 0, 'createdBy', 'Long', '创建人ID', '创建人ID', 10,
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
VALUES (24, 2, 'updated', 'DATETIME', 19, 0, 'CURRENT_TIMESTAMP', '更新时间', 0, 'updated', 'LocalDateTime', '更新时间',
        '更新时间', 11, 'datetime', 1, 0, 1, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 1, null,
        null, null, null, null, '2026-01-04 18:46:09', 31, '2026-01-28 17:49:31', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (25, 2, 'updated_by', 'BIGINT', 19, 1, null, '更新人ID', 0, 'updatedBy', 'Long', '更新人ID', '更新人ID', 12,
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
VALUES (26, 2, 'version', 'BIGINT', 19, 0, '0', '乐观锁版本号', 0, 'version', 'Long', '版本号', '乐观锁版本号', 13,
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
VALUES (27, 3, 'id', 'BIGINT', 19, 0, '', '菜单ID', 1, 'id', 'Long', '菜单ID', '菜单ID', 1, 'number', 1, 0, 1, 1, 0,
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
VALUES (28, 3, 'menu_name', 'VARCHAR', 50, 0, null, '菜单名称', 0, 'menuName', 'String', '菜单名称', '菜单名称', 2,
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
VALUES (29, 3, 'menu_code', 'VARCHAR', 100, 1, null, '菜单编码', 0, 'menuCode', 'String', '菜单编码', '菜单编码', 3,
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
VALUES (30, 3, 'parent_id', 'BIGINT', 19, 1, '0', '父菜单ID:0表示顶级菜单', 0, 'parentId', 'Long', '上级菜单',
        '父菜单ID:0表示顶级菜单', 4, 'tree-select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 150,
        0, '', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-28 13:24:26', 31, 3);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (31, 3, 'menu_type', 'TINYINT', 3, 1, '2', '菜单类型：1目录，2菜单，3按钮', 0, 'menuType', 'Integer', '菜单类型',
        '菜单类型：1目录，2菜单，3按钮', 5, 'select', 1, 1, 1, 0, 0, null, null, null, null, null, null, 1, 'eq', 1, 100,
        0, 'sys_menu_menu_type', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-28 12:15:50', 31, 4);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (32, 3, 'path', 'VARCHAR', 200, 1, '', '路由路径', 0, 'path', 'String', '路由路径', '路由路径', 6, 'input', 0, 1,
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
VALUES (33, 3, 'component', 'VARCHAR', 200, 1, '', '组件路径', 0, 'component', 'String', '组件路径', '组件路径', 7,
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
VALUES (34, 3, 'redirect', 'VARCHAR', 200, 1, '', '重定向路径', 0, 'redirect', 'String', '重定向路径', '重定向路径', 8,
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
VALUES (35, 3, 'icon', 'VARCHAR', 50, 1, '', '图标', 0, 'icon', 'String', '图标', '图标', 9, 'icon', 1, 1, 1, 0, 0,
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
VALUES (37, 3, 'is_hidden', 'TINYINT', 3, 1, '0', '是否隐藏：1隐藏，0显示', 0, 'isHidden', 'Integer', '是否隐藏',
        '是否隐藏：1隐藏，0显示', 11, 'select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0,
        'YES_NO', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-27 14:24:21', 31, 3);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (38, 3, 'is_cache', 'TINYINT', 3, 1, '0', '是否缓存：1缓存，0不缓存', 0, 'isCache', 'Integer', '是否缓存',
        '是否缓存：1缓存，0不缓存', 12, 'select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 0, 150, 0,
        'YES_NO', null, null, null, null, '2026-01-19 10:56:48', 31, '2026-01-28 12:16:30', 31, 4);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (40, 3, 'permission_code', 'VARCHAR', 100, 1, '', '权限标识', 0, 'permissionCode', 'String', '权限标识',
        '权限标识', 14, 'input', 0, 1, 0, 0, 0, null, 100, null, null, null, null, 1, 'like', 1, 150, 0, '', null, null,
        null, null, '2026-01-19 10:56:48', 31, '2026-01-24 11:55:25', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (41, 3, 'sort_order', 'INT', 10, 1, '0', '显示顺序', 0, 'sortOrder', 'Integer', '显示顺序', '显示顺序', 15,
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
VALUES (43, 3, 'created', 'DATETIME', 19, 1, '', '创建时间', 0, 'created', 'LocalDateTime', '创建时间', '创建时间', 17,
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
VALUES (44, 3, 'created_by', 'BIGINT', 19, 1, null, '创建人', 0, 'createdBy', 'Long', '创建人', '创建人', 18, 'number',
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
VALUES (45, 3, 'updated', 'DATETIME', 19, 1, '', '更新时间', 0, 'updated', 'LocalDateTime', '更新时间', '更新时间', 19,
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
VALUES (46, 3, 'updated_by', 'BIGINT', 19, 1, null, '更新人', 0, 'updatedBy', 'Long', '更新人', '更新人', 20, 'number',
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
VALUES (47, 3, 'version', 'INT', 10, 1, '0', '版本号', 0, 'version', 'Integer', '版本号', '版本号', 21, 'number', 1, 0,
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
VALUES (48, 4, 'id', 'BIGINT', 19, 0, null, '部门ID', 1, 'id', 'Long', '部门ID', '部门ID', 1, 'number', null, 0, 1, 1,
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
VALUES (49, 4, 'dept_name', 'VARCHAR', 50, 0, null, '部门名称', 0, 'deptName', 'String', '部门名称', '部门名称', 2,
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
VALUES (50, 4, 'parent_id', 'BIGINT', 19, 1, '0', '父部门ID：0表示顶级部门', 0, 'parentId', 'Long', '上级部门',
        '父部门ID：0表示顶级部门', 3, 'tree-select', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150,
        0, '', null, null, null, null, '2026-01-28 13:38:59', 31, '2026-01-28 13:40:07', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (51, 4, 'dept_code', 'VARCHAR', 50, 1, '', '部门编码', 0, 'deptCode', 'String', '部门编码', '部门编码', 4,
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
VALUES (52, 4, 'dept_level', 'INT', 10, 1, '1', '部门层级：1为顶级', 0, 'deptLevel', 'Integer', '部门层级',
        '部门层级：1为顶级', 5, 'number', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, '',
        null, null, null, null, '2026-01-28 13:38:59', 31, '2026-01-28 18:00:37', 31, 2);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (53, 4, 'dept_path', 'VARCHAR', 500, 1, '', '部门路径：如：1,2,3', 0, 'deptPath', 'String', '部门路径',
        '部门路径：如：1,2,3', 6, 'input', 1, 1, 0, 0, 0, null, 500, null, null, null, null, 0, 'like', 1, 200, 0, '',
        null, null, null, null, '2026-01-28 13:38:59', 31, '2026-01-28 13:40:30', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (54, 4, 'leader_account_id', 'BIGINT', 19, 1, '', '部门主管账户ID', 0, 'leaderAccountId', 'Long', '部门主管',
        '部门主管', 7, 'number', 1, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, '', null, null,
        null, null, '2026-01-28 13:38:59', 31, '2026-01-28 13:40:42', 31, 1);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (55, 4, 'phone', 'VARCHAR', 20, 1, null, '联系电话', 0, 'phone', 'String', '联系电话', '联系电话', 8, 'phone',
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
VALUES (56, 4, 'email', 'VARCHAR', 50, 1, null, '邮箱', 0, 'email', 'String', '邮箱', '邮箱', 9, 'email', null, 1, 0, 0,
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
VALUES (57, 4, 'status', 'TINYINT', 3, 1, '1', '状态：1正常，0停用', 0, 'status', 'Integer', '状态', '状态：1正常，0停用',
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
VALUES (58, 4, 'sort_order', 'INT', 10, 1, '0', '显示顺序', 0, 'sortOrder', 'Integer', '显示顺序', '显示顺序', 11,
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
VALUES (59, 4, 'created', 'DATETIME', 19, 1, '', '创建时间', 0, 'created', 'LocalDateTime', '创建时间', '创建时间', 12,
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
VALUES (60, 4, 'created_by', 'BIGINT', 19, 1, '', '创建人', 0, 'createdBy', 'Long', '创建人', '创建人', 13, 'number', 1,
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
VALUES (61, 4, 'updated', 'DATETIME', 19, 1, '', '更新时间', 0, 'updated', 'LocalDateTime', '更新时间', '更新时间', 14,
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
VALUES (62, 4, 'updated_by', 'BIGINT', 19, 1, '', '更新人', 0, 'updatedBy', 'Long', '更新人', '更新人', 15, 'number', 1,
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
VALUES (63, 4, 'version', 'INT', 10, 1, '0', '版本号', 0, 'version', 'Integer', '版本号', '版本号', 16, 'number', 1, 0,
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
VALUES (64, 5, 'id', 'BIGINT', 19, 0, null, '主键', 1, 'id', 'Long', '主键', '主键', 1, 'number', null, 0, 1, 1, 0,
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
VALUES (65, 5, 'login_name', 'VARCHAR', 64, 0, null, '登录账号', 0, 'loginName', 'String', '登录账号', '登录账号', 2,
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
VALUES (66, 5, 'password', 'VARCHAR', 128, 1, null, '密码', 0, 'password', 'String', '密码', '密码', 3, 'password',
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
VALUES (67, 5, 'account_type', 'TINYINT', 3, 0, '0', '账户类型', 0, 'accountType', 'Integer', '账户类型', '账户类型', 4,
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
VALUES (68, 5, 'nickname', 'VARCHAR', 128, 1, '', '昵称', 0, 'nickname', 'String', '昵称', '昵称', 5, 'input', null, 1,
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
VALUES (69, 5, 'mobile', 'VARCHAR', 32, 1, '', '手机电话', 0, 'mobile', 'String', '手机电话', '手机电话', 6, 'phone',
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
VALUES (70, 5, 'email', 'VARCHAR', 64, 1, '', '邮件', 0, 'email', 'String', '邮件', '邮件', 7, 'email', null, 1, 0, 0,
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
VALUES (71, 5, 'avatar', 'VARCHAR', 256, 1, '', '账户头像', 0, 'avatar', 'String', '账户头像', '账户头像', 8, 'input',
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
VALUES (72, 5, 'data_scope', 'INT', 10, 1, '1', '数据权限类型', 0, 'dataScope', 'Integer', '数据权限类型',
        '数据权限类型', 9, 'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'eq', 1, 150, 0, null,
        null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (73, 5, 'status', 'TINYINT', 3, 0, '0', '数据状态', 0, 'status', 'Integer', '数据状态', '数据状态', 10, 'select',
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
VALUES (74, 5, 'remark', 'VARCHAR', 255, 1, '', '备注', 0, 'remark', 'String', '备注', '备注', 11, 'input', null, 1, 0,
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
VALUES (75, 5, 'activation_token', 'VARCHAR', 64, 1, null, '激活链接', 0, 'activationToken', 'String', '激活链接',
        '激活链接', 12, 'input', null, 1, 0, 0, 0, null, 64, null, null, null, null, 0, 'like', 1, 150, 0, null, null,
        null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (76, 5, 'activation_expired', 'DATETIME', 19, 1, null, '过期时间', 0, 'activationExpired', 'LocalDateTime',
        '过期时间', '过期时间', 13, 'datetime', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1,
        160, 0, null, null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (77, 5, 'activation_date', 'DATETIME', 19, 1, null, '激活时间', 0, 'activationDate', 'LocalDateTime', '激活时间',
        '激活时间', 14, 'datetime', null, 1, 0, 0, 0, null, null, null, null, null, null, 0, 'between', 1, 160, 0, null,
        null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);
INSERT INTO ruan.dev_column_config (id, config_id, column_name, column_type, column_length, is_nullable, column_default,
                                    column_comment, is_primary_key, java_field_name, java_type, field_label,
                                    field_description, sort_order, form_type, is_default_show, is_editable, is_required,
                                    is_readonly, is_ignored, min_length, max_length, min_value, max_value,
                                    regex_pattern, validation_message, is_query_field, query_type, is_list_show,
                                    list_width, is_sortable, dict_code, custom_options, options_api_url,
                                    option_label_field, option_value_field, created, created_by, updated, updated_by,
                                    version)
VALUES (78, 5, 'created', 'DATETIME', 19, 0, null, '创建时间', 0, 'created', 'LocalDateTime', '创建时间', '创建时间',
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
VALUES (79, 5, 'created_by', 'BIGINT', 19, 0, null, '创建者', 0, 'createdBy', 'Long', '创建者', '创建者', 16, 'number',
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
VALUES (80, 5, 'updated', 'DATETIME', 19, 1, null, '修改时间', 0, 'updated', 'LocalDateTime', '修改时间', '修改时间',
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
VALUES (81, 5, 'updated_by', 'BIGINT', 19, 1, null, '修改者', 0, 'updatedBy', 'Long', '修改者', '修改者', 18, 'number',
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
VALUES (82, 5, 'version', 'BIGINT', 19, 0, null, '乐观锁', 0, 'version', 'Long', '乐观锁', '乐观锁', 19, 'number', null,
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
VALUES (83, 5, 'dept_id', 'BIGINT', 19, 1, null, '所属部门ID', 0, 'deptId', 'Long', '所属部门ID', '所属部门ID', 20,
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
VALUES (84, 5, 'position_id', 'BIGINT', 19, 1, null, '职位ID', 0, 'positionId', 'Long', '职位ID', '职位ID', 21,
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
VALUES (85, 5, 'real_name', 'VARCHAR', 50, 1, null, '真实姓名', 0, 'realName', 'String', '真实姓名', '真实姓名', 22,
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
VALUES (86, 5, 'is_dept_leader', 'TINYINT', 3, 1, '0', '是否部门主管：1是，0否', 0, 'isDeptLeader', 'Integer',
        '是否部门主管', '是否部门主管：1是，0否', 23, 'number', null, 1, 0, 0, 0, null, null, null, null, null, null, 0,
        'eq', 1, 150, 0, null, null, null, null, null, '2026-01-28 22:38:59', 31, '2026-01-28 22:38:59', null, 0);

INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (62, 'dev', 'code-generator', 'author', 'ruanzh', '代码生成器作者', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (63, 'dev', 'code-generator', 'packageName', 'com.ruanzh', '包名', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (64, 'dev', 'code-generator', 'entityBase', 'com.ruanzh.commons.entity.BaseEntity', '实体基类',
        '2026-01-08 02:48:14', 31, '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (65, 'dev', 'code-generator', 'backendRootDir', 'ruan-modules', '后端根目录', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (66, 'dev', 'code-generator', 'entityPath', 'entity', '实体类路径', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (67, 'dev', 'code-generator', 'mapperPath', 'dao', 'Mapper路径', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (68, 'dev', 'code-generator', 'servicePath', 'service', 'Service路径', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (69, 'dev', 'code-generator', 'controllerPath', 'controller', 'Controller路径', '2026-01-08 02:48:14', 31,
        '2026-01-08 02:48:14', null, 0);
INSERT INTO ruan.sys_config (id, module, `group`, code, value, remark, created, created_by, updated, updated_by,
                             version)
VALUES (70, 'dev', 'code-generator', 'frontendRootDir', 'ruan-frontend/src/modules', '前端根目录',
        '2026-01-08 02:48:14', 31, '2026-01-08 02:48:14', null, 0);

INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (19, '本部', 0, 'DEPT001', 1, '', 0, '', '', 1, 0, '2026-01-28 22:37:14', 31, '2026-01-28 22:37:14', null, 0);
INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (20, '技术部', 19, 'DEPT001001', 2, '19,', 0, '', '', 1, 0, '2026-01-28 22:37:22', 31, '2026-01-28 22:37:22',
        null, 0);
INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (21, '人事部', 19, 'DEPT001002', 2, '19,', 0, '', '', 1, 0, '2026-01-28 22:37:31', 31, '2026-01-28 22:37:31',
        null, 0);
INSERT INTO ruan.sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, leader_account_id, phone, email,
                           status, sort_order, created, created_by, updated, updated_by, version)
VALUES (22, '海沧', 0, 'DEPT002', 1, '', 0, '', '', 1, 0, '2026-01-28 22:37:46', 31, '2026-01-28 22:37:46', null, 0);

INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (12, '账户类型', 'sys_account_type', '', '2025-12-27 01:05:23', 31, '2025-12-27 01:05:23', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (13, '账户状态', 'sys_account_status', '', '2025-12-27 01:08:18', 31, '2025-12-27 01:08:18', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (14, '账户数据权限', 'sys_account_data_scope', '', '2025-12-27 01:08:47', 31, '2025-12-27 01:08:47', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (15, '系统模块', 'system_module', '', '2025-12-29 15:58:54', 31, '2025-12-29 15:59:20', 31, 1);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (16, '是否', 'YES_NO', '', '2026-01-02 23:34:31', 31, '2026-01-02 23:34:31', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (17, '菜单类型', 'sys_menu_menu_type', 'sys_menu表menu_type字段的数据字典', '2026-01-23 02:02:36', 31,
        '2026-01-23 02:02:36', null, 0);
INSERT INTO ruan.sys_dict (id, dict_name, dict_code, description, created, created_by, updated, updated_by, version)
VALUES (18, '账户类型', 'sys_account_account_type', 'sys_account表account_type字段的数据字典', '2026-01-29 08:57:49',
        31, '2026-01-29 08:57:49', null, 0);

INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (66, 'sys_account_type', '管理员', '1', 0, 1, '', '', '2025-12-27 01:06:22', 31, '2025-12-27 01:14:51', 31, 1);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (67, 'sys_account_type', '普通账户', '2', 0, 2, '', '', '2025-12-27 01:06:57', 31, '2025-12-27 01:14:58', 31, 1);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (68, 'sys_account_status', '正常', '1', 0, 1, '', '', '2025-12-27 01:09:27', 31, '2025-12-27 01:09:27', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (69, 'sys_account_status', '冻结', '-1', 0, 2, '', '', '2025-12-27 01:09:45', 31, '2025-12-27 01:09:45', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (70, 'sys_account_data_scope', '全部数据', '1', 0, 1, '', '', '2025-12-27 01:12:16', 31, '2025-12-27 01:12:16',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (71, 'sys_account_data_scope', '部门数据', '2', 0, 2, '', '', '2025-12-27 01:12:32', 31, '2025-12-27 01:12:32',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (72, 'sys_account_data_scope', '个人数据', '3', 0, 3, '', '', '2025-12-27 01:12:47', 31, '2025-12-27 01:12:47',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (73, 'sys_account_data_scope', '自定义数据', '4', 0, 4, '', '', '2025-12-27 01:13:05', 31, '2025-12-27 01:13:05',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (74, 'system_module', '系统模块', 'system', 0, 1, '', '', '2025-12-29 16:01:30', 31, '2025-12-29 16:01:30', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (75, 'system_module', '任务模块', 'job', 0, 2, '', '', '2025-12-29 16:03:26', 31, '2025-12-29 16:03:26', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (76, 'system_module', '开发模块', 'dev', 0, 3, '', '', '2025-12-29 16:04:04', 31, '2025-12-29 16:04:04', null,
        0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (77, 'system_module', '消息模块', 'message', 0, 4, '', '', '2025-12-29 16:06:33', 31, '2025-12-29 16:06:33',
        null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (78, 'YES_NO', '否', '0', 0, 1, '', '', '2026-01-02 23:34:57', 31, '2026-01-02 23:34:57', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (79, 'YES_NO', '是', '1', 0, 1, '', '', '2026-01-02 23:35:09', 31, '2026-01-02 23:35:09', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (80, 'sys_menu_menu_type', '目录', '1', 0, 1, '', '', '2026-01-24 10:39:33', 31, '2026-01-24 10:39:33', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (81, 'sys_menu_menu_type', '菜单', '2', 0, 2, '', '', '2026-01-24 10:39:52', 31, '2026-01-24 10:39:52', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (82, 'sys_menu_menu_type', '按钮', '3', 0, 3, '', '', '2026-01-24 10:40:05', 31, '2026-01-24 10:40:05', null, 0);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (83, 'sys_account_account_type', '管理员', '1', 0, 1, '', '', '2026-01-29 08:59:10', 31, '2026-01-29 08:59:37',
        31, 1);
INSERT INTO ruan.sys_dict_data (id, dict_code, dict_label, dict_value, parent_id, sort_order, tag_color, remark,
                                created, created_by, updated, updated_by, version)
VALUES (84, 'sys_account_account_type', '普通账户', '2', 0, 2, '', '', '2026-01-29 08:59:29', 31, '2026-01-29 08:59:29',
        null, 0);

INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (1, '首页', 'dashboard', 0, 2, '/dashboard', '/dashboard/page', null, 'Home', '首页', 0, 1, 1, 'dashboard:view',
        1, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (2, '系统管理', 'system', 0, 1, '/system', null, '/system/account', 'Shield', '系统管理', 0, 1, 0, 'system:view',
        2, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (3, '开发工具', 'dev', 0, 1, '/dev', null, '/dev/tableConfig', 'Code', '开发工具', 0, 1, 0, 'dev:view', 3, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (11, '账户管理', 'system:account', 2, 2, '/system/account', '/system/account/page', null, 'Users', '账户管理', 0,
        1, 0, 'system:account:view', 1, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (12, '角色管理', 'system:role', 2, 2, '/system/role', '/system/role/page', null, 'Shield', '角色管理', 0, 1, 0,
        'system:role:view', 2, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (13, '部门管理', 'system:dept', 2, 2, '/system/departments', '/system/departments/page', null, 'Building',
        '部门管理', 0, 1, 0, 'system:dept:view', 3, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (16, '字典管理', 'system:dict', 2, 2, '/system/dict', '/system/dict/page', null, 'Database', '字典管理', 0, 1, 0,
        'system:dict:view', 6, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (17, '字典数据', 'system:dictData', 2, 2, '/system/dictData', '/system/dictData/page', null, 'Database',
        '字典数据', 0, 1, 0, 'system:dictData:view', 7, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (18, '系统配置', 'system:config', 2, 2, '/system/config', '/system/config/page', null, 'Cog', '系统配置', 0, 1,
        0, 'system:config:view', 8, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (21, '生成配置', 'dev:tableConfig', 3, 2, '/dev/tableConfig', '/dev/tableConfig/page', '', 'Settings',
        '表格配置', 0, 1, 0, 'dev:tableConfig:view', 1, 1, '2026-01-19 10:34:37', 1, '2026-01-28 13:38:34', 31, 1);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (102, '组件展示', 'dev:components', 100, 2, '/dev/components', 'dev/components/index', null, 'component',
        '组件展示', 0, 1, 0, 'dev:components:view', 2, 1, '2026-01-27 11:44:35', 1, null, null, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (111, '新增账户', 'system:account:create', 11, 3, null, null, null, null, null, 1, 0, 0, 'system:account:create',
        1, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (112, '编辑账户', 'system:account:update', 11, 3, null, null, null, null, null, 1, 0, 0, 'system:account:update',
        2, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (113, '删除账户', 'system:account:delete', 11, 3, null, null, null, null, null, 1, 0, 0, 'system:account:delete',
        3, 1, '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (121, '新增角色', 'system:role:create', 12, 3, null, null, null, null, null, 1, 0, 0, 'system:role:create', 1, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (122, '编辑角色', 'system:role:update', 12, 3, null, null, null, null, null, 1, 0, 0, 'system:role:update', 2, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (123, '删除角色', 'system:role:delete', 12, 3, null, null, null, null, null, 1, 0, 0, 'system:role:delete', 3, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (141, '新增菜单', 'system:menu:create', 14, 3, null, null, null, null, null, 1, 0, 0, 'system:menu:create', 1, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (142, '编辑菜单', 'system:menu:update', 14, 3, null, null, null, null, null, 1, 0, 0, 'system:menu:update', 2, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (143, '删除菜单', 'system:menu:delete', 14, 3, null, null, null, null, null, 1, 0, 0, 'system:menu:delete', 3, 1,
        '2026-01-19 10:34:37', 1, '2026-01-19 10:34:37', 1, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (147, '菜单管理', 'system:sys_menu', 2, 2, '/system/sysMenu', '/system/sysMenu/page', null, 'Table', '菜单管理',
        0, null, null, 'system:sys_menu:view', 100, 1, '2026-01-19 13:44:34', 31, '2026-01-19 13:44:34', null, 0);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (148, '框架组件', '', 3, 2, '/dev/components', '/dev/components/page', '', 'Package', null, 0, 0, 0, '', 1, 1,
        '2026-01-27 11:46:37', 31, '2026-01-27 12:07:05', 31, 2);
INSERT INTO ruan.sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, redirect, icon, title,
                           is_hidden, is_cache, is_affix, permission_code, sort_order, status, created, created_by,
                           updated, updated_by, version)
VALUES (149, '部门管理', 'system:sys_dept', 2, 2, '/system/sysDept', '/system/sysDept/page', null, 'Folder', null, 0,
        null, null, 'system:sys_dept:view', 100, 1, '2026-01-28 13:41:34', 31, '2026-01-28 13:41:34', null, 0);

INSERT INTO ruan.binance_account (id, account_name, mobile, email, api_key, secret_key, is_active, remark, created,
                                  created_by, updated, updated_by, version)
VALUES (1, '微风', '18850300188', '', 'hzEkvrxL1GFnQGde5TErFEl56ofVvz1THfc5MDJsU3FQV1HBsXLVweGJaTH0Fc7f',
        '2fyAzSzwxsfwGWXAC8W8e2r2w6jNO73XQASN1L0goguuGahFl97EpyWUDmx2gKkh', 1, '', '2025-12-10 14:35:38', -1,
        '2025-12-10 16:38:21', null, 0);
