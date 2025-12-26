# Spring Boot API开发规范

## API接口参数规范

### 1. 禁止直接使用Entity作为接口参数
- **规则**：所有Controller接口的参数必须使用DTO（Data Transfer Object），不允许直接使用Entity实体类
- **原因**：
  - 避免暴露内部数据结构
  - 提供更好的参数验证和控制
  - 便于API版本管理和向后兼容
  - 增强安全性，防止恶意参数注入

### 2. 强制使用@Valid进行参数验证
- **规则**：所有DTO参数必须使用`@Valid`注解进行验证
- **配合使用**：在DTO类中使用JSR-303验证注解

**正确示例：**
```java
@RestController
@RequestMapping("/api/system/account")
public class SysAccountController {
    
    /**
     * 创建系统账户
     * @param createDto 账户创建参数
     * @return 创建的账户信息
     */
    @PostMapping
    public SysAccountVO createAccount(@Valid @RequestBody SysAccountCreateDto createDto) {
        return accountService.createAccount(createDto);
    }
    
    /**
     * 更新系统账户
     * @param id 账户ID
     * @param updateDto 账户更新参数
     * @return 更新后的账户信息
     */
    @PutMapping("/{id}")
    public SysAccountVO updateAccount(@PathVariable Long id, 
                                    @Valid @RequestBody SysAccountUpdateDto updateDto) {
        return accountService.updateAccount(id, updateDto);
    }
}
```

**DTO示例（推荐使用Record）：**
```java
/**
 * 系统账户创建DTO
 * 使用Record提供不可变数据传输对象
 */
public record SysAccountCreateDto(
    /** 登录名 */
    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 20, message = "登录名长度必须在3-20个字符之间")
    String loginName,
    
    /** 密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    String password,
    
    /** 邮箱 */
    @Email(message = "邮箱格式不正确")
    String email,
    
    /** 部门ID */
    @NotNull(message = "部门ID不能为空")
    Long deptId
) {
    // Record自动生成构造器、getter、equals、hashCode、toString方法
}
```

**传统Class DTO示例（兼容性考虑）：**
```java
/**
 * 系统账户创建DTO
 * 传统Class方式（当需要可变性或复杂逻辑时使用）
 */
@Data
public class SysAccountCreateDto {
    
    /** 登录名 */
    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 20, message = "登录名长度必须在3-20个字符之间")
    private String loginName;
    
    /** 密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    private String password;
    
    /** 邮箱 */
    @Email(message = "邮箱格式不正确")
    private String email;
    
    /** 部门ID */
    @NotNull(message = "部门ID不能为空")
    private Long deptId;
}
```

## API接口返回值规范

### 1. 统一使用Result包装返回值
- **规则**：Controller方法必须返回`Result<T>`包装类型，手动包装业务数据
- **原因**：
  - 统一的响应格式，便于前端处理
  - 明确的成功/失败状态标识
  - 可携带错误消息和业务代码
  - 避免全局包装器的复杂性和潜在问题

### 2. Result包装规范
- **成功响应**：使用`Result.success(data)`包装业务数据
- **失败响应**：使用`Result.error(message)`返回错误信息
- **空数据**：使用`Result.success()`或`Result.success(null)`
- **布尔结果**：使用`Result.success(true/false)`

### 3. Result类设计规范

**Result类结构：**
```java
/**
 * 统一响应结果包装类
 */
@Data
public class Result<T> {
    /** 响应码：200-成功，其他-失败 */
    private Integer code;
    
    /** 响应消息 */
    private String message;
    
    /** 响应数据 */
    private T data;
    
    /** 时间戳 */
    private Long timestamp;
    
    /**
     * 成功响应（带数据）
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }
    
    /**
     * 成功响应（无数据）
     */
    public static <T> Result<T> success() {
        return success(null);
    }
    
    /**
     * 失败响应
     */
    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(message);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }
    
    /**
     * 失败响应（自定义错误码）
     */
    public static <T> Result<T> error(Integer code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }
}
```

### 4. Service层异常处理
- **规则**：Service层抛出业务异常，由Controller层捕获并转换为Result
- **推荐做法**：使用try-catch包装Service调用，或依赖全局异常处理器

**Controller异常处理示例：**
```java
@RestController
@RequestMapping("/api/sysAccount")
public class SysAccountController {
    
    /**
     * 创建账户 - 手动异常处理
     */
    @PostMapping
    public Result<SysAccount> add(@Valid @RequestBody SysAccountCreateDto createDto) {
        try {
            SysAccount account = sysAccountService.createAccount(createDto);
            return Result.success(account);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("创建账户失败", e);
            return Result.error("系统异常，请稍后重试");
        }
    }
    
    /**
     * 创建账户 - 依赖全局异常处理器（推荐）
     */
    @PostMapping("/v2")
    public Result<SysAccount> addV2(@Valid @RequestBody SysAccountCreateDto createDto) {
        // Service层抛出的异常会被全局异常处理器捕获并转换为Result
        SysAccount account = sysAccountService.createAccount(createDto);
        return Result.success(account);
    }
}
```

### 5. 分页和列表查询规范

**分页查询示例：**
```java
/**
 * 分页查询 - 返回Page对象
 */
@GetMapping("/page")
public Result<Page<SysAccount>> page(@Valid SysAccountQueryDto queryDto) {
    Page<SysAccount> pageResult = sysAccountService.getAccountList(queryDto);
    return Result.success(pageResult);
}

/**
 * 列表查询 - 返回List对象
 */
@GetMapping("/list")
public Result<List<SysAccount>> list(@Valid SysAccountQueryDto queryDto) {
    List<SysAccount> list = sysAccountService.getAccountsWithDataScope();
    return Result.success(list);
}

/**
 * 空结果处理
 */
@GetMapping("/empty")
public Result<List<SysAccount>> emptyList() {
    // 空列表也要包装
    return Result.success(Collections.emptyList());
}
```

## DTO和VO使用规范

### 1. DTO（Data Transfer Object）规范

#### 优先使用Record
- **规则**：新项目优先使用Java Record定义DTO
- **原因**：
  - 不可变性：Record天然不可变，线程安全
  - 简洁性：自动生成构造器、getter、equals、hashCode、toString
  - 类型安全：编译时保证数据完整性
  - 现代化：符合Java现代开发趋势

#### Record DTO示例
```java
/**
 * 系统账户创建DTO
 * 使用Record确保数据不可变性和类型安全
 */
public record SysAccountCreateDto(
    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 20, message = "登录名长度必须在3-20个字符之间")
    String loginName,
    
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    String password,
    
    @Email(message = "邮箱格式不正确")
    String email,
    
    @NotNull(message = "部门ID不能为空")
    Long deptId,
    
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值不能小于0")
    @Max(value = 1, message = "状态值不能大于1")
    Integer status
) {
    // 可以添加自定义验证逻辑
    public SysAccountCreateDto {
        // 紧凑构造器：在这里可以添加额外的验证
        if (loginName != null) {
            loginName = loginName.trim().toLowerCase();
        }
    }
}
```

#### 何时使用传统Class
- **复杂业务逻辑**：需要复杂的setter逻辑或业务方法
- **可变性需求**：需要在传输过程中修改数据
- **框架兼容性**：某些老版本框架不支持Record
- **继承需求**：需要继承其他类（Record不支持继承）

### 2. VO（View Object）规范

#### 优先使用Record
- **规则**：VO也推荐使用Record，特别是简单的数据展示对象
- **原因**：
  - 只读性：VO通常只用于数据展示，不需要修改
  - 性能优势：Record在序列化和反序列化时性能更好
  - 代码简洁：减少样板代码

#### Record VO示例
```java
/**
 * 系统账户视图对象
 * 用于返回账户信息给前端
 */
public record SysAccountVO(
    Long id,
    String loginName,
    String nickname,
    String email,
    String phone,
    Long deptId,
    String deptName,
    Integer status,
    LocalDateTime lastLoginTime,
    LocalDateTime created,
    String createdBy,
    LocalDateTime updated,
    String updatedBy
) {}
```

#### 复杂VO使用Class
```java
/**
 * 复杂账户视图对象
 * 包含计算字段和业务逻辑
 */
@Data
public class SysAccountComplexVO {
    private Long id;
    private String loginName;
    private String nickname;
    private String email;
    private String phone;
    private Long deptId;
    private String deptName;
    private Integer status;
    private LocalDateTime lastLoginTime;
    private LocalDateTime created;
    private String createdBy;
    private LocalDateTime updated;
    private String updatedBy;
    
    // 计算字段
    private List<String> roleNames;
    private List<String> permissions;
    
    /**
     * 获取状态描述
     */
    public String getStatusDesc() {
        return status == 1 ? "启用" : "禁用";
    }
    
    /**
     * 检查是否为活跃账户
     */
    public boolean isActive() {
        return status == 1 && lastLoginTime != null && 
               lastLoginTime.isAfter(LocalDateTime.now().minusDays(30));
    }
}
```

### 3. 数据转换规范

#### Entity到VO的转换
```java
// 使用MapStruct进行转换（推荐）
@Mapper(componentModel = "spring")
public interface SysAccountMapper {
    
    SysAccountVO toVO(SysAccount entity);
    
    List<SysAccountVO> toVOList(List<SysAccount> entities);
    
    @Mapping(target = "deptName", source = "dept.name")
    SysAccountVO toVOWithDept(SysAccount entity);
}

// 手动转换（简单场景）
public SysAccountVO toVO(SysAccount entity) {
    return new SysAccountVO(
        entity.getId(),
        entity.getLoginName(),
        entity.getNickname(),
        entity.getEmail(),
        entity.getPhone(),
        entity.getDeptId(),
        entity.getDept() != null ? entity.getDept().getName() : null,
        entity.getStatus(),
        entity.getLastLoginTime(),
        entity.getCreated(),
        entity.getCreatedBy(),
        entity.getUpdated(),
        entity.getUpdatedBy()
    );
}
```

#### DTO到Entity的转换
```java
// Service层转换
public SysAccount createAccount(SysAccountCreateDto createDto) {
    SysAccount account = new SysAccount();
    account.setLoginName(createDto.loginName());
    account.setPassword(passwordEncoder.encode(createDto.password()));
    account.setNickname(createDto.nickname());
    account.setEmail(createDto.email());
    account.setDeptId(createDto.deptId());
    account.setStatus(createDto.status());
    return sysAccountMapper.insert(account);
}
```

### 4. 命名规范

#### DTO命名
- **创建DTO**：`{Entity}CreateDto` 或 `Create{Entity}Dto`
- **更新DTO**：`{Entity}UpdateDto` 或 `Update{Entity}Dto`
- **查询DTO**：`{Entity}QueryDto` 或 `{Entity}SearchDto`
- **请求DTO**：`{Entity}RequestDto` 或 `{Action}{Entity}Req`

#### VO命名
- **基础VO**：`{Entity}VO`
- **详情VO**：`{Entity}DetailVO`
- **列表VO**：`{Entity}ListVO`
- **树形VO**：`{Entity}TreeVO`

### 5. 最佳实践

#### Record使用建议
1. **简单数据传输**：优先使用Record
2. **验证注解**：Record完全支持Bean Validation
3. **JSON序列化**：Jackson完全支持Record
4. **文档注释**：为Record组件添加详细注释
5. **紧凑构造器**：用于数据预处理和验证

#### 性能考虑
1. **不可变性**：Record的不可变性提供更好的缓存和并发性能
2. **内存占用**：Record通常比传统Class占用更少内存
3. **序列化性能**：Record在JSON序列化时性能更优

#### 兼容性考虑
1. **Java版本**：Record需要Java 14+（正式版Java 16+）
2. **框架支持**：确保使用的框架版本支持Record
3. **工具支持**：IDE和构建工具需要支持Record语法

## 验证注解使用指南

### 常用验证注解
- `@NotNull`：值不能为null
- `@NotBlank`：字符串不能为空白
- `@NotEmpty`：集合不能为空
- `@Size(min, max)`：字符串或集合长度限制
- `@Min/@Max`：数值范围限制
- `@Email`：邮箱格式验证
- `@Pattern`：正则表达式验证

### 自定义验证消息

**Record方式：**
```java
public record SysAccountCreateDto(
    @NotBlank(message = "登录名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "登录名只能包含字母、数字和下划线，长度3-20位")
    String loginName,
    
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值不能小于0")
    @Max(value = 1, message = "状态值不能大于1")
    Integer status
) {}
```

**传统Class方式：**
```java
@Data
public class SysAccountCreateDto {
    
    @NotBlank(message = "登录名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "登录名只能包含字母、数字和下划线，长度3-20位")
    private String loginName;
    
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值不能小于0")
    @Max(value = 1, message = "状态值不能大于1")
    private Integer status;
}
```

## 异常处理规范

**全局异常处理器：**
```java
/**
 * 全局异常处理器
 * 统一处理各种异常并返回标准的Result格式
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    /**
     * 处理参数验证异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getDefaultMessage)
            .collect(Collectors.joining(", "));
        return Result.error("参数验证失败: " + message);
    }
    
    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        return Result.error(e.getMessage());
    }
}
```

## 代码生成器管理规范

### 1. 代码生成器管理规则
- **Entity实体类**：严禁手动修改，必须通过代码生成器生成
- **Controller、Service、Mapper**：不能修改大的框架结构，但可以修改内部方法实现
- **API端点路径**：Controller中的@RequestMapping路径不能修改
- **自定义业务逻辑**：必须写在独立的BizService中，不能写在生成的Service中
- **原因**：
  - Entity确保与数据库表结构完全一致
  - Controller保证API接口的一致性和规范性
  - 生成的Service可能会反复生成覆盖，自定义逻辑会丢失
  - BizService分离确保业务逻辑的稳定性和可维护性
  - 便于数据库结构变更时的同步更新

### 2. 代码生成流程
- **数据库优先**：先设计和创建数据库表结构
- **生成器生成**：使用MyBatis-Flex代码生成器生成Entity、Controller、Service、Mapper等
- **版本控制**：生成的代码纳入版本控制，但不允许手动修改
- **模板定制**：如需修改生成的代码格式，应修改代码生成器的模板

### 3. 生成的代码类型
- **Entity实体类**：数据库表对应的实体类
- **Controller控制器**：REST API接口控制器
- **Service接口和实现**：业务逻辑服务层
- **Mapper接口**：数据访问层接口
- **DTO和VO类**：数据传输对象和视图对象

### 4. 业务逻辑分离规范

#### BizService业务服务层
- **规则**：所有自定义业务逻辑必须写在BizService中，不能写在生成的Service中
- **命名规范**：`{Entity}BizService` 或 `{Module}BizService`
- **职责分工**：
  - **生成的Service**：只负责基础的CRUD操作和简单查询
  - **BizService**：负责复杂业务逻辑、数据转换、业务规则验证等
- **依赖关系**：BizService可以依赖生成的Service，但不能反向依赖

#### BizService实现示例
```java
/**
 * 系统账户业务服务
 * 处理复杂的账户业务逻辑
 */
@Service
@Transactional
public class SysAccountBizService {
    
    private final SysAccountService sysAccountService;
    private final SysDeptService sysDeptService;
    private final SysRoleService sysRoleService;
    private final PasswordEncoder passwordEncoder;
    
    public SysAccountBizService(SysAccountService sysAccountService,
                               SysDeptService sysDeptService,
                               SysRoleService sysRoleService,
                               PasswordEncoder passwordEncoder) {
        this.sysAccountService = sysAccountService;
        this.sysDeptService = sysDeptService;
        this.sysRoleService = sysRoleService;
        this.passwordEncoder = passwordEncoder;
    }
    
    /**
     * 创建账户（包含复杂业务逻辑）
     * @param createDto 创建参数
     * @return 创建的账户信息
     */
    public SysAccountVO createAccount(SysAccountCreateDto createDto) {
        // 1. 业务验证
        validateAccountCreation(createDto);
        
        // 2. 数据转换
        SysAccount account = convertToEntity(createDto);
        
        // 3. 密码加密
        account.setPassword(passwordEncoder.encode(createDto.password()));
        
        // 4. 设置默认值
        account.setStatus(1);
        account.setCreated(LocalDateTime.now());
        
        // 5. 保存账户（使用生成的Service）
        SysAccount savedAccount = sysAccountService.save(account);
        
        // 6. 处理关联数据（如角色分配）
        if (createDto.roleIds() != null && !createDto.roleIds().isEmpty()) {
            assignRolesToAccount(savedAccount.getId(), createDto.roleIds());
        }
        
        // 7. 返回VO
        return convertToVO(savedAccount);
    }
    
    /**
     * 重置密码业务逻辑
     */
    public void resetPassword(Long accountId, String newPassword) {
        // 1. 验证账户存在
        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        
        // 2. 验证密码强度
        validatePasswordStrength(newPassword);
        
        // 3. 加密新密码
        String encodedPassword = passwordEncoder.encode(newPassword);
        
        // 4. 更新密码（使用生成的Service）
        sysAccountService.updateById(account.setPassword(encodedPassword));
        
        // 5. 记录密码修改日志
        logPasswordChange(accountId);
    }
    
    /**
     * 账户状态变更业务逻辑
     */
    public void changeAccountStatus(Long accountId, Integer newStatus) {
        // 1. 验证状态值
        if (!Arrays.asList(0, 1, 2).contains(newStatus)) {
            throw new BusinessException("无效的状态值");
        }
        
        // 2. 获取当前账户
        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        
        // 3. 业务规则检查
        if (account.getStatus().equals(newStatus)) {
            throw new BusinessException("账户状态未发生变化");
        }
        
        // 4. 特殊业务逻辑
        if (newStatus == 0) { // 禁用账户
            // 清除在线会话
            clearAccountSessions(accountId);
        }
        
        // 5. 更新状态（使用生成的Service）
        sysAccountService.updateById(account.setStatus(newStatus));
        
        // 6. 记录状态变更日志
        logStatusChange(accountId, account.getStatus(), newStatus);
    }
    
    /**
     * 获取账户详细信息（包含关联数据）
     */
    public SysAccountDetailVO getAccountDetail(Long accountId) {
        // 1. 获取基础账户信息
        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        
        // 2. 获取部门信息
        SysDept dept = sysDeptService.getById(account.getDeptId());
        
        // 3. 获取角色信息
        List<SysRole> roles = getRolesByAccountId(accountId);
        
        // 4. 组装详细信息
        return SysAccountDetailVO.builder()
                .id(account.getId())
                .loginName(account.getLoginName())
                .nickname(account.getNickname())
                .email(account.getEmail())
                .phone(account.getPhone())
                .status(account.getStatus())
                .deptName(dept != null ? dept.getName() : null)
                .roleNames(roles.stream().map(SysRole::getName).collect(Collectors.toList()))
                .lastLoginTime(account.getLastLoginTime())
                .created(account.getCreated())
                .build();
    }
    
    // 私有辅助方法
    private void validateAccountCreation(SysAccountCreateDto createDto) {
        // 检查登录名是否已存在
        if (sysAccountService.existsByLoginName(createDto.loginName())) {
            throw new BusinessException("登录名已存在");
        }
        
        // 检查邮箱是否已存在
        if (createDto.email() != null && sysAccountService.existsByEmail(createDto.email())) {
            throw new BusinessException("邮箱已被使用");
        }
        
        // 检查部门是否存在
        if (!sysDeptService.existsById(createDto.deptId())) {
            throw new BusinessException("指定的部门不存在");
        }
    }
    
    private SysAccount convertToEntity(SysAccountCreateDto createDto) {
        SysAccount account = new SysAccount();
        account.setLoginName(createDto.loginName());
        account.setNickname(createDto.nickname());
        account.setEmail(createDto.email());
        account.setPhone(createDto.phone());
        account.setDeptId(createDto.deptId());
        return account;
    }
    
    private SysAccountVO convertToVO(SysAccount account) {
        return new SysAccountVO(
            account.getId(),
            account.getLoginName(),
            account.getNickname(),
            account.getEmail(),
            account.getPhone(),
            account.getDeptId(),
            null, // deptName需要单独查询
            account.getStatus(),
            account.getLastLoginTime(),
            account.getCreated(),
            account.getCreatedBy(),
            account.getUpdated(),
            account.getUpdatedBy()
        );
    }
    
    // 其他私有辅助方法...
}
```

#### Controller调用BizService
```java
/**
 * 系统账户控制器
 * 调用BizService处理业务逻辑
 */
@RestController
@RequestMapping("/api/sysAccount")
public class SysAccountController {
    
    private final SysAccountBizService accountBizService;
    
    public SysAccountController(SysAccountBizService accountBizService) {
        this.accountBizService = accountBizService;
    }
    
    /**
     * 创建账户
     */
    @PostMapping
    public Result<SysAccountVO> create(@Valid @RequestBody SysAccountCreateDto createDto) {
        SysAccountVO account = accountBizService.createAccount(createDto);
        return Result.success(account);
    }
    
    /**
     * 重置密码
     */
    @PostMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id, 
                                    @Valid @RequestBody ResetPasswordDto resetDto) {
        accountBizService.resetPassword(id, resetDto.newPassword());
        return Result.success();
    }
    
    /**
     * 变更账户状态
     */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, 
                                   @Valid @RequestBody ChangeStatusDto statusDto) {
        accountBizService.changeAccountStatus(id, statusDto.status());
        return Result.success();
    }
    
    /**
     * 获取账户详情
     */
    @GetMapping("/{id}/detail")
    public Result<SysAccountDetailVO> getDetail(@PathVariable Long id) {
        SysAccountDetailVO detail = accountBizService.getAccountDetail(id);
        return Result.success(detail);
    }
}
```

### 5. 代码修改流程
当需要修改API接口或数据结构时，必须按以下流程操作：
1. **修改数据库表结构**：通过SQL脚本修改数据库
2. **更新生成器模板**：如需修改生成代码的格式或规范
3. **重新生成代码**：使用代码生成器重新生成所有相关代码
4. **更新业务代码**：修改受影响的自定义BusinessService等
5. **测试验证**：确保所有功能正常

### 6. 生成器模板规范
- **API路径规范**：统一使用`/api/{类名}`格式（如：`/api/sysAccount`）
- **方法命名规范**：遵循RESTful API设计原则
- **参数验证**：自动添加@Valid注解
- **返回值规范**：直接返回业务数据，不手动包装Result
- **注释规范**：自动生成中文注释
- **类名规范**：使用实体类名作为API路径（如：SysAccount → sysAccount）
- **Entity规范**：生成的Entity类不包含Serializable导入和实现，保持代码简洁

### 7. 完整代码生成体系
代码生成器现在支持生成完整的分层架构代码：

#### 生成的文件类型
- **Entity实体类**：数据库表映射，继承BaseEntity，无Serializable依赖
- **CreateDto**：创建操作的数据传输对象，使用Record格式
- **UpdateDto**：更新操作的数据传输对象，使用Record格式  
- **QueryDto**：查询操作的参数对象，包含分页参数，使用Record格式
- **VO视图对象**：数据展示对象，包含所有字段，使用Record格式
- **Controller控制器**：RESTful API接口层
- **Service服务接口**：基础CRUD操作接口定义
- **ServiceImpl服务实现**：基础CRUD操作具体实现
- **Mapper数据访问层**：MyBatis-Flex数据访问接口

#### 业务逻辑分层架构
```
Controller层
    ↓ 调用
BizService层 (自定义业务逻辑)
    ↓ 调用
Service层 (生成的基础CRUD)
    ↓ 调用
Mapper层 (数据访问)
```

#### DTO和VO特点
- **现代化设计**：优先使用Java Record（Java 14+特性）
- **不可变性**：Record提供天然的不可变特性，线程安全
- **类型安全**：编译时类型检查，减少运行时错误
- **简洁代码**：自动生成构造器、getter、equals、hashCode、toString
- **验证支持**：集成Jakarta Validation注解
- **文档支持**：集成Swagger注解，自动生成API文档

#### 包结构规范
```
com.ruanzh.{module}
├── entity/           # 实体类
├── entity/dto/       # 数据传输对象
├── entity/vo/        # 视图对象  
├── controller/       # 控制器
├── service/          # 基础服务接口
├── service/impl/     # 基础服务实现
├── service/biz/      # 业务服务层（自定义逻辑）
└── dao/             # 数据访问层
```

**错误示例（禁止操作）：**
```java
// ❌ 错误：在生成的Service中添加复杂业务逻辑
@Service
public class SysAccountServiceImpl extends ServiceImpl<SysAccountMapper, SysAccount> implements SysAccountService {
    
    // ❌ 禁止：在生成的Service中添加复杂业务逻辑
    public SysAccountVO createAccountWithRoles(SysAccountCreateDto createDto) {
        // 复杂的业务逻辑会在代码重新生成时丢失
        // 这些逻辑应该写在BizService中
    }
}

// ❌ 错误：直接在实体类中添加业务方法
@Entity
public class SysAccount {
    // 字段定义...
    
    // ❌ 禁止：手动添加业务方法
    public boolean isActivationExpired() {
        return this.activationExpired != null && this.activationExpired.isBefore(LocalDateTime.now());
    }
}
```

**正确示例：**
```java
// ✅ 正确：生成的Service只处理基础CRUD
@Service
public class SysAccountServiceImpl extends ServiceImpl<SysAccountMapper, SysAccount> implements SysAccountService {
    // 只包含基础的CRUD操作，不添加复杂业务逻辑
}

// ✅ 正确：在BizService中处理复杂业务逻辑
@Service
public class SysAccountBizService {
    
    private final SysAccountService sysAccountService;
    
    /**
     * 复杂的账户创建业务逻辑
     */
    public SysAccountVO createAccountWithRoles(SysAccountCreateDto createDto) {
        // 1. 业务验证
        validateAccountCreation(createDto);
        
        // 2. 创建账户（调用生成的Service）
        SysAccount account = sysAccountService.save(convertToEntity(createDto));
        
        // 3. 处理角色分配等复杂逻辑
        assignRolesToAccount(account.getId(), createDto.roleIds());
        
        return convertToVO(account);
    }
    
    /**
     * 检查账户激活链接是否过期
     */
    public boolean isActivationExpired(SysAccount account) {
        return account.getActivationExpired() != null && 
               account.getActivationExpired().isBefore(LocalDateTime.now());
    }
}
```

## 命名规范

### 1. 账户相关术语统一
- **规则**：本系统统一使用"account"相关术语，严禁使用"user"
- **原因**：保持系统术语的一致性，避免混淆

**正确术语对照表：**
| 错误用法 | 正确用法 | 说明 |
|---------|---------|------|
| user | account | 用户 → 账户 |
| userId | accountId | 用户ID → 账户ID |
| user_id | account_id | 数据库字段：用户ID → 账户ID |
| username | loginName | 用户名 → 登录名 |
| userInfo | accountInfo | 用户信息 → 账户信息 |
| UserService | AccountService | 用户服务 → 账户服务 |

**正确示例：**
```java
// ✅ 正确：使用account相关术语
public class SysAccount { }
public class SysAccountService { }
public class LoginByPasswordReq {
    private String loginName; // 不是username
}

// 数据库字段
CREATE TABLE sys_data_permission (
    account_id BIGINT NOT NULL COMMENT '账户ID', -- 不是user_id
);
```

**错误示例（禁止使用）：**
```java
// ❌ 错误：使用user相关术语
public class User { }
public class UserService { }
public class LoginReq {
    private String username; // 应该是loginName
}

// 数据库字段
CREATE TABLE sys_data_permission (
    user_id BIGINT NOT NULL COMMENT '用户ID', -- 应该是account_id
);
```

### 2. 前后端术语一致性
- **后端Java**：使用`loginName`、`accountId`、`SysAccount`
- **前端TypeScript**：使用`loginName`、`accountId`、`AccountInfo`
- **数据库**：使用`login_name`、`account_id`、`sys_account`

## MyBatis-Flex查询规范

### 1. 查询方式优先级

#### 优先使用Java API查询
- **规则**：优先使用MyBatis-Flex的Java API进行查询，避免编写XML和原生SQL
- **原因**：
  - 类型安全：编译时检查，减少运行时错误
  - 代码提示：IDE完整支持，提高开发效率
  - 重构友好：字段重命名时自动更新
  - 可读性强：Java代码比XML更直观

#### Java API查询示例
```java
@Service
public class SysAccountServiceImpl extends ServiceImpl<AccountMapper, SysAccount> implements SysAccountService {

    /**
     * ✅ 推荐：使用QueryWrapper进行条件查询
     */
    @Override
    public Optional<SysAccount> findByLoginName(String loginName) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName));
        SysAccount account = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }

    /**
     * ✅ 推荐：使用updateChain进行更新操作
     */
    @Override
    public void blockAccount(Long id) {
        updateChain().set(SYS_ACCOUNT.STATUS, STATUS_BLOCKED)
                     .where(SYS_ACCOUNT.ID.eq(id))
                     .update();
    }

    /**
     * ✅ 推荐：复杂条件查询
     */
    @Override
    public List<SysAccount> searchAccounts(String keyword, Integer status, Long deptId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.STATUS.ne(STATUS_BLOCKED));
        
        // 动态条件
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.LOGIN_NAME.like(keyword)
                             .or(SYS_ACCOUNT.NICKNAME.like(keyword))
                             .or(SYS_ACCOUNT.EMAIL.like(keyword)));
        }
        
        if (status != null) {
            queryWrapper.and(SYS_ACCOUNT.STATUS.eq(status));
        }
        
        if (deptId != null) {
            queryWrapper.and(SYS_ACCOUNT.DEPT_ID.eq(deptId));
        }
        
        queryWrapper.orderBy(SYS_ACCOUNT.CREATED.desc());
        
        return accountMapper.selectListByQuery(queryWrapper);
    }

    /**
     * ✅ 推荐：分页查询
     */
    @Override
    public Page<SysAccount> pageAccounts(Page<SysAccount> page, SysAccountQueryDto queryDto) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        // 构建查询条件
        if (queryDto.getLoginName() != null && !queryDto.getLoginName().trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.LOGIN_NAME.like(queryDto.getLoginName()));
        }
        if (queryDto.getNickname() != null && !queryDto.getNickname().trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.NICKNAME.like(queryDto.getNickname()));
        }
        if (queryDto.getStatus() != null) {
            queryWrapper.and(SYS_ACCOUNT.STATUS.eq(queryDto.getStatus()));
        }
        
        queryWrapper.orderBy(SYS_ACCOUNT.CREATED.desc());
        
        return accountMapper.paginate(page, queryWrapper);
    }
}
```

### 2. 何时使用XML/SQL

#### 允许使用XML的场景
- **复杂联表查询**：涉及多表JOIN且逻辑复杂
- **存储过程调用**：需要调用数据库存储过程
- **性能优化**：特定场景下需要手写SQL优化
- **遗留系统**：已有XML配置且运行稳定

#### XML查询示例（仅在必要时使用）
```xml
<!-- ❌ 避免：简单查询不要用XML -->
<select id="findByLoginName" resultType="SysAccount">
    SELECT * FROM sys_account WHERE login_name = #{loginName}
</select>

<!-- ✅ 可接受：复杂联表查询 -->
<select id="selectUserDetailInfo" resultType="SysAccount">
    SELECT 
        a.*,
        d.dept_name,
        GROUP_CONCAT(r.role_name) as role_names
    FROM sys_account a
    LEFT JOIN sys_dept d ON a.dept_id = d.id
    LEFT JOIN sys_account_role ar ON a.id = ar.account_id
    LEFT JOIN sys_role r ON ar.role_id = r.id
    WHERE a.id = #{userId}
    GROUP BY a.id
</select>
```

### 3. 查询最佳实践

#### 使用TableDef常量
```java
// ✅ 推荐：使用生成的TableDef常量
import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

QueryWrapper queryWrapper = QueryWrapper.create()
        .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName))
        .and(SYS_ACCOUNT.STATUS.eq(1));

// ❌ 避免：使用字符串字段名
QueryWrapper queryWrapper = QueryWrapper.create()
        .where("login_name").eq(loginName)
        .and("status").eq(1);
```

#### 动态条件构建
```java
/**
 * ✅ 推荐：优雅的动态条件构建
 */
public List<SysAccount> searchWithConditions(SysAccountQueryDto queryDto) {
    QueryWrapper queryWrapper = QueryWrapper.create();
    
    // 使用Optional处理可选条件
    Optional.ofNullable(queryDto.getLoginName())
            .filter(name -> !name.trim().isEmpty())
            .ifPresent(name -> queryWrapper.and(SYS_ACCOUNT.LOGIN_NAME.like(name)));
    
    Optional.ofNullable(queryDto.getStatus())
            .ifPresent(status -> queryWrapper.and(SYS_ACCOUNT.STATUS.eq(status)));
    
    Optional.ofNullable(queryDto.getDeptId())
            .ifPresent(deptId -> queryWrapper.and(SYS_ACCOUNT.DEPT_ID.eq(deptId)));
    
    return accountMapper.selectListByQuery(queryWrapper);
}
```

#### 批量操作
```java
/**
 * ✅ 推荐：使用MyBatis-Flex的批量操作
 */
@Transactional
public void batchUpdateStatus(List<Long> ids, Integer status) {
    updateChain()
            .set(SYS_ACCOUNT.STATUS, status)
            .where(SYS_ACCOUNT.ID.in(ids))
            .update();
}

@Transactional
public void batchInsert(List<SysAccount> accounts) {
    accountMapper.insertBatch(accounts);
}
```

### 4. 性能优化建议

#### 查询优化
```java
/**
 * ✅ 推荐：只查询需要的字段
 */
public List<SysAccountVO> getAccountList() {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .select(SYS_ACCOUNT.ID, SYS_ACCOUNT.LOGIN_NAME, 
                   SYS_ACCOUNT.NICKNAME, SYS_ACCOUNT.STATUS)
            .where(SYS_ACCOUNT.STATUS.eq(1));
    
    return accountMapper.selectListByQuery(queryWrapper);
}

/**
 * ✅ 推荐：使用索引字段进行查询
 */
public Optional<SysAccount> findByLoginName(String loginName) {
    // login_name字段应该有索引
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName));
    return Optional.ofNullable(accountMapper.selectOneByQuery(queryWrapper));
}
```

#### 分页优化
```java
/**
 * ✅ 推荐：合理的分页大小
 */
public Page<SysAccount> pageAccounts(Integer pageNum, Integer pageSize) {
    // 限制分页大小，避免大量数据查询
    pageSize = Math.min(pageSize, 100);
    Page<SysAccount> page = new Page<>(pageNum, pageSize);
    
    QueryWrapper queryWrapper = QueryWrapper.create()
            .orderBy(SYS_ACCOUNT.ID.desc()); // 使用主键排序性能更好
    
    return accountMapper.paginate(page, queryWrapper);
}
```

## 技术版本规范

### 1. 当前版本信息

#### Java版本
- **当前版本**：Java 25

#### Spring Boot版本
- **当前版本**：Spring Boot 3.5.7

#### MyBatis-Flex版本
- **当前版本**：MyBatis-Flex 1.11.3

#### 其他核心依赖版本
```xml
<properties>
    <java.version>25</java.version>
    <spring-boot.version>3.5.7</spring-boot.version>
    <mybatis-flex.version>1.11.3</mybatis-flex.version>
    <sa-token.version>1.44.0</sa-token.version>
    <hutool.version>5.8.41</hutool.version>
    <mysql-connector.version>9.4.0</mysql-connector.version>
    <lombok.version>1.18.42</lombok.version>
    <springdoc.version>2.8.14</springdoc.version>
    <jakarta-validation.version>3.0.2</jakarta-validation.version>
    <hibernate-validator.version>8.0.1.Final</hibernate-validator.version>
    <guava.version>33.5.0-jre</guava.version>
</properties>
```

### 2. 版本升级策略

#### 主版本升级
- **Java版本**：跟随LTS版本，当前使用Java 25（最新版本）
- **Spring Boot**：跟随稳定版本，避免使用SNAPSHOT版本
- **依赖管理**：使用Spring Boot的依赖管理，减少版本冲突

#### 版本兼容性检查
```java
/**
 * ✅ 推荐：使用现代Java特性
 */
public record SysAccountCreateDto(
    @NotBlank(message = "登录名不能为空") String loginName,
    @NotBlank(message = "密码不能为空") String password,
    @Email(message = "邮箱格式不正确") String email
) {
    // Java 14+ Record特性
}

/**
 * ✅ 推荐：使用Switch表达式（Java 14+）
 */
public String getStatusDesc(Integer status) {
    return switch (status) {
        case 0 -> "禁用";
        case 1 -> "启用";
        case 2 -> "锁定";
        default -> "未知";
    };
}

/**
 * ✅ 推荐：使用Text Blocks（Java 15+）
 */
public String buildComplexQuery() {
    return """
        SELECT a.*, d.dept_name 
        FROM sys_account a 
        LEFT JOIN sys_dept d ON a.dept_id = d.id 
        WHERE a.status = 1 
        ORDER BY a.created DESC
        """;
}
```

### 3. 依赖管理最佳实践

#### Maven配置优化
```xml
<!-- ✅ 推荐：使用Spring Boot的依赖管理 -->
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.7</version>
    <relativePath/>
</parent>

<!-- ✅ 推荐：使用BOM管理版本 -->
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.mybatis-flex</groupId>
            <artifactId>mybatis-flex-dependencies</artifactId>
            <version>1.11.3</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

#### 编译器配置
```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.14.1</version>
    <configuration>
        <source>${java.version}</source>
        <target>${java.version}</target>
        <compilerArgs>
            <arg>-parameters</arg>
            <arg>--enable-preview</arg> <!-- 如需使用预览特性 -->
        </compilerArgs>
        <annotationProcessorPaths>
            <path>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
                <version>${lombok.version}</version>
            </path>
            <path>
                <groupId>com.mybatis-flex</groupId>
                <artifactId>mybatis-flex-processor</artifactId>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

## 总结

1. **参数规范**：使用DTO + @Valid，禁止直接使用Entity
2. **返回值规范**：直接返回业务数据，由统一包装器处理Result包装
3. **验证规范**：充分利用JSR-303验证注解，提供清晰的错误消息
4. **异常处理**：统一的全局异常处理器，保证响应格式一致性
5. **实体类规范**：严禁手动修改Entity，必须使用代码生成器生成
6. **命名规范**：统一使用account术语，禁止使用user术语
7. **DTO/VO规范**：优先使用Java Record，提供不可变性和更好的性能
8. **数据转换**：使用MapStruct或手动转换处理Record与Entity之间的转换
9. **RESTful API**：遵循标准RESTful设计原则，使用正确的HTTP方法和路径
10. **查询规范**：优先使用MyBatis-Flex Java API，避免XML和原生SQL
11. **版本管理**：使用最新稳定版本，跟随技术发展趋势
12. **业务逻辑分离**：**核心规范** - 所有自定义业务逻辑必须写在BizService中，不能写在生成的Service中

### BizService核心原则

- **职责分离**：生成的Service只负责基础CRUD，BizService负责复杂业务逻辑
- **稳定性保证**：BizService中的代码不会因为代码生成器重新生成而丢失
- **依赖方向**：BizService可以依赖生成的Service，但不能反向依赖
- **业务封装**：将复杂的业务规则、数据验证、权限检查等封装在BizService中
- **可维护性**：通过分层架构提高代码的可维护性和可测试性

### 现代化改进要点

- **Java Record优先**：新项目DTO和VO优先使用Record
- **不可变设计**：利用Record的不可变特性提高线程安全性
- **类型安全**：Record和MyBatis-Flex提供编译时类型检查，减少运行时错误
- **代码简洁**：Record自动生成样板代码，MyBatis-Flex Java API提高开发效率
- **性能优化**：Record在序列化和内存使用方面更优，Java API查询性能更好
- **版本前瞻**：使用最新Java和Spring Boot版本，享受最新特性和性能改进
- **业务逻辑分离**：通过BizService确保业务逻辑的稳定性和可维护性

这些规范确保了API接口的安全性、一致性、可维护性和现代化，同时通过BizService分离确保了业务逻辑的稳定性，提供了优秀的开发体验和运行性能。