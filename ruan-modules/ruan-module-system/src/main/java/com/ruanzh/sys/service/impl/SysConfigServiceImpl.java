package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.dao.SysConfigMapper;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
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
@RequiredArgsConstructor
public class SysConfigServiceImpl  implements SysConfigService{

    private final SysConfigMapper sysConfigMapper;

    @Override
    public BaseMapper<SysConfig> getMapper() {
        return sysConfigMapper;
    }

    @Override
    public Class<SysConfig> getEntityClass() {
        return SysConfig.class;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysConfig createCheck(SysConfig entity) {
        // TODO: 实现创建前的业务检查逻辑
        // 例如：数据验证、重复性检查、默认值设置等
        log.debug("执行创建前检查: {}", entity);
        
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
    public SysConfig updateCheck(SysConfig entity) {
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
    public SysConfig deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        SysConfig entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "系统配置表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

    @Override
    public List<SysConfig> getConfigsByModuleAndGroup(String module, String group) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_CONFIG.MODULE.eq(module));
        
        if (group != null) {
            queryWrapper.and(SYS_CONFIG.GROUP.eq(group));
        }
        
        return list(queryWrapper);
    }

    @Override
    public Map<String, String> getConfigMapByModuleAndGroup(String module, String group) {
        List<SysConfig> configs = getConfigsByModuleAndGroup(module, group);
        return configs.stream()
                .collect(Collectors.toMap(SysConfig::getCode, SysConfig::getValue));
    }

    @Override
    public String getConfigValue(String module, String group, String code) {
        return getConfigValue(module, group, code, null);
    }

    @Override
    public String getConfigValue(String module, String group, String code, String defaultValue) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_CONFIG.MODULE.eq(module))
                .and(SYS_CONFIG.CODE.eq(code));
        
        if (group != null) {
            queryWrapper.and(SYS_CONFIG.GROUP.eq(group));
        }
        
        SysConfig config = getOne(queryWrapper);
        return config != null ? config.getValue() : defaultValue;
    }

    @Override
    public void saveOrUpdateConfig(String module, String group, String code, String value, String remark) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_CONFIG.MODULE.eq(module))
                .and(SYS_CONFIG.CODE.eq(code));
        
        if (group != null) {
            queryWrapper.and(SYS_CONFIG.GROUP.eq(group));
        }
        
        SysConfig existingConfig = getOne(queryWrapper);
        
        if (existingConfig != null) {
            // 更新现有配置
            existingConfig.setValue(value);
            existingConfig.setRemark(remark);
            existingConfig.setUpdated(LocalDateTime.now());
            updateById(existingConfig);
            log.debug("更新配置: module={}, group={}, code={}, value={}", module, group, code, value);
        } else {
            // 插入新配置
            SysConfig newConfig = SysConfig.builder()
                    .module(module)
                    .group(group)
                    .code(code)
                    .value(value)
                    .remark(remark)
                    .build();
            save(newConfig);
            log.debug("新增配置: module={}, group={}, code={}, value={}", module, group, code, value);
        }
    }

    @Override
    public void deleteConfigsByModuleAndGroup(String module, String group) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_CONFIG.MODULE.eq(module));
        
        if (group != null) {
            queryWrapper.and(SYS_CONFIG.GROUP.eq(group));
        }
        
        remove(queryWrapper);
        log.info("删除配置: module={}, group={}", module, group);
    }


}