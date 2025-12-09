-- 插入 Binance 同步任务
INSERT INTO job_info (
    job_name, 
    job_group, 
    invoke_target, 
    job_params, 
    cron_expression, 
    misfire_policy, 
    concurrent, 
    status, 
    remark, 
    created, 
    created_by, 
    version
) VALUES (
    'BinanceSymbolSync', 
    'DEFAULT', 
    'binanceSyncTask.syncSymbolsTask', 
    '', 
    '0 0/10 * * * ?', 
    3, 
    1, 
    0, 
    'Binance 交易对同步任务', 
    NOW(), 
    1, 
    0
);
