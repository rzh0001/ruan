package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.dao.SysConfigMapper;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.ruanzh.sys.entity.table.SysConfigTableDef.SYS_CONFIG;

/**
 * 系统配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysConfigServiceImpl extends BaseServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {

    /**
     * 缓存管理器（Redis）：写入/删除后清空配置缓存，所有实例立即一致
     */
    private final CacheManager cacheManager;

    public SysConfigServiceImpl(@Qualifier("redisCacheManager") CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    /**
     * 创建前检查：校验参数键名唯一性
     */
    @Override
    public SysConfig createCheck(SysConfig entity) {
        log.debug("执行系统配置创建前检查: {}", entity);

        // 参数键名唯一性检查
        if (entity.getConfigKey() == null || entity.getConfigKey().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "参数键名不能为空");
        }
        SysConfig existing = getByConfigKey(entity.getConfigKey());
        if (existing != null) {
            throw new BusinessException(ErrorCode.DATA_EXISTS, "参数键名已存在: " + entity.getConfigKey());
        }

        return entity;
    }

    /**
     * 更新前检查：校验参数键名唯一性
     */
    @Override
    public SysConfig updateCheck(SysConfig entity) {
        log.debug("执行系统配置更新前检查: {}", entity);

        // 检查实体是否存在
        SysConfig existingEntity = getById(entity.getId());
        if (existingEntity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "系统配置不存在，无法更新，ID: " + entity.getId());
        }

        // 参数键名唯一性检查（排除自身）
        if (entity.getConfigKey() == null || entity.getConfigKey().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "参数键名不能为空");
        }
        SysConfig duplicate = getByConfigKey(entity.getConfigKey());
        if (duplicate != null && !duplicate.getId().equals(entity.getId())) {
            throw new BusinessException(ErrorCode.DATA_EXISTS, "参数键名已存在: " + entity.getConfigKey());
        }

        return entity;
    }

    /**
     * 删除前检查
     */
    @Override
    public SysConfig deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);

        // 检查实体是否存在
        SysConfig entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "系统配置不存在，无法删除，ID: " + id);
        }

        return entity;
    }

    @Override
    public String getConfigValue(String configKey) {
        return getConfigValue(configKey, null);
    }

    @Override
    @Cacheable(value = "sys:config", key = "#configKey", cacheManager = "redisCacheManager", sync = true)
    public String getConfigValue(String configKey, String defaultValue) {
        // 配置读取必须对匿名入口可用：注册页密码策略（/api/public/password-policy）、
        // 登录限流（LoginAttemptLimiter）、激活流程等都会在未登录时读 sys_config。
        // 数据权限方言对匿名查询默认注入 1=0，若不声明内部查询身份会静默读不到行、
        // 回退默认值（例如 security.register.enabled 恒为默认 true），故此处显式放行。
        SysConfig config = SystemContext.callAsInternal(() -> getByConfigKey(configKey));
        return config != null ? config.getConfigValue() : defaultValue;
    }

    @Override
    public Map<String, String> getConfigMap() {
        List<SysConfig> configs = list();
        return configs.stream()
                .collect(Collectors.toMap(SysConfig::getConfigKey, SysConfig::getConfigValue));
    }

    @Override
    public void saveOrUpdateConfig(String configName, String configKey, String configValue, String remark) {
        SysConfig existingConfig = getByConfigKey(configKey);

        if (existingConfig != null) {
            // 更新现有配置
            existingConfig.setConfigName(configName);
            existingConfig.setConfigValue(configValue);
            existingConfig.setRemark(remark);
            updateById(existingConfig);
            log.debug("更新配置: configKey={}, configValue={}", configKey, configValue);
        } else {
            // 插入新配置
            SysConfig newConfig = SysConfig.builder()
                    .configName(configName)
                    .configKey(configKey)
                    .configValue(configValue)
                    .remark(remark)
                    .build();
            save(newConfig);
            log.debug("新增配置: configKey={}, configValue={}", configKey, configValue);
        }

        // 写入后清空配置缓存
        clearCache();
    }

    /**
     * 根据参数键名查询配置
     */
    private SysConfig getByConfigKey(String configKey) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_CONFIG.CONFIG_KEY.eq(configKey));
        return getOne(queryWrapper);
    }

    /**
     * 清空系统配置缓存
     * 由 BaseServiceImpl 在创建/更新/删除后自动调用，也可手动调用
     */
    @Override
    public void clearCache() {
        Cache cache = cacheManager.getCache("sys:config");
        if (cache != null) {
            cache.clear();
            log.debug("已清空系统配置缓存 sys:config");
        }
    }
}
