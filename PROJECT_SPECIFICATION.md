# Ruan 项目规范

## 1. 项目概述

### 1.1 项目信息
- **项目名称**: Ruan
- **Group ID**: com.ruanzh
- **Artifact ID**: ruan
- **版本**: 1.0
- **包管理**: Maven
- **Java 版本**: 25（LTS）
- **Spring Boot 版本**: 4.1.0

### 1.2 项目架构
本项目采用多模块 Maven 架构，分为以下模块：

```
ruan (父模块, packaging=pom)
├── ruan-commons (公共模块)
│   └── 通用工具类、BaseEntity/BaseMapper、Web 配置、全局异常处理、统一响应 Result<T>
├── ruan-modules (业务模块)
│   ├── ruan-module-system    系统管理 / RBAC（账户、角色、菜单、权限、部门、字典、配置、数据权限、职位、登录日志）
│   ├── ruan-module-file      文件管理（上传、分享、公开访问）
│   ├── ruan-module-job       定时任务（Quartz 集群 JDBC 存储）
│   └── ruan-module-message   消息（邮件，Enjoy 模板；含 Mock 实现）
└── ruan-starter (启动模块)
    └── 应用程序启动入口 (MainApplication) + Flyway 迁移脚本 (V1–V7，操作审计日志见 V8)
```

## 2. 技术栈（与 pom.xml / 代码实际状态对齐，最后更新 2026-12-13）

### 2.1 核心框架
- **Spring Boot**: 4.1.0（基于 Spring Framework 7 / Tomcat 11 / Jackson 3，jakarta 体系）
- **Spring Web / Spring AOP**: Web 应用与切面
- **Spring Data Redis**: Redis 集成（Sa-Token 会话存储）
- **Spring JDBC / Spring Cache**: 数据访问与缓存抽象（Caffeine 实现）
- **Spring Mail**: 邮件发送
- **Flyway**: 数据库版本迁移（V1–V7，另含 V8 操作审计日志表；classpath:db/migration）

### 2.2 持久层
- **MyBatis-Flex**: 1.11.6（ORM，含 APT 注解处理器）
- **HikariCP**: 数据库连接池
- **MySQL Connector/J**: 9.5.0
- **Quartz**: 2.5.2（定时任务，JDBC 集群存储，QRTZ_ 表）

### 2.3 安全认证
- **Sa-Token**: 1.45.0（权限认证，spring-boot4-starter + redis-template 存储）
- **jBCrypt**: 0.4（密码加密）

### 2.4 缓存
- **Caffeine**: 3.2.0（本地缓存，spec: maximumSize=10000,expireAfterWrite=600s）

### 2.5 工具库
- **Lombok**: 1.18.42
- **Hutool**: 5.8.41
- **Enjoy**: 5.1.3（模板引擎：邮件模板）
- **Apache POI**: 5.4.0（Excel 导入导出）

### 2.6 验证与文档
- **Jakarta Validation**: 3.0.2
- **Hibernate Validator**: 8.0.1.Final
- **SpringDoc OpenAPI**: 3.0.2（API 文档，/v3/api-docs、/swagger-ui.html）

### 2.7 其他
- **Jackson 3**: JSON 序列化（Spring Boot 4.1 默认）
- **MySQL 8.0 / Redis 7**: 由 docker-compose 提供

### 2.8 已知问题与 workaround
- **Spring Boot 4.1.0 Quartz bug**：`QuartzAutoConfiguration` 引用了已被移除的
  `DatabaseInitializationDependencyConfigurer`，已在 `application.yml` 中手动 exclude，
  升级 Spring Boot 后需复查是否可移除。
- **test 环境 Redis 故意不可用**：`application-test.yml` 将 Redis host 指向错误主机以验证
  降级路径，属预期行为，非缺陷。

## 3. 编码规范

### 3.1 包结构规范
```
com.ruanzh
├── base/           # 基础类（BaseEntity、BaseMapper等）
├── common/         # 通用类
├── constant/       # 常量定义
├── orm/            # ORM 相关配置
├── util/           # 工具类
└── web/            # Web 相关
    ├── aspect/     # 切面
    ├── config/     # 配置类
    ├── doc/        # API 文档配置
    ├── domain/     # 领域对象
    ├── exception/  # 异常处理
    └── satoken/    # Sa-Token 配置
```

### 3.2 命名规范

#### 3.2.1 类命名
- **实体类**: 使用名词，如 `User`, `Order`
- **配置类**: 以 `Config` 结尾，如 `JacksonConfig`, `WebMvcConfig`
- **工具类**: 以 `Util` 结尾，如 `DateTimeFormatterUtil`
- **常量类**: 以 `Constants` 结尾，如 `DateTimeConstants`, `RandomConstants`
- **异常类**: 以 `Exception` 结尾
- **切面类**: 以 `Aspect` 结尾

#### 3.2.2 方法命名
- 使用驼峰命名法

#### 3.2.3 变量命名
- 使用驼峰命名法
- 常量使用全大写，单词间用下划线分隔
- 避免使用单字母变量名（循环变量除外）

### 3.3 注解使用规范

#### 3.3.1 必须使用的注解
- **@Configuration**: 配置类
- **@Component/@Service/@Repository/@Controller**: Spring 组件
- **@Autowired**: 依赖注入（推荐使用构造器注入）
- **@Slf4j**: 日志（Lombok 提供）
- **@Data/@Getter/@Setter**: 实体类（Lombok 提供）

#### 3.3.2 文档注解
- 所有公共类和方法必须添加 JavaDoc 注释
- 注释格式：
```java
/**
 * 类或方法描述
 *
 * @author ruanzh
 * @since 1.0
 */
```

### 3.4 代码风格

#### 3.4.1 缩进与格式
- 使用 4 个空格缩进
- 左大括号不换行
- 右大括号独占一行
- 方法之间空一行

#### 3.4.2 导入规范
- 不使用通配符导入（避免 `import java.util.*`）
- 按字母顺序排列导入
- 静态导入放在最后

#### 3.4.3 注释规范
- 类、接口、枚举必须添加 JavaDoc
- 公共方法必须添加 JavaDoc
- 复杂逻辑必须添加行内注释
- 注释使用中文

## 4. 配置规范

### 4.1 Jackson 配置
- **日期时间格式**: 
  - `LocalDateTime`: `yyyy-MM-dd HH:mm:ss`
  - `LocalDate`: `yyyy-MM-dd`
  - `LocalTime`: `HH:mm:ss`
- **时区**: `Asia/Shanghai`
- **地区**: `Locale.CHINA`
- **禁用时间戳**: `WRITE_DATES_AS_TIMESTAMPS` 设置为 false

### 4.2 Web MVC 配置
- 移除默认的 `StringHttpMessageConverter`，避免与全局响应包装冲突
- 使用统一的响应格式包装

### 4.3 Maven 配置

#### 4.3.1 编译配置
- **编译器版本**: 3.14.1
- **源码版本**: Java 25
- **目标版本**: Java 25
- **编码**: UTF-8
- **编译参数**: `-parameters`

#### 4.3.2 注解处理器
必须配置以下注解处理器：
1. MyBatis-Flex Processor
2. Lombok


#### 4.3.3 打包配置
- 子模块设置 `spring-boot.repackage.skip=true`
- 仅在 starter 模块打包可执行 JAR

## 5. 数据库规范

### 5.1 表设计规范
- 表名使用小写，单词间用下划线分隔
- 主键统一使用 `id`, 自增
- 公共字段 created/created_by/updated/updated_by/version

### 5.2 字段规范
- 字段名使用小写，单词间用下划线分隔
- 避免使用保留字
- 必填字段设置 `NOT NULL`
- 合理使用索引

### 5.3 MyBatis-Flex 使用规范
- 实体类继承 `BaseEntity`
- Mapper 接口继承 `BaseMapper<T>`
- 使用注解处理器自动生成 TableDef

## 6. API 规范

### 6.1 RESTful 规范
- **GET**: 查询资源
- **POST**: 创建资源
- **PUT**: 更新资源（全量）
- **PATCH**: 更新资源（部分）
- **DELETE**: 删除资源

### 6.2 URL 规范
- 使用小写字母
- 单词间用连字符 `-` 分隔
- 使用名词复数形式
- 示例: `/api/users`, `/api/orders`

### 6.3 响应格式
统一使用 `Result<T>` 包装响应：
```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

### 6.4 异常处理
- 使用全局异常处理器（`GlobalExceptionHandler`）
- 自定义业务异常继承 `BusinessException`（集成 `RuntimeException`）
- 返回统一的错误码和错误信息

#### 6.4.1 分层异常处理职责

不同层对异常的处理方式不同：

| 层次 | 职责 | 禁止 |
|---|---|---|
| **Controller** | 不处理异常，全部抛给全局处理器 | `try-catch(Exception)` |
| **Service** | 需要恢复时 catch，否则抛 `BusinessException` | 空 catch / 吞异常 |
| **@Async / 事件监听器** | 必须 catch 并记录完整堆栈（无全局处理器兜底） | 不 catch |
| **GlobalExceptionHandler** | 兜底所有漏网之鱼，返回统一 `Result` | — |

##### Controller 层
- 禁止在 Controller 方法中自行 `try-catch Exception`
- 业务校验结果应使用 `Result.error()` 返回，而非 catch 异常后返回
- 所有未处理异常由 `GlobalExceptionHandler` 统一拦截，记录完整堆栈并返回统一的错误响应
- 违反此规则在 Code Review 中必须退回

##### Service 层
- 可 catch 异常进行恢复或降级操作（如缓存穿透时查库）
- 需要中断业务流程时抛 `BusinessException`（含错误码和错误信息）
- 禁止空 catch 块 `catch(Exception) {}`
- 禁止在 catch 中直接 `return null`

##### @Async / EventListener
- 必须 catch 所有异常并 `log.error("...", e)` 记录完整堆栈
- 异步线程中的异常无全局处理器兜底，不 catch 则异常静默丢失

## 7. 安全规范

### 7.1 认证授权
- 使用 Sa-Token 进行权限认证
- 会话信息存储在 Redis
- 敏感接口必须添加权限校验

### 7.2 数据验证
- 使用 Jakarta Validation 进行参数验证
- DTO 对象必须添加验证注解
- 自定义验证器继承 `ConstraintValidator`

### 7.3 密码安全
- 密码必须加密存储
- 使用强密码策略
- 定期更新密钥

## 8. 测试规范

### 8.1 单元测试
- 测试类以 `Test` 结尾
- 测试方法以 `test` 开头
- 使用 JUnit 5
- 覆盖率要求 > 70%（目标）：父 pom 已接入 JaCoCo，`mvn test` 自动生成各模块 `target/site/jacoco` 报告，并以指令覆盖率 20% 为防回退基线（由 7% 上调），随测试补充逐轮上调；当前整体指令覆盖率约 30.98%（ruan-commons 42.99%、ruan-module-file 24.05%、ruan-module-job 20.60%、ruan-module-system 28.66%），共 274 个测试全部通过，四个模块均达到 20% 门禁

### 8.2 集成测试
- 使用 `@SpringBootTest`
- 测试数据使用独立的测试数据库
- 测试后清理数据

## 9. 日志规范

### 9.1 日志级别
- **ERROR**: 错误信息，需要立即处理
- **WARN**: 警告信息，可能存在问题
- **INFO**: 重要的业务流程信息
- **DEBUG**: 调试信息
- **TRACE**: 详细的跟踪信息

### 9.2 日志内容
- 记录关键业务操作
- 记录异常堆栈
- 避免记录敏感信息（密码、身份证等）
- 使用占位符而非字符串拼接

## 10. Git 规范

### 10.1 分支管理
- **main/master**: 主分支，生产环境代码
- **develop**: 开发分支
- **feature/xxx**: 功能分支
- **hotfix/xxx**: 紧急修复分支

### 10.2 提交规范
提交信息格式：
```
<type>(<scope>): <subject>

<body>

<footer>
```

**Type 类型**:
- `feat`: 新功能
- `fix`: 修复 Bug
- `docs`: 文档更新
- `style`: 代码格式调整
- `refactor`: 重构
- `test`: 测试相关
- `chore`: 构建/工具链相关

### 10.3 忽略文件
参考 `.gitignore` 配置：
- 编译产物 `target/`
- IDE 配置 `.idea/`, `*.iml`
- 日志文件 `.logs/`
- 个人配置 `application-me.yml`

## 11. 部署规范

### 11.1 环境配置
- **开发环境**: application-dev.yml
- **测试环境**: application-test.yml
- **生产环境**: application-prod.yml
- **个人环境**: application-me.yml (不提交到 Git)

### 11.2 打包部署
```bash
# 清理并打包
mvn clean package -DskipTests

# 运行应用
java -jar ruan-starter/target/ruan-starter-1.0-exec.jar --spring.profiles.active=prod
```

## 12. 性能优化规范

### 12.1 数据库优化
- 合理使用索引
- 避免 N+1 查询
- 使用分页查询
- 使用连接池

### 12.2 缓存策略

#### 缓存分配规则（决策表）

本项目采用**双级缓存**：**Redis 为主 + Caffeine 本地为辅**，由 `ruan-commons/.../web/config/CacheConfig.java` 统一注册两个 `CacheManager`。

判断一个数据放哪层，核心标准：**是否需要跨实例共享 + 能否容忍短暂不一致 + 是否需要原子/主动失效**。

| 数据 | 载体 | 方式 | 理由 |
|---|---|---|---|
| 系统配置 `sys:config` | Caffeine | `@Cacheable(..., cacheManager="caffeineCacheManager")` | 低频改、纯本地读、写后 `clearCache()` 即清，无需跨节点 |
| 部门树 `sys:dept:tree` | Caffeine | 同上 | 低频变化，本地快读 + 写后清 |
| Sa-Token 会话 / token / 登录态 | Redis | sa-token-redis-template（框架内置） | 必须跨节点一致、可全局踢下线 |
| 权限码 `permission:codes:` | Redis | `RedisUtil` 手动 | 用户维、需改权限时 `delete(key)` 主动失效 |
| 菜单 | Redis | `RedisUtil` 手动 | 需即时失效 |
| 防重复提交 / 失败锁定计数 | Redis | `RedisUtil.setIfAbsent`（分布式锁语义） | 需原子性 + 跨实例 + 主动失效 |

#### 如何判定新缓存该放哪

- **需要跨实例共享 / 全局踢下线 / 分布式原子操作 / 主动失效**（会话、权限、计数、防重）→ **Redis**。
- **低频变化、纯本地读、写后清空即可**（配置、字典、聚合树）→ **Caffeine**。
- Redis 不可用时：Lettuce 惰性连接，仅配置 host 即建工厂，**不阻塞启动**；`RedisUtil` 方法与业务缓存均有降级处理。

#### 通用准则
- 注解**未显式指定** `cacheManager` 的 `@Cacheable` 默认走 Redis（`@Primary`）。
- 显式指定 `cacheManager="caffeineCacheManager"` 才走本地 Caffeine。
- 使用 `RedisUtil` 的手动缓存需自行处理 TTL 与失效；`@Cacheable` 注解缓存由 `CacheManager` 统一管理。
- 接入新缓存时，参照上表选择载体并在代码注释中标注理由。
- 设置合理的过期时间（本项目缓存 TTL 默认 10 分钟）。
- 避免缓存穿透（`getConfigValue` 有默认值兜底）和雪崩。

### 12.3 代码优化
- 避免在循环中进行数据库操作
- 使用批量操作
- 合理使用异步处理
- 及时释放资源

## 13. 文档规范

### 13.1 API 文档
- 使用 SpringDoc 自动生成 API 文档
- Controller 方法必须添加 `@Operation` 注解
- 参数必须添加 `@Parameter` 注解

### 13.2 项目文档
- README.md: 项目介绍、快速开始
- CHANGELOG.md: 版本变更记录
- PROJECT_SPECIFICATION.md: 项目规范（本文档）

## 14. 代码审查规范

### 14.1 审查要点
- 代码是否符合规范
- 是否存在潜在的 Bug
- 是否有性能问题
- 是否有安全隐患
- 测试覆盖是否充分

### 14.2 审查流程
1. 提交 Pull Request
2. 自动化测试通过
3. 至少一人审查通过
4. 合并到目标分支

---

**文档版本**: 1.0  
**最后更新**: 2026-12-13  
**维护者**: ruanzh
