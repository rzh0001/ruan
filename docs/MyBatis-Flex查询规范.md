# MyBatis-Flex查询规范

## 概述

本文档规定了项目中使用MyBatis-Flex进行数据库查询的标准规范，旨在提高代码质量、可维护性和开发效率。

## 核心原则

### 1. Java API优先
- **优先使用**：MyBatis-Flex的Java API进行查询
- **避免使用**：XML配置文件和原生SQL
- **例外情况**：复杂联表查询、存储过程调用、性能优化场景

### 2. 类型安全
- 使用生成的TableDef常量
- 避免字符串字段名
- 利用编译时检查

### 3. 代码可读性
- 清晰的方法命名
- 合理的代码结构
- 充分的注释说明

## 查询方式规范

### 1. 基础查询

#### 单条记录查询
```java
/**
 * ✅ 推荐：使用QueryWrapper查询单条记录
 */
@Override
public Optional<SysAccount> findByLoginName(String loginName) {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName));
    SysAccount account = accountMapper.selectOneByQuery(queryWrapper);
    return Optional.ofNullable(account);
}

/**
 * ❌ 避免：使用字符串字段名
 */
public SysAccount findByLoginNameBad(String loginName) {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where("login_name").eq(loginName); // 不推荐
    return accountMapper.selectOneByQuery(queryWrapper);
}
```

#### 列表查询
```java
/**
 * ✅ 推荐：条件查询列表
 */
@Override
public List<SysAccount> findActiveAccounts() {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.STATUS.eq(1))
            .orderBy(SYS_ACCOUNT.CREATED.desc());
    return accountMapper.selectListByQuery(queryWrapper);
}

/**
 * ✅ 推荐：复杂条件查询
 */
@Override
public List<SysAccount> searchAccounts(String keyword, Integer status, Long deptId) {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.STATUS.ne(STATUS_BLOCKED));
    
    // 动态条件构建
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
```

### 2. 分页查询

#### 标准分页
```java
/**
 * ✅ 推荐：标准分页查询
 */
@Override
public Page<SysAccount> pageAccounts(Integer pageNum, Integer pageSize, SysAccountQueryDto queryDto) {
    // 限制分页大小，避免大量数据查询
    pageSize = Math.min(pageSize, 100);
    Page<SysAccount> page = new Page<>(pageNum, pageSize);
    
    QueryWrapper queryWrapper = QueryWrapper.create();
    
    // 构建查询条件
    buildQueryConditions(queryWrapper, queryDto);
    
    // 排序（使用主键排序性能更好）
    queryWrapper.orderBy(SYS_ACCOUNT.ID.desc());
    
    return accountMapper.paginate(page, queryWrapper);
}

/**
 * 构建查询条件的辅助方法
 */
private void buildQueryConditions(QueryWrapper queryWrapper, SysAccountQueryDto queryDto) {
    Optional.ofNullable(queryDto.getLoginName())
            .filter(name -> !name.trim().isEmpty())
            .ifPresent(name -> queryWrapper.and(SYS_ACCOUNT.LOGIN_NAME.like(name)));
    
    Optional.ofNullable(queryDto.getNickname())
            .filter(nickname -> !nickname.trim().isEmpty())
            .ifPresent(nickname -> queryWrapper.and(SYS_ACCOUNT.NICKNAME.like(nickname)));
    
    Optional.ofNullable(queryDto.getStatus())
            .ifPresent(status -> queryWrapper.and(SYS_ACCOUNT.STATUS.eq(status)));
    
    Optional.ofNullable(queryDto.getDeptId())
            .ifPresent(deptId -> queryWrapper.and(SYS_ACCOUNT.DEPT_ID.eq(deptId)));
}
```

### 3. 更新操作

#### 单条更新
```java
/**
 * ✅ 推荐：使用updateChain进行更新
 */
@Override
public boolean updateAccountStatus(Long id, Integer status) {
    return updateChain()
            .set(SYS_ACCOUNT.STATUS, status)
            .set(SYS_ACCOUNT.UPDATED, LocalDateTime.now())
            .where(SYS_ACCOUNT.ID.eq(id))
            .update();
}

/**
 * ✅ 推荐：条件更新
 */
@Override
public boolean blockAccountsByDept(Long deptId) {
    return updateChain()
            .set(SYS_ACCOUNT.STATUS, STATUS_BLOCKED)
            .set(SYS_ACCOUNT.UPDATED, LocalDateTime.now())
            .where(SYS_ACCOUNT.DEPT_ID.eq(deptId))
            .and(SYS_ACCOUNT.STATUS.eq(1))
            .update();
}
```

#### 批量更新
```java
/**
 * ✅ 推荐：批量更新
 */
@Transactional
public boolean batchUpdateStatus(List<Long> ids, Integer status) {
    if (ids == null || ids.isEmpty()) {
        return true;
    }
    
    return updateChain()
            .set(SYS_ACCOUNT.STATUS, status)
            .set(SYS_ACCOUNT.UPDATED, LocalDateTime.now())
            .where(SYS_ACCOUNT.ID.in(ids))
            .update();
}
```

### 4. 删除操作

#### 逻辑删除
```java
/**
 * ✅ 推荐：逻辑删除
 */
@Override
@Transactional
public boolean logicalDelete(Long id) {
    return updateChain()
            .set(SYS_ACCOUNT.DELETED, 1)
            .set(SYS_ACCOUNT.UPDATED, LocalDateTime.now())
            .where(SYS_ACCOUNT.ID.eq(id))
            .and(SYS_ACCOUNT.DELETED.eq(0))
            .update();
}

/**
 * ✅ 推荐：批量逻辑删除
 */
@Transactional
public boolean batchLogicalDelete(List<Long> ids) {
    if (ids == null || ids.isEmpty()) {
        return true;
    }
    
    return updateChain()
            .set(SYS_ACCOUNT.DELETED, 1)
            .set(SYS_ACCOUNT.UPDATED, LocalDateTime.now())
            .where(SYS_ACCOUNT.ID.in(ids))
            .and(SYS_ACCOUNT.DELETED.eq(0))
            .update();
}
```

### 5. 统计查询

#### 计数查询
```java
/**
 * ✅ 推荐：条件计数
 */
@Override
public long countActiveAccounts() {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.STATUS.eq(1))
            .and(SYS_ACCOUNT.DELETED.eq(0));
    return accountMapper.selectCountByQuery(queryWrapper);
}

/**
 * ✅ 推荐：分组统计
 */
@Override
public List<Map<String, Object>> countAccountsByDept() {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .select(SYS_ACCOUNT.DEPT_ID, "COUNT(*) as account_count")
            .where(SYS_ACCOUNT.STATUS.eq(1))
            .groupBy(SYS_ACCOUNT.DEPT_ID);
    return accountMapper.selectListByQuery(queryWrapper);
}
```

## 性能优化规范

### 1. 查询优化

#### 字段选择
```java
/**
 * ✅ 推荐：只查询需要的字段
 */
@Override
public List<SysAccountVO> getAccountSummary() {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .select(SYS_ACCOUNT.ID, SYS_ACCOUNT.LOGIN_NAME, 
                   SYS_ACCOUNT.NICKNAME, SYS_ACCOUNT.STATUS)
            .where(SYS_ACCOUNT.STATUS.eq(1))
            .orderBy(SYS_ACCOUNT.ID.desc());
    
    return accountMapper.selectListByQuery(queryWrapper);
}

/**
 * ❌ 避免：查询所有字段
 */
public List<SysAccount> getAccountSummaryBad() {
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.STATUS.eq(1)); // 查询所有字段，性能差
    return accountMapper.selectListByQuery(queryWrapper);
}
```

#### 索引使用
```java
/**
 * ✅ 推荐：使用索引字段查询
 */
@Override
public Optional<SysAccount> findByLoginName(String loginName) {
    // login_name字段应该有唯一索引
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName));
    return Optional.ofNullable(accountMapper.selectOneByQuery(queryWrapper));
}

/**
 * ✅ 推荐：复合索引使用
 */
@Override
public List<SysAccount> findByDeptAndStatus(Long deptId, Integer status) {
    // (dept_id, status)应该有复合索引
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.DEPT_ID.eq(deptId))
            .and(SYS_ACCOUNT.STATUS.eq(status));
    return accountMapper.selectListByQuery(queryWrapper);
}
```

### 2. 分页优化

#### 深分页优化
```java
/**
 * ✅ 推荐：使用游标分页（适用于深分页）
 */
@Override
public List<SysAccount> getAccountsAfter(Long lastId, Integer pageSize) {
    pageSize = Math.min(pageSize, 100);
    
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.ID.gt(lastId))
            .and(SYS_ACCOUNT.STATUS.eq(1))
            .orderBy(SYS_ACCOUNT.ID.asc())
            .limit(pageSize);
    
    return accountMapper.selectListByQuery(queryWrapper);
}

/**
 * ✅ 推荐：限制分页深度
 */
@Override
public Page<SysAccount> pageAccountsWithLimit(Integer pageNum, Integer pageSize) {
    // 限制分页深度，避免深分页性能问题
    if (pageNum > 1000) {
        throw new BusinessException("分页深度过大，请使用其他查询方式");
    }
    
    pageSize = Math.min(pageSize, 100);
    Page<SysAccount> page = new Page<>(pageNum, pageSize);
    
    QueryWrapper queryWrapper = QueryWrapper.create()
            .where(SYS_ACCOUNT.STATUS.eq(1))
            .orderBy(SYS_ACCOUNT.ID.desc());
    
    return accountMapper.paginate(page, queryWrapper);
}
```

### 3. 批量操作优化

#### 批量插入
```java
/**
 * ✅ 推荐：批量插入
 */
@Transactional
public boolean batchInsertAccounts(List<SysAccount> accounts) {
    if (accounts == null || accounts.isEmpty()) {
        return true;
    }
    
    // 分批处理，避免单次插入过多数据
    int batchSize = 1000;
    for (int i = 0; i < accounts.size(); i += batchSize) {
        int endIndex = Math.min(i + batchSize, accounts.size());
        List<SysAccount> batch = accounts.subList(i, endIndex);
        accountMapper.insertBatch(batch);
    }
    
    return true;
}
```

## XML使用规范

### 1. 允许使用XML的场景

#### 复杂联表查询
```xml
<!-- ✅ 可接受：复杂联表查询 -->
<select id="selectAccountWithRolesAndDept" resultType="SysAccountDetailVO">
    SELECT 
        a.id,
        a.login_name,
        a.nickname,
        a.email,
        a.status,
        d.dept_name,
        GROUP_CONCAT(r.role_name) as role_names,
        GROUP_CONCAT(r.role_code) as role_codes
    FROM sys_account a
    LEFT JOIN sys_dept d ON a.dept_id = d.id
    LEFT JOIN sys_account_role ar ON a.id = ar.account_id
    LEFT JOIN sys_role r ON ar.role_id = r.id
    WHERE a.id = #{accountId}
      AND a.deleted = 0
    GROUP BY a.id, d.dept_name
</select>
```

#### 存储过程调用
```xml
<!-- ✅ 可接受：存储过程调用 -->
<select id="callAccountStatsProcedure" statementType="CALLABLE">
    {call sp_account_stats(#{startDate}, #{endDate}, #{result, mode=OUT, jdbcType=VARCHAR})}
</select>
```

### 2. 禁止使用XML的场景

```xml
<!-- ❌ 禁止：简单查询使用XML -->
<select id="findByLoginName" resultType="SysAccount">
    SELECT * FROM sys_account WHERE login_name = #{loginName}
</select>

<!-- ❌ 禁止：简单更新使用XML -->
<update id="updateStatus">
    UPDATE sys_account SET status = #{status} WHERE id = #{id}
</update>
```

## 错误处理规范

### 1. 异常处理
```java
/**
 * ✅ 推荐：合理的异常处理
 */
@Override
public SysAccount getAccountById(Long id) {
    if (id == null) {
        throw new IllegalArgumentException("账户ID不能为空");
    }
    
    SysAccount account = accountMapper.selectOneById(id);
    if (account == null) {
        throw new BusinessException("账户不存在: " + id);
    }
    
    return account;
}

/**
 * ✅ 推荐：使用Optional处理可能为空的结果
 */
@Override
public Optional<SysAccount> findAccountById(Long id) {
    if (id == null) {
        return Optional.empty();
    }
    
    SysAccount account = accountMapper.selectOneById(id);
    return Optional.ofNullable(account);
}
```

### 2. 事务处理
```java
/**
 * ✅ 推荐：合理的事务边界
 */
@Transactional
public void transferAccountData(Long fromId, Long toId) {
    try {
        // 业务逻辑
        SysAccount fromAccount = getAccountById(fromId);
        SysAccount toAccount = getAccountById(toId);
        
        // 执行转移操作
        performTransfer(fromAccount, toAccount);
        
        // 记录日志
        logTransfer(fromId, toId);
        
    } catch (Exception e) {
        log.error("账户数据转移失败: fromId={}, toId={}", fromId, toId, e);
        throw new BusinessException("账户数据转移失败", e);
    }
}

/**
 * ✅ 推荐：只读事务
 */
@Transactional(readOnly = true)
public List<SysAccount> getAccountReport() {
    // 只读操作，提高性能
    return accountMapper.selectAccountReport();
}
```

## 代码组织规范

### 1. Service层结构
```java
@Service
@RequiredArgsConstructor
@Slf4j
public class SysAccountServiceImpl extends ServiceImpl<AccountMapper, SysAccount> implements SysAccountService {

    private final AccountMapper accountMapper;
    private final SysAccountRoleMapper accountRoleMapper;
    
    // ========== 基础CRUD操作 ==========
    
    @Override
    public Optional<SysAccount> findByLoginName(String loginName) {
        // 实现
    }
    
    // ========== 业务查询操作 ==========
    
    @Override
    @DataScope(deptAlias = "dept_id", userAlias = "created_by")
    public List<SysAccount> getAccountsWithDataScope() {
        // 实现
    }
    
    // ========== 复杂业务操作 ==========
    
    @Override
    @Transactional
    public void assignRoles(Long accountId, List<Long> roleIds) {
        // 实现
    }
    
    // ========== 私有辅助方法 ==========
    
    private void validateAccount(SysAccount account) {
        // 验证逻辑
    }
    
    private SysAccountVO convertToVO(SysAccount account) {
        // 转换逻辑
    }
}
```

### 2. 方法命名规范
```java
// ✅ 推荐的方法命名
public Optional<SysAccount> findByLoginName(String loginName)      // 查询单个
public List<SysAccount> findByDeptId(Long deptId)                  // 查询列表
public Page<SysAccount> pageAccounts(Page<SysAccount> page)        // 分页查询
public boolean existsByLoginName(String loginName)                 // 存在性检查
public long countByStatus(Integer status)                          // 计数查询
public boolean updateStatus(Long id, Integer status)               // 更新操作
public boolean deleteById(Long id)                                 // 删除操作

// ❌ 避免的方法命名
public SysAccount getByLoginName(String loginName)                 // 不明确是否可能为空
public List<SysAccount> selectByDept(Long deptId)                  // 使用数据库术语
public List<SysAccount> queryAccounts()                            // 不明确查询条件
```

## 总结

1. **优先使用Java API**：避免XML配置，提高类型安全性
2. **合理的查询条件**：使用TableDef常量，避免字符串字段名
3. **性能优化**：合理使用索引，限制查询结果集大小
4. **异常处理**：合理的异常处理和事务边界
5. **代码组织**：清晰的代码结构和命名规范
6. **批量操作**：使用MyBatis-Flex的批量操作API
7. **分页优化**：避免深分页，使用游标分页
8. **只读事务**：对于查询操作使用只读事务

这些规范确保了数据库操作的高效性、安全性和可维护性。