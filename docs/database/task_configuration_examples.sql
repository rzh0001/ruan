-- 新任务架构配置示例
-- 使用AbstractQuartzJob子类设计

-- 1. Binance K线数据同步任务
INSERT INTO job_info (job_name, job_group, invoke_target, cron_expression, status, concurrent, misfire_policy, job_params, remark)
VALUES (
    'Binance K线数据同步',
    'BINANCE',
    'binanceKlineSyncTask',          -- 直接使用Bean名称
    '0 */5 * * * ?',                 -- 每5分钟执行一次
    0,                               -- 启用
    1,                               -- 禁止并发
    1,                               -- 立即执行
    '',                              -- 无参数
    'Binance K线数据同步任务，从last_check_time继续同步到最新时间'
);

-- 2. Binance 交易对同步任务
INSERT INTO job_info (job_name, job_group, invoke_target, cron_expression, status, concurrent, misfire_policy, job_params, remark)
VALUES (
    'Binance 交易对同步',
    'BINANCE',
    'binanceSymbolSyncTask',         -- 直接使用Bean名称
    '0 0 */6 * * ?',                 -- 每6小时执行一次
    0,                               -- 启用
    0,                               -- 允许并发
    1,                               -- 立即执行
    '',                              -- 无参数
    'Binance 交易对信息同步任务，有变化时发送邮件通知'
);

-- 3. Binance 账户数据同步任务
INSERT INTO job_info (job_name, job_group, invoke_target, cron_expression, status, concurrent, misfire_policy, job_params, remark)
VALUES (
    'Binance 账户数据同步',
    'BINANCE',
    'binanceAccountSyncTask',        -- 直接使用Bean名称
    '0 */5 * * * ?',                 -- 每5分钟执行一次
    0,                               -- 启用
    1,                               -- 禁止并发
    1,                               -- 立即执行
    '',                              -- 无参数
    'Binance 账户数据同步任务，同步所有启用账户的余额数据'
);

-- 配置说明：
-- 1. invoke_target: 直接填写Spring Bean名称，对应@Component注解的值
-- 2. status: 0=启用, 1=暂停
-- 3. concurrent: 0=允许并发, 1=禁止并发（需要任务类添加@DisallowConcurrentExecution注解）
-- 4. misfire_policy: 1=立即执行, 2=执行一次, 3=放弃执行
-- 5. 任务类必须继承AbstractQuartzJob并实现execute()和getTaskName()方法

-- 并发控制示例：
-- 如果设置concurrent=1（禁止并发），任务类需要添加注解：
-- @DisallowConcurrentExecution
-- @Component("taskBeanName")
-- public class MyTask extends AbstractQuartzJob { ... }