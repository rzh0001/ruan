package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.ErrorCode;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;

/**
 * 账户 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysAccountServiceImpl  implements SysAccountService{

    private final SysAccountMapper sysAccountMapper;

    @Override
    public BaseMapper<SysAccount> getMapper() {
        return sysAccountMapper;
    }

    @Override
    public Class<SysAccount> getEntityClass() {
        return SysAccount.class;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysAccount createCheck(SysAccount entity) {
        log.debug("执行创建前检查: {}", entity);

        // 密码加密：确保传入的密码是明文，存库前 bcrypt 加密
        if (entity.getPassword() != null && !entity.getPassword().startsWith("$2a$") && !entity.getPassword().startsWith("$2b$")) {
            entity.setPassword(PasswordUtil.encryptPassword(entity.getPassword()));
        }

        return entity;
    }

    /**
     * 更新前检查
     * 子类可以重写此方法实现更新前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysAccount updateCheck(SysAccount entity) {
        // TODO: 实现更新前的业务检查逻辑
        // 例如：数据验证、权限检查、版本控制等
        log.debug("执行更新前检查: {}", entity);
        
        return entity;
    }

    /**
     * 删除前检查
     * 子类可以重写此方法实现删除前的业务检查
     * 
     * @param id 实体ID
     * @return 要删除的实体（用于删除后处理）
     * @throws RuntimeException 当实体不存在或不允许删除时抛出异常
     */
    @Override
    public SysAccount deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        SysAccount entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "账户不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }


}
