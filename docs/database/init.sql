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
    comment 'Binance账户表' engine = InnoDB;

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
    comment '账户余额表' engine = InnoDB;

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
    comment '理财余额表' engine = InnoDB;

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
    comment 'Binance资金账户余额表' engine = InnoDB;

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
    comment '合约余额表' engine = InnoDB;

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
    comment 'K线数据表' engine = InnoDB;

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
    comment 'Binance K线同步配置表' engine = InnoDB;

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
    comment '杠杆余额表' engine = InnoDB;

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
    comment '订单表' engine = InnoDB;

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
    comment '现货余额表' engine = InnoDB;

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
    comment '交易对信息表' engine = InnoDB;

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
    comment '成交记录表' engine = InnoDB;

create index idx_account_id
    on ruan.binance_trade (account_id);

create index idx_order_id
    on ruan.binance_trade (order_id);

create index idx_symbol
    on ruan.binance_trade (symbol);

create index idx_trade_time
    on ruan.binance_trade (trade_time);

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
    comment '定时任务调度表' engine = InnoDB;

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
    comment '定时任务调度日志表' engine = InnoDB;

create table ruan.qrtz_calendars
(
    SCHED_NAME    varchar(120) not null,
    CALENDAR_NAME varchar(200) not null,
    CALENDAR      blob         not null,
    primary key (SCHED_NAME, CALENDAR_NAME)
)
    engine = InnoDB;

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
)
    engine = InnoDB;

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
)
    engine = InnoDB;

create table ruan.qrtz_locks
(
    SCHED_NAME varchar(120) not null,
    LOCK_NAME  varchar(40)  not null,
    primary key (SCHED_NAME, LOCK_NAME)
)
    engine = InnoDB;

create table ruan.qrtz_paused_trigger_grps
(
    SCHED_NAME    varchar(120) not null,
    TRIGGER_GROUP varchar(200) not null,
    primary key (SCHED_NAME, TRIGGER_GROUP)
)
    engine = InnoDB;

create table ruan.qrtz_scheduler_state
(
    SCHED_NAME        varchar(120) not null,
    INSTANCE_NAME     varchar(200) not null,
    LAST_CHECKIN_TIME bigint       not null,
    CHECKIN_INTERVAL  bigint       not null,
    primary key (SCHED_NAME, INSTANCE_NAME)
)
    engine = InnoDB;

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
)
    engine = InnoDB;

create table ruan.qrtz_blob_triggers
(
    SCHED_NAME    varchar(120) not null,
    TRIGGER_NAME  varchar(200) not null,
    TRIGGER_GROUP varchar(200) not null,
    BLOB_DATA     blob         null,
    primary key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
    constraint qrtz_blob_triggers_ibfk_1
        foreign key (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) references ruan.qrtz_triggers (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
)
    engine = InnoDB;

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
)
    engine = InnoDB;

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
)
    engine = InnoDB;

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
)
    engine = InnoDB;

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
    comment '用户表' engine = InnoDB
                     row_format = DYNAMIC;

create index idx_dept_id
    on ruan.sys_account (dept_id);

create index idx_position_id
    on ruan.sys_account (position_id);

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
    comment '数据权限表' engine = InnoDB;

create index idx_account_data
    on ruan.sys_data_permission (account_id, data_type, data_id);

create index idx_assigned_by
    on ruan.sys_data_permission (assigned_by);

create table ruan.sys_dept
(
    id                bigint auto_increment comment '部门ID'
        primary key,
    dept_name         varchar(50)       not null comment '部门名称',
    parent_id         bigint  default 0 null comment '父部门ID，0表示顶级部门',
    dept_code         varchar(50)       null comment '部门编码',
    dept_level        int     default 1 null comment '部门层级，1为顶级',
    dept_path         varchar(500)      null comment '部门路径，如：1,2,3',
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
    comment '部门表' engine = InnoDB;

create index idx_dept_code
    on ruan.sys_dept (dept_code);

create index idx_leader_account_id
    on ruan.sys_dept (leader_account_id);

create index idx_parent_id
    on ruan.sys_dept (parent_id);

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
    created_by  bigint          not null comment '创建者',
    modified    datetime        null comment '修改时间',
    modified_by bigint          null comment '修改者',
    version     bigint unsigned not null comment '乐观锁'
)
    comment '登录日志表' engine = InnoDB;

create table ruan.sys_menu
(
    id              bigint auto_increment comment '菜单ID'
        primary key,
    menu_name       varchar(50)       not null comment '菜单名称',
    menu_code       varchar(100)      null comment '菜单编码',
    parent_id       bigint  default 0 null comment '父菜单ID，0表示顶级菜单',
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
    comment '菜单表' engine = InnoDB;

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
    comment '权限表' engine = InnoDB;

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
    comment '职位表' engine = InnoDB;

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
    comment '角色表' engine = InnoDB;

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
    comment '账户角色关联表' engine = InnoDB;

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
    comment '角色菜单关联表' engine = InnoDB;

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
    comment '角色权限关联表' engine = InnoDB;

create index permission_id
    on ruan.sys_role_permission (permission_id);

INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (23, 'rzh0001', '78dd9df3e24e7f33a83cd1eb7315e5401efe173790f84567f464ac9ead44cffb', 1, 'aruan', null, 'rzh0001@qq.com', null, null, 1, null, null, null, '2025-11-19 11:51:46', '2025-11-19 11:51:16', 1, '2025-11-20 17:54:01', 1, 7, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (24, 'rzh00011', null, 1, 'aruan', null, 'rzh00011@qq.com', null, null, 0, null, 'owOysDj6R4gX0yARQX5kqqx4380zuXaWYKVxMt85DUpXOSLLTXDtFf1PwxkDHMJS', '2025-11-27 15:41:57', null, '2025-11-26 15:41:56', 0, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (25, 'admin', '123456', 1, '?????', null, 'admin@ruanzh.com', null, null, 0, null, 'zUyD4ROWI3QhGyEKRdCpX6d5hgi03bZzffl69SeqZKVxGBPh4TxOtqzH4qHLpSj9', '2025-12-18 07:59:05', null, '2025-12-17 07:59:05', -1, null, null, 0, null, null, null, null);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (26, 'admin2', '123456', 1, '?????2', null, 'admin2@ruanzh.com', null, null, 0, null, 'AzXrJ0VhdXPKr0QDLPxtScjnYTfU4Hy7607lFVyWYKW0JNTqmZrtmG7yiiyzlvLK', '2025-12-18 08:00:20', null, '2025-12-17 08:00:20', -1, null, null, 0, null, null, null, null);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (28, 'newuser', '123456', 1, '???', null, 'newuser@ruanzh.com', null, null, 0, null, 'bEZCuRxbtbidvvcvX7uGUIA93vwnMU7I8XCnUrPUDHvjDOMYpIBH5qycCmz9zXLk', '2025-12-18 08:09:48', null, '2025-12-17 08:09:48', -1, null, null, 0, null, null, null, null);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (30, 'ruanzh11', '123456', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:29:21', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (31, 'ruanzh', '123123123312', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:30:52', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (32, '123', '123123', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:33:46', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (33, '234234', '2342341', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:35:01', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (34, '123123123', '12312312312', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:35:14', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (35, '123123', '123123', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:36:18', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (36, '142341234', '12341234', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:40:31', 23, null, null, 0, null, null, null, 0);
INSERT INTO ruan.sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, activation_token, activation_expired, activation_date, created, created_by, updated, updated_by, version, dept_id, position_id, real_name, is_dept_leader) VALUES (37, '123124', '12314444', 2, '', '', '', '', 1, 1, '', null, null, null, '2025-12-18 17:42:03', 23, null, null, 0, null, null, null, 0);

