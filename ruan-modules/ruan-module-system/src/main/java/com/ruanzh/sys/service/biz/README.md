# BizService 业务服务层

## 概述

BizService（业务服务层）是本项目中处理复杂业务逻辑的专门层次，用于分离基础CRUD操作和复杂业务逻辑。

## 设计原则

### 1. 职责分离
- **基础Service**：只负责基础的CRUD操作，由脚手架生成和维护
- **BizService**：负责复杂的业务逻辑、数据验证、权限检查等自定义逻辑

### 2. 依赖关系
```
Controller层
    ↓ 调用
BizService层 (自定义业务逻辑)
    ↓ 调用
Service层 (生成的基础CRUD)
    ↓ 调用
Mapper层 (数据访问)
```

### 3. 稳定性保证
- BizService中的代码不会因为基础Service重新生成而丢失
- 基础Service只承担 CRUD，不得在其中添加自定义业务逻辑（保持分层清晰、便于维护与测试）

## 命名规范

- **类名**：`{Entity}BizService` 或 `{Module}BizService`
- **包路径**：`com.ruanzh.{module}.service.biz`
- **示例**：`SysAccountBizService`、`SysMenuBizService`

## 使用场景

### 适合放在BizService中的逻辑
- 复杂的业务规则验证
- 数据权限控制
- 多表关联的复杂查询
- 业务状态转换
- 缓存管理
- 事件发布
- 外部服务调用
- 复杂的数据转换

### 适合保留在生成Service中的逻辑
- 基础的CRUD操作
- 简单的单表查询
- 基础的数据验证（通过重写createCheck、updateCheck等方法）

## 实现示例

### 基础结构
```java
@Service
@Transactional
@RequiredArgsConstructor
public class SysAccountBizService {
    
    private final SysAccountService sysAccountService;
    private final SysDeptService sysDeptService;
    // 其他依赖的Service
    
    // 业务方法实现
}
```

### 典型业务方法
```java
/**
 * 创建账户（包含复杂业务逻辑）
 */
public SysAccountVO createAccount(SysAccountCreateDto createDto) {
    // 1. 业务验证
    validateAccountCreation(createDto);
    
    // 2. 数据转换
    SysAccount account = convertToEntity(createDto);
    
    // 3. 业务处理（密码加密、默认值设置等）
    processAccountData(account);
    
    // 4. 保存数据（调用生成的Service）
    SysAccount savedAccount = sysAccountService.save(account);
    
    // 5. 后续处理（角色分配、缓存更新等）
    postProcessAccount(savedAccount, createDto);
    
    // 6. 返回结果
    return convertToVO(savedAccount);
}
```

## Controller调用方式

### 基础CRUD操作
```java
@RestController
public class SysAccountController {
    
    private final SysAccountService sysAccountService; // 基础CRUD
    private final SysAccountBizService accountBizService; // 复杂业务逻辑
    
    /**
     * 简单查询 - 使用生成的Service
     */
    @GetMapping("/{id}")
    public Result<SysAccount> getById(@PathVariable UUID id) {
        SysAccount account = sysAccountService.getById(id);
        return Result.success(account);
    }
    
    /**
     * 复杂业务 - 使用BizService
     */
    @PostMapping
    public Result<SysAccountVO> create(@Valid @RequestBody SysAccountCreateDto createDto) {
        SysAccountVO account = accountBizService.createAccount(createDto);
        return Result.success(account);
    }
}
```

## 最佳实践

### 1. 事务管理
```java
@Service
@Transactional // 类级别事务
public class SysAccountBizService {
    
    @Transactional(readOnly = true) // 只读事务
    public SysAccountVO getAccountDetail(Long id) {
        // 查询逻辑
    }
    
    @Transactional(rollbackFor = Exception.class) // 指定回滚异常
    public void updateAccountStatus(Long id, Integer status) {
        // 更新逻辑
    }
}
```

### 2. 异常处理
```java
public SysAccountVO createAccount(SysAccountCreateDto createDto) {
    // 业务验证，抛出业务异常
    if (existsByLoginName(createDto.loginName())) {
        throw new BusinessException("登录名已存在");
    }
    
    // 其他逻辑...
}
```

### 3. 日志记录
```java
@Slf4j
@Service
public class SysAccountBizService {
    
    public void resetPassword(Long accountId, String newPassword) {
        log.info("开始重置密码: accountId={}", accountId);
        
        try {
            // 业务逻辑
            log.info("密码重置成功: accountId={}", accountId);
        } catch (Exception e) {
            log.error("密码重置失败: accountId={}", accountId, e);
            throw e;
        }
    }
}
```

### 4. 缓存管理
```java
public void clearAccountPermissionCache(UUID accountId) {
    // 清除相关缓存
    log.debug("清除账户权限缓存: accountId={}", accountId);
    // 实现缓存清除逻辑
}
```

## 注意事项

1. **不要在生成的Service中添加复杂业务逻辑**，这些逻辑会在重新生成时丢失
2. **BizService可以依赖多个生成的Service**，但要避免循环依赖
3. **保持方法的单一职责**，一个方法只处理一个业务场景
4. **合理使用事务**，避免事务范围过大或过小
5. **充分的日志记录**，便于问题排查和业务监控
6. **异常处理要明确**，抛出有意义的业务异常

## 目录结构

```
src/main/java/com/ruanzh/sys/service/
├── SysAccountService.java          # 生成的基础Service接口
├── impl/
│   └── SysAccountServiceImpl.java  # 生成的基础Service实现
└── biz/
    ├── SysAccountBizService.java   # 账户业务服务
    ├── SysMenuBizService.java      # 菜单业务服务
    └── README.md                   # 本说明文档
```

通过这种分层架构，我们既保证了基础 CRUD 代码的复用性，又确保了复杂业务逻辑的稳定性和可维护性。