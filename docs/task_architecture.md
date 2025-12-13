# 任务架构设计文档

## 概述

本项目采用了现代化的任务架构设计，将每个定时任务设计为独立的类，继承自 `AbstractQuartzJob` 基类。这种设计提供了更好的封装性、可测试性和可维护性，同时简化了任务的创建和管理。

## 架构组件

### 1. AbstractQuartzJob 基类

位置：`ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/util/AbstractQuartzJob.java`

**职责：**
- Quartz框架集成
- 任务执行上下文管理（SystemContext）
- 任务日志记录（JobLog）
- 定义任务执行的标准流程（模板方法模式）
- 提供生命周期钩子方法
- 统一的日志记录和异常处理

**核心方法：**
- `execute()` - 抽象方法，子类实现具体业务逻辑
- `getTaskName()` - 抽象方法，返回任务名称
- `beforeExecute()` - 前置钩子（可选重写）
- `afterExecute()` - 后置钩子（可选重写）
- `onError()` - 异常处理钩子（可选重写）

### 2. 具体任务类

所有任务类都继承 `AbstractQuartzJob` 并实现必要的方法：

#### BinanceKlineSyncTask
- **功能**：K线数据同步
- **频率**：建议每5分钟执行
- **Bean名称**：`binanceKlineSyncTask`

#### BinanceSymbolSyncTask
- **功能**：交易对信息同步
- **频率**：建议每6小时执行
- **Bean名称**：`binanceSymbolSyncTask`
- **特性**：有变化时发送邮件通知

#### BinanceAccountSyncTask
- **功能**：账户数据同步
- **频率**：建议每5分钟执行
- **Bean名称**：`binanceAccountSyncTask`

### 3. 任务调度流程

```
Quartz Scheduler
  ↓
BinanceKlineSyncTask (extends AbstractQuartzJob)
  ↓ execute(JobExecutionContext) [Quartz接口方法]
    ↓ before() [设置SystemContext.setTask(true)]
    ↓ executeTask() [模板方法]
      ↓ beforeExecute() [任务前置处理]
      ↓ execute() [具体业务逻辑]
      ↓ afterExecute() [任务后置处理]
    ↓ after() [清理SystemContext.clear()]
```

## 配置方式

### 数据库配置

在 `job_info` 表中配置任务时：

```sql
INSERT INTO job_info (job_name, job_group, invoke_target, cron_expression, status, concurrent, misfire_policy, job_params, remark)
VALUES (
    '任务名称',
    '任务组',
    'beanName',              -- 只需要Bean名称，不需要方法名
    '0 */5 * * * ?',         -- Cron表达式
    1,                       -- 状态：1启用，0禁用
    0,                       -- 并发：1允许，0禁止
    1,                       -- 失火策略
    '',                      -- 参数（可选）
    '任务描述'
);
```

### 兼容性

系统同时支持两种配置方式：

1. **新方式**：`invoke_target = "beanName"`
   - 适用于继承 `BaseTask` 的任务类
   - 系统自动调用 `run()` 方法

2. **旧方式**：`invoke_target = "beanName.methodName"`
   - 适用于传统的方法调用
   - 保持向后兼容性

## 优势

### 1. 更好的封装性
- 每个任务有独立的类
- 任务相关的属性和方法都封装在类内部
- 避免了一个类包含多个不相关任务的问题

### 2. 更容易测试
```java
@Test
void testBinanceKlineSyncTask() {
    BinanceKlineSyncTask task = new BinanceKlineSyncTask(mockService);
    task.execute(); // 直接测试业务逻辑
}
```

### 3. 更清晰的依赖关系
- 每个任务类明确声明自己的依赖
- 通过构造器注入，依赖关系一目了然

### 4. 更好的扩展性
- 可以为特定任务添加特殊的属性和方法
- 可以重写生命周期方法实现自定义逻辑

### 5. 统一的生命周期管理
- 所有任务都有统一的执行流程
- 统一的日志记录和异常处理
- 便于监控和调试

## 创建新任务

### 1. 创建任务类

```java
@Component("myCustomTask")
@RequiredArgsConstructor
public class MyCustomTask extends AbstractQuartzJob {
    
    private final SomeService someService;
    
    @Override
    protected void execute() {
        // 实现具体的业务逻辑
        someService.doSomething();
    }
    
    @Override
    protected String getTaskName() {
        return "我的自定义任务";
    }
    
    // 可选：重写生命周期方法
    @Override
    protected void beforeExecute() {
        super.beforeExecute();
        // 自定义前置逻辑
    }
}
```

### 2. 数据库配置

```sql
INSERT INTO job_info (job_name, job_group, invoke_target, cron_expression, status, concurrent, misfire_policy, job_params, remark)
VALUES (
    '我的自定义任务',
    'CUSTOM',
    'myCustomTask',          -- Bean名称
    '0 0 1 * * ?',          -- 每天凌晨1点执行
    1, 0, 1, '', 
    '自定义任务描述'
);
```

## 最佳实践

1. **任务类命名**：使用 `XxxTask` 后缀
2. **Bean命名**：使用驼峰命名，与类名保持一致
3. **依赖注入**：优先使用构造器注入
4. **异常处理**：重写 `onError()` 方法处理特定异常
5. **日志记录**：在 `execute()` 方法中记录关键业务日志
6. **参数传递**：如需参数，通过 `job_params` 字段传递，在任务类中解析

## 迁移指南

### 从旧架构迁移

1. **创建新的任务类**继承 `BaseTask`
2. **将业务逻辑**从原方法移动到 `execute()` 方法
3. **更新数据库配置**，将 `invoke_target` 改为Bean名称
4. **测试验证**新任务是否正常工作
5. **删除旧的任务方法**（可选）

### 示例迁移

**迁移前：**
```java
@Component("oldTaskBean")
public class OldTaskBean {
    public void syncData() {
        // 业务逻辑
    }
}
```

**迁移后：**
```java
@Component("newDataSyncTask")
public class NewDataSyncTask extends BaseTask {
    @Override
    public void execute() {
        // 相同的业务逻辑
    }
    
    @Override
    public String getTaskName() {
        return "数据同步任务";
    }
}
```

数据库配置从 `oldTaskBean.syncData` 改为 `newDataSyncTask`。